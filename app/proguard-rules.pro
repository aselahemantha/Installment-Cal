# Preserve source file & line numbers for crash deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# SQLCipher Android & JNI native bindings
-keep class net.zetetic.** { *; }
-keepclassmembers class net.zetetic.** { *; }

# Keep domain enums accessed via Enum.valueOf (Room TypeConverters, Preferences, Backup JSON)
-keepclassmembers enum com.r2ops.tranche.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep kotlinx.serialization Backup DTOs and Navigation Compose @Serializable routes + serializers
-keepattributes *Annotation*,InnerClasses
-keepclassmembers class com.r2ops.tranche.data.repository.Backup** {
    *;
}
-keepclassmembers class com.r2ops.tranche.ui.navigation.** {
    *;
}
-keep,includedescriptorclasses class com.r2ops.tranche.data.repository.Backup**$$serializer { *; }
-keep,includedescriptorclasses class com.r2ops.tranche.ui.navigation.**$$serializer { *; }

# Keep WorkManager CoroutineWorker constructor
-keep class com.r2ops.tranche.system.DeductionReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Compile-time annotation referenced by Okio (Lottie transitive dependency)
-dontwarn javax.annotation.Nullable

# Keep Jetpack Glance widget components instantiated via reflection
-keep class com.r2ops.tranche.widget.TrancheSummaryWidgetReceiver {
    public <init>();
}
-keep class com.r2ops.tranche.widget.TrancheSummaryWidget {
    public <init>();
}
-keep class com.r2ops.tranche.widget.RefreshWidgetAction {
    public <init>();
}

