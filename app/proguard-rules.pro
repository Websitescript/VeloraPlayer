# VLC engine calls back into Java from native code - keep everything
-keep class org.videolan.** { *; }
-dontwarn org.videolan.**
-keep class com.velora.player.** { *; }
-dontwarn kotlin.**
-dontwarn javax.annotation.**
