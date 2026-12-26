package com.restandsip.app.domain.repository

import android.content.Context
import com.restandsip.app.domain.model.UserProfile

sealed interface AuthResult {
    data class Success(val profile: UserProfile) : AuthResult
    data class Error(val message: String, val isConfigMissing: Boolean = false) : AuthResult
    data object Cancelled : AuthResult
}

/**
 * Clean abstraction over authentication so the app works offline without Firebase
 * and can seamlessly switch to Google Sign-In + Firebase Auth once google-services.json is added.
 */
interface AuthRepository {
    val isFirebaseConfigured: Boolean
    fun getCurrentCloudProfile(): UserProfile?
    suspend fun signInWithGoogle(activityContext: Context): AuthResult
    suspend fun signOut()
}
