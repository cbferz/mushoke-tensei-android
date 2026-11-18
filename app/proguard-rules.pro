# Keep libGDX reflection and JNI entry points available in optimized builds.
-keep class com.badlogicgames.gdx.** { *; }
-keep class com.badlogic.gdx.backends.android.** { *; }
-dontwarn com.badlogicgames.gdx.**

# gdx-gltf uses reflection for GLTF model parsing.
-keep class net.mgsx.gltf.** { *; }
-dontwarn net.mgsx.gltf.**
