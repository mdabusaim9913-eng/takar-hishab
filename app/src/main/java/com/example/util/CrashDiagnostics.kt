package com.example.util

import android.content.Context
import android.util.Log

/**
 * Lightweight uncaught-exception recorder that persists a concise summary of the last crash
 * before delegating to the system's default handler. If no crash occurred, nothing is shown.
 */
object CrashDiagnostics {
    private const val TAG = "CrashDiagnostics"
    private const val PREFS_NAME = "takar_hishab_crash_diag"
    private const val KEY_LAST_CRASH = "last_crash_summary"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val summary = formatThrowable(thread.name, throwable)
                    Log.e(TAG, "Uncaught exception recorded:\n$summary", throwable)
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH, summary)
                        .commit()
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun getLastCrashReport(context: Context): String? {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CRASH, null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun clearLastCrashReport(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        }
    }

    internal fun formatThrowable(threadName: String, throwable: Throwable): String {
        val rootCause = generateSequence(throwable) { it.cause }.last()
        val topType = throwable::class.java.simpleName.ifBlank { throwable::class.java.name }
        val rootType = rootCause::class.java.simpleName.ifBlank { rootCause::class.java.name }
        val msg = (rootCause.message ?: throwable.message ?: "Unknown error").take(260)
        val appFrames = rootCause.stackTrace
            .filter { it.className.startsWith("com.example") }
            .take(3)
            .ifEmpty { rootCause.stackTrace.take(3).toList() }
            .joinToString("\n") { "  at ${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }
        return buildString {
            append("[$threadName] ")
            append(if (topType == rootType) topType else "$topType -> $rootType")
            append(": ")
            append(msg)
            if (appFrames.isNotBlank()) {
                append("\n")
                append(appFrames)
            }
        }
    }
}
