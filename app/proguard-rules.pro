# Keep the WorkManager worker and foreground service entry points that Android
# instantiates by class name.
-keep class com.privatechrono.app.reminder.ReminderWorker { <init>(...); }
-keep class com.privatechrono.app.timer.TimerService { <init>(); *; }

# Prismal's shader registry is read by name at runtime; keep its data class/file.
-keep class com.styropyr0.prismal.internal.PrismalAgslSources { *; }

# Preserve annotations used by WorkManager / AndroidX reflection.
-keepattributes *Annotation*
