# Login Google (Credential Manager)
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Penyimpanan token terenkripsi (Tink)
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite { <fields>; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.api.client.http.**
-dontwarn org.joda.time.**

# Ktor
-dontwarn org.slf4j.**

# Supaya laporan error tetap bisa dibaca
-keepattributes SourceFile,LineNumberTable
