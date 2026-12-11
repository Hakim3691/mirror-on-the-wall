# Keep MediaPipe and TensorFlow Lite classes used through JNI.
-keep class com.google.mediapipe.** { *; }
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.gpu.** { *; }

# Keep OkHttp platform classes.
-dontwarn okhttp3.**
-dontwarn okio.**

# Optional classes that ship inside MediaPipe and AutoValue. The app never calls them.
-dontwarn com.google.mediapipe.proto.**
-dontwarn javax.lang.model.**
-dontwarn autovalue.shaded.**

# DataStore, WorkManager and Kotlin coroutines use reflection in places.
-keepclassmembers class * extends androidx.work.ListenableWorker { <init>(...); }
-dontwarn org.jetbrains.annotations.**
