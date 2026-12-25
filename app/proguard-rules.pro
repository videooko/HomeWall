# HomeWall ProGuard rules
-keepattributes *Annotation*
-keep class org.nanohttpd.** { *; }
-keep class org.eclipse.paho.** { *; }
-dontwarn org.eclipse.paho.**
