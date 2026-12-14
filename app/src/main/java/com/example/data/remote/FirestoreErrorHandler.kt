package com.example.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): Nothing {
    val auth = Firebase.auth
    val user = auth.currentUser
    val providerInfo = JSONArray().apply {
        user?.providerData?.forEach { info ->
            put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName)
                    put("email", info.email)
                    put("photoUrl", info.photoUrl?.toString())
                }
            )
        }
    }
    val errInfo = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid)
                put("email", user?.email)
                put("emailVerified", user?.isEmailVerified)
                put("isAnonymous", user?.isAnonymous)
                put("tenantId", user?.tenantId)
                put("providerInfo", providerInfo)
            }
        )
    }
    val json = errInfo.toString()
    Log.e("FirestoreError", json, error)
    throw RuntimeException(json, error)
}

fun logFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
) {
    runCatching {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        val providerInfo = JSONArray().apply {
            user?.providerData?.forEach { info ->
                put(
                    JSONObject().apply {
                        put("providerId", info.providerId)
                        put("displayName", info.displayName)
                        put("email", info.email)
                        put("photoUrl", info.photoUrl?.toString())
                    }
                )
            }
        }
        val errInfo = JSONObject().apply {
            put("error", error.message ?: error.toString())
            put("operationType", operationType.name.lowercase())
            put("path", path)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", user?.uid)
                    put("email", user?.email)
                    put("emailVerified", user?.isEmailVerified)
                    put("isAnonymous", user?.isAnonymous)
                    put("tenantId", user?.tenantId)
                    put("providerInfo", providerInfo)
                }
            )
        }
        Log.e("FirestoreError", errInfo.toString(), error)
    }.onFailure {
        Log.e("FirestoreError", "Firestore error on $operationType ($path): ${error.message}", error)
    }
}
