# Room entity & Compose dipertahankan oleh AGP/Room consumer rules

-keep class go.** { *; }
-keep class com.emy.wa.** { *; }
-keep class com.emy.botserver.terminal.Pty { native <methods>; }
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.objectweb.asm.**
