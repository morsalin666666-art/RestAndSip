package com.restandsip.app.data.remote

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.restandsip.app.BuildConfig
import com.restandsip.app.domain.model.UserProfile
import com.restandsip.app.domain.repository.AuthRepository
import com.restandsip.app.domain.repository.AuthResult
import kotlinx.coroutines.tasks.await

/**
 * Firebase Auth + Google Credential Manager implementation.
 * Safely stays dormant (no crashes) until app/google-services.json is placed in the project.
 */
class FirebaseAuthRepository(
    private val appContext: Context
) : AuthRepository {

    override val isFirebaseConfigured: Boolean
        get() = BuildConfig.FIREBASE_CONFIGURED && runCatching {
            FirebaseApp.getApps(appContext).isNotEmpty()
        }.getOrDefault(false)

    override fun getCurrentCloudProfile(): UserProfile? {
        if (!isFirebaseConfigured) return null
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return null
        return UserProfile(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            isSignedIn = true,
            isCloudBacked = true
        )
    }

    override suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        if (!isFirebaseConfigured) {
            return AuthResult.Error(
                message = "Firebase is not yet configured. Add app/google-services.json to enable Google Sign-In.",
                isConfigMissing = true
            )
        }

        // Generated automatically by the google-services Gradle plugin from google-services.json.
        val webClientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        if (webClientIdRes == 0) {
            return AuthResult.Error(
                message = "Missing default_web_client_id. Enable Google Sign-In in Firebase Console and re-download google-services.json.",
                isConfigMissing = true
            )
        }

        return try {
            val webClientId = appContext.getString(webClientIdRes)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = FirebaseAuth.getInstance()
                    .signInWithCredential(firebaseCredential)
                    .await()
                val user = authResult.user
                    ?: return AuthResult.Error("Sign-in succeeded but no user was returned.")

                AuthResult.Success(
                    UserProfile(
                        uid = user.uid,
                        displayName = user.displayName,
                        email = user.email,
                        isSignedIn = true,
                        isCloudBacked = true
                    )
                )
            } else {
                AuthResult.Error("Unsupported credential type returned.")
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
    }
}
