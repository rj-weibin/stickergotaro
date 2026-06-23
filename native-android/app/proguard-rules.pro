# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class *

# Hilt
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager { *; }

# Compose - keep stability metadata
-keep class androidx.compose.runtime.** { *; }

# Coil
-keep class coil3.** { *; }

# Kotlin Serialization (if added later)
-keepattributes *Annotation*
-keepclassmembers class kotlinx.serialization.** { *; }

# Keep data classes for DataStore
-keep class com.stickergo.app.data.model.** { *; }
