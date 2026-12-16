# Keep IME Service entry point
-keep public class com.don.slickkeyboard.ime.FlickVoiceImeService {
    public *;
}

# Keep DataStore Preferences protobuf classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn androidx.datastore.**
