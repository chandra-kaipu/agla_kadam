-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.aglakadam.app.core.network.** { *; }
-keep class com.aglakadam.app.core.model.** { *; }
-keep class com.aglakadam.app.ui.SavedScanPageRef { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-dontwarn net.zetetic.**
-dontwarn com.google.mlkit.**
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
