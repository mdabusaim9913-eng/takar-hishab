package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

object GoogleSignInHelper {
    private const val TAG = "Auth"

    fun isFirebaseReady(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun getWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        if (!isFirebaseReady(context)) return null
        return try {
            if (Firebase.auth.currentUser != null) return Firebase.auth.currentUser
            val activity = context.findActivity() ?: return null
            val webClientId = getWebClientId(context) ?: return null

            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                if (idToken.isBlank()) return null
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                authResult.user
            } else {
                null
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled or dismissed: ${e.message}", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Silent auto sign-in unavailable: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): GoogleSignInOutcome {
        if (!isFirebaseReady(context)) {
            return GoogleSignInOutcome.Error(
                "Firebase কনফিগারেশন (google-services.json) পাওয়া যায়নি।"
            )
        }
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Error("অ্যাক্টিভিটি পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")

        val webClientId = getWebClientId(context)
            ?: return GoogleSignInOutcome.Error(
                "Google সাইন-ইন কনফিগারেশন (default_web_client_id) পাওয়া যায়নি।"
            )

        return try {
            val credentialManager = CredentialManager.create(context)
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                if (idToken.isBlank()) {
                    return GoogleSignInOutcome.Error("Google টোকেন পাওয়া যায়নি। আবার চেষ্টা করুন।")
                }
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Error("সাইন ইন সফল হয়নি। অনুগ্রহ করে আবার চেষ্টা করুন।")
                }
            } else {
                GoogleSignInOutcome.Error("অপ্রত্যাশিত ক্রেডেনশিয়াল পাওয়া গেছে।")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign-In failed (CredentialManager)", e)
            GoogleSignInOutcome.Error(
                "Google সাইন ইন ব্যর্থ হয়েছে: ${e.errorMessage ?: e.localizedMessage ?: "আবার চেষ্টা করুন"}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            GoogleSignInOutcome.Error(
                "সাইন ইন করতে সমস্যা হয়েছে: ${e.localizedMessage ?: "ইন্টারনেট সংযোগ যাচাই করুন"}"
            )
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "ClearCredentialState warning: ${e.message}")
            } finally {
                if (isFirebaseReady(context)) {
                    Firebase.auth.signOut()
                }
            }
        }
    }
}
