package com.example.cloud

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.util.DataSaverManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInOutcome {
  data class Success(val user: FirebaseUser) : GoogleSignInOutcome
  data object Cancelled : GoogleSignInOutcome
  data class Error(val message: String) : GoogleSignInOutcome
}

object GoogleAuthManager {
  private const val TAG = "GoogleAuth"
  private const val PREFS_NAME = "cloud_sync_prefs"
  private const val KEY_PREFER_CHOOSER = "key_prefer_account_chooser"

  @Volatile
  private var warmedUp = false

  fun getCurrentUser(): FirebaseUser? {
    return try {
      Firebase.auth.currentUser
    } catch (e: Exception) {
      Log.w(TAG, "Unable to read FirebaseAuth currentUser", e)
      null
    }
  }

  /**
   * One-shot foreground warm-up so CredentialManager, FirebaseAuth, and Identity Toolkit TLS/reCAPTCHA
   * config are initialized before the user taps Sign In.
   */
  suspend fun warmUp(context: Context) {
    if (warmedUp) return
    if (!DataSaverManager.isInternetAllowed(context)) return
    withContext(Dispatchers.IO) {
      try {
        CredentialManager.create(context.applicationContext)
      } catch (e: Exception) {
        Log.d(TAG, "CredentialManager warmup skipped: ${e.message}")
      }
      try {
        Firebase.auth.initializeRecaptchaConfig().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.d(TAG, "FirebaseAuth recaptcha warmup note: ${e.message}")
      }
      warmedUp = true
    }
  }

  suspend fun signInWithGoogle(
    activity: Activity,
    onAccountPicked: (displayName: String?, email: String?) -> Unit = { _, _ -> }
  ): GoogleSignInOutcome {
    getCurrentUser()?.let { existing ->
      return GoogleSignInOutcome.Success(existing)
    }

    return try {
      val serverClientId = activity.getString(R.string.default_web_client_id).trim()
      if (serverClientId.isEmpty()) {
        return GoogleSignInOutcome.Error("Google Sign-In client configuration is missing.")
      }

      val credentialManager = CredentialManager.create(activity)
      val prefs = activity.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val preferChooser = prefs.getBoolean(KEY_PREFER_CHOOSER, false)

      var credential: androidx.credentials.Credential? = null

      // Fast path: check cached authorized Google account first (1 option per request for API 36 safety).
      if (!preferChooser) {
        try {
          val fastOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()
          val fastRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fastOption)
            .build()
          val fastResponse = credentialManager.getCredential(
            context = activity,
            request = fastRequest
          )
          credential = fastResponse.credential
        } catch (e: GetCredentialCancellationException) {
          Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
          return GoogleSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
          Log.d(TAG, "No cached authorized Google credential; falling back to Google sheet")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.d(TAG, "Fast credential lookup fell back to Google sheet: ${e.message}")
        }
      }

      // Interactive path: dedicated GetSignInWithGoogleOption request (1 option per request)
      if (credential == null) {
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val interactiveRequest = GetCredentialRequest.Builder()
          .addCredentialOption(signInWithGoogleOption)
          .build()
        val response = credentialManager.getCredential(
          context = activity,
          request = interactiveRequest
        )
        credential = response.credential
      }

      if (credential !is CustomCredential ||
        credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        return GoogleSignInOutcome.Error("Unsupported credential type returned.")
      }

      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      onAccountPicked(googleIdTokenCredential.displayName, googleIdTokenCredential.id)

      val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = withContext(Dispatchers.IO) {
        Firebase.auth.signInWithCredential(firebaseCredential).await()
      }
      val user = authResult.user
        ?: return GoogleSignInOutcome.Error("Google Sign-In completed without an active account.")

      prefs.edit().putBoolean(KEY_PREFER_CHOOSER, false).apply()
      GoogleSignInOutcome.Success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
      GoogleSignInOutcome.Cancelled
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google accounts available on device", e)
      GoogleSignInOutcome.Error("No Google account found on this device. Add a Google account in device settings and try again.")
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager sign-in failed", e)
      GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: e.message ?: "Google Sign-In failed.")
    } catch (e: GoogleIdTokenParsingException) {
      Log.e(TAG, "Failed to parse Google ID token", e)
      GoogleSignInOutcome.Error("Failed to verify Google Sign-In token.")
    } catch (e: Exception) {
      Log.e(TAG, "Firebase Google authentication failed", e)
      GoogleSignInOutcome.Error(e.message ?: "Authentication failed.")
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        context.applicationContext
          .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          .edit()
          .putBoolean(KEY_PREFER_CHOOSER, true)
          .apply()
      } catch (_: Exception) {}
      try {
        Firebase.auth.signOut()
      } catch (e: Exception) {
        Log.w(TAG, "Firebase signOut warning", e)
      }
      try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Clear credential state warning", e)
      }
    }
  }
}
