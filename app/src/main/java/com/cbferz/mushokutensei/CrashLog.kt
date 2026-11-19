package com.cbferz.mushokutensei

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Local, dependency-free crash and boot logging (no cloud services).
 *
 * Deliberately uses only the Android SDK so it keeps working when libGDX itself fails to
 * load (UnsatisfiedLinkError, NoClassDefFoundError, GL context failure ...).
 *
 *  - logcat tag: [TAG]
 *  - boot stages: files/aether_boot.log (previous launch kept in aether_boot_prev.log)
 *  - crash report: files/aether_crash.log, shown by [CrashActivity] in a separate process
 */
object CrashLog {
    const val TAG = "AetherValley"
    const val EXTRA_TRACE = "aether.trace"
    const val STAGE_READY = "ready"

    private const val CRASH_FILE = "aether_crash.log"
    private const val BOOT_FILE = "aether_boot.log"
    private const val BOOT_PREV_FILE = "aether_boot_prev.log"
    private const val MAX_REPORT_CHARS = 60_000

    private val lock = Any()
    @Volatile private var appContext: Context? = null
    @Volatile private var handling = false

    /** Set when the previous launch never reached [STAGE_READY] and left no Java crash report. */
    @Volatile var previousLaunchIncomplete: String? = null
        private set

    fun install(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext ?: context
        appContext = app
        rotateBootLog(app)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            if (handling) {
                previous?.uncaughtException(thread, error)
                return@setDefaultUncaughtExceptionHandler
            }
            fatal("Uncaught exception on thread '${thread.name}'", error)
        }
        stage("CrashLog installed (${deviceSummary()})")
    }

    /** Records a startup stage in logcat and in the boot log file. */
    fun stage(message: String) {
        Log.i(TAG, "STAGE $message")
        append(BOOT_FILE, "${timestamp()} $message\n")
    }

    fun warn(message: String, error: Throwable? = null) {
        if (error == null) Log.w(TAG, message) else Log.w(TAG, message, error)
        append(BOOT_FILE, "${timestamp()} WARN $message${error?.let { " :: " + it } ?: ""}\n")
    }

    fun error(message: String, error: Throwable) {
        Log.e(TAG, message, error)
        append(BOOT_FILE, "${timestamp()} ERROR $message :: $error\n")
    }

    /** Persists the full report, then shows [CrashActivity] and terminates this process. */
    fun fatal(what: String, error: Throwable) {
        if (handling) return
        handling = true
        val report = buildReport(what, error)
        try {
            Log.e(TAG, "FATAL $what", error)
        } catch (_: Throwable) {
            // logcat itself failing must never hide the report below
        }
        val context = appContext
        if (context != null) {
            writeCrashFile(context, report)
            try {
                val intent = Intent(context, CrashActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(EXTRA_TRACE, report.take(MAX_REPORT_CHARS))
                context.startActivity(intent)
            } catch (launchError: Throwable) {
                Log.e(TAG, "Could not show crash screen", launchError)
            }
        }
        try {
            android.os.Process.killProcess(android.os.Process.myPid())
        } finally {
            exitProcess(10)
        }
    }

    fun readCrashFile(context: Context): String? = try {
        File(context.filesDir, CRASH_FILE).takeIf { it.isFile }?.readText()
    } catch (readError: Throwable) {
        Log.w(TAG, "Cannot read crash file", readError)
        null
    }

    fun deviceSummary(): String =
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
            "ABIs=${Build.SUPPORTED_ABIS.joinToString()}"

    private fun buildReport(what: String, error: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { out ->
            out.println("AETHER VALLEY CRASH REPORT")
            out.println("Time:    ${timestamp()}")
            out.println("Where:   $what")
            out.println("Device:  ${deviceSummary()}")
            out.println("Thread:  ${Thread.currentThread().name}")
            out.println()
            out.println("--- Exception (with all causes) ---")
            error.printStackTrace(out)
            out.println()
            out.println("--- Boot stages of this launch ---")
            out.print(bootTail())
        }
        return writer.toString()
    }

    private fun writeCrashFile(context: Context, report: String) {
        try {
            File(context.filesDir, CRASH_FILE).writeText(report.take(MAX_REPORT_CHARS))
        } catch (writeError: Throwable) {
            Log.e(TAG, "Cannot write crash file", writeError)
        }
    }

    private fun bootTail(): String = try {
        val ctx = appContext
        val file = ctx?.let { File(it.filesDir, BOOT_FILE) }
        if (file != null && file.isFile) file.readLines().takeLast(60).joinToString("\n", postfix = "\n") else "(no boot log)\n"
    } catch (_: Throwable) {
        "(boot log unreadable)\n"
    }

    private fun rotateBootLog(context: Context) {
        try {
            val current = File(context.filesDir, BOOT_FILE)
            val prev = File(context.filesDir, BOOT_PREV_FILE)
            if (current.isFile) {
                val lines = current.readLines()
                val reachedReady = lines.any { it.endsWith(" $STAGE_READY") }
                val hadJavaCrash = File(context.filesDir, CRASH_FILE).isFile
                if (!reachedReady && !hadJavaCrash && lines.isNotEmpty()) {
                    // Most likely a native crash (SIGSEGV) or the process being killed: Java handlers
                    // cannot see those, but the last recorded stage tells where startup stopped.
                    previousLaunchIncomplete = lines.takeLast(6).joinToString("\n")
                }
                prev.delete()
                current.renameTo(prev)
            }
        } catch (rotateError: Throwable) {
            Log.w(TAG, "Boot log rotation failed", rotateError)
        }
    }

    private fun append(name: String, text: String) {
        val context = appContext ?: return
        synchronized(lock) {
            try {
                File(context.filesDir, name).appendText(text)
            } catch (_: Throwable) {
                // file logging is best effort; logcat output above is authoritative
            }
        }
    }

    private fun timestamp(): String =
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
}
