# Keep Room entity & Firebase DTO fields safe under R8 minification
-keepattributes *Annotation*
-keep class com.restandsip.app.data.local.db.** { *; }
-keep class com.restandsip.app.data.remote.** { *; }
-keep class com.restandsip.app.domain.model.** { *; }

# Keep AndroidX Credential Manager / Google Identity & Firebase classes invoked reflectively
-dontwarn com.google.firebase.**
-dontwarn io.grpc.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
