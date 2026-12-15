# GO PAKPAK LEARN 1.5.2 R8 / ProGuard Configuration
# SDK consumer rules are supplied by dependencies.

# Room Entities & DAOs
-keep class com.gopakpak.learn.data.local.** { *; }

# Kotlinx Serialization (Type-safe Navigation routes & JSON)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gopakpak.learn.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.gopakpak.learn.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.gopakpak.learn.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gopakpak.learn.encyclopedia.model.**$$serializer { *; }
-keepclassmembers class com.gopakpak.learn.encyclopedia.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.gopakpak.learn.encyclopedia.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# BuildConfig & BroadcastReceiver
-keep class com.gopakpak.learn.BuildConfig { *; }
-keep class com.gopakpak.learn.notifications.StudyReminderReceiver { *; }
-keep class com.gopakpak.learn.notifications.StudyReminderBootReceiver { *; }

