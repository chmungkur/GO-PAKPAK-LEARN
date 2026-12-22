# GO PAKPAK LEARN 1.5.2 R8 / ProGuard Configuration
#
# AGP 8.13.2 runs R8 Full Mode by default with `proguard-android-optimize.txt`.
# Consumer rules supplied automatically by dependencies and AAPT2 already keep:
# - RoomDatabase subclass constructors (`* extends androidx.room.RoomDatabase { void <init>(); }`)
#   and MultiInstanceInvalidationService (from room-runtime).
# - Kotlinx Serialization `@Serializable` Companion fields, `serializer()` methods,
#   `INSTANCE.serializer()`, and `$$serializer.descriptor` (from kotlinx-serialization-core).
# - AndroidManifest components: MainActivity, SplashActivity, StudyReminderReceiver,
#   StudyReminderBootReceiver, and ProfileInstallReceiver (from AAPT2).
#
# Broad package-level keeps (`data.local.**`, `BuildConfig`, receivers) were removed
# so R8 can shrink, inline, optimize, and obfuscate application code safely.

# Keep InnerClasses metadata for safe Compose/Serialization/Navigation generic diagnostics.
-keepattributes InnerClasses,Signature

# Preserve line numbers and source file names for Play Console crash deobfuscation via mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Compact DEX string table by repackaging obfuscated classes safely when access modification is enabled.
-repackageclasses
