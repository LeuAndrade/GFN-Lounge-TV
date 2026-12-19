package android.util

// JVM stand-in for the one Android log call made by SessionLog. Never included in the APK.
object Log {
    @JvmStatic fun i(tag:String, message:String): Int = tag.length+message.length
}
