# Keep libGDX reflection and JNI entry points available in optimized builds.
-keep class com.badlogicgames.gdx.** { *; }
-keep class com.badlogic.gdx.backends.android.** { *; }
-dontwarn com.badlogicgames.gdx.**

# gdx-gltf uses reflection for GLTF model parsing.
-keep class net.mgsx.gltf.** { *; }
-dontwarn net.mgsx.gltf.**

# libGDX and the GLTF loader instantiate some types reflectively. Keep game classes
# and constructors as well: obfuscated short names in crash reports hide the actual type.
-keep class com.cbferz.mushokutensei.** { *; }
-keepclassmembers class ** { public <init>(); }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
