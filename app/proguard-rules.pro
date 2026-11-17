# Keep libGDX reflection and JNI entry points available in optimized builds.
-keep class com.badlogicgames.gdx.** { *; }
-keep class com.badlogic.gdx.backends.android.** { *; }
-dontwarn com.badlogicgames.gdx.**
