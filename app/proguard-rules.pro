# FameGram Production ProGuard / R8 Keep Rules

# Preserve Firestore data models used by DocumentSnapshot.toObject() / Firestore serialization
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }

# Keep Kotlin metadata and annotations for reflection-based Firestore & serialization consumers
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Firebase & Google Play Services / Play Billing / Credential Manager
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.android.billingclient.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# AndroidX WorkManager workers instantiated by reflection
-keep class com.example.notifications.WorldSyncWorker { *; }
-keep class com.example.notifications.FameGramMessagingService { *; }

# AndroidX Media3 / CameraX
-keep class androidx.media3.** { *; }
-keep class androidx.camera.** { *; }
