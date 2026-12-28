package com.dantweet.loungeflightcontrol.data.cloud

import androidx.credentials.exceptions.NoCredentialException
import android.app.PendingIntent
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthTokenResult {
    data class Token(val accessToken: String) : AuthTokenResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : AuthTokenResult
    data class Error(val message: String) : AuthTokenResult
}

sealed interface SignInResult {
    data class Success(val email: String) : SignInResult
    data object Cancelled : SignInResult
    /** AJUSTE (Rodada 12, auditoria Q11): nenhuma conta Google disponível neste aparelho. */
    data object NoAccount : SignInResult
    data class Error(val message: String) : SignInResult
}

/**
 * Google authentication for cloud backup.
 * - Identity: Credential Manager + Sign in with Google (Google Identity Services)
 * - Drive authorization: Play Services AuthorizationClient (drive.appdata scope)
 * Tokens are never persisted — the AuthorizationClient manages them internally;
 * only the account email is stored (for the "Conectado como" UI).
 */
@Singleton
class GoogleAuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: CloudBackupPreferences
) {
    val signedInEmail: Flow<String> = prefs.signedInEmail

    /** Must be called with an Activity context (Credential Manager shows UI). */
    suspend fun signIn(activityContext: Context): SignInResult {
        val option = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        return try {
            val response = CredentialManager.create(activityContext)
                .getCredential(activityContext, request)
            val credential = GoogleIdTokenCredential.createFrom(response.credential.data)
            val email = credential.id
            prefs.setSignedInEmail(email)
            // AJUSTE (auditoria de segurança): nunca logar o e-mail da conta —
            // Log.i roda também em builds Release, direto no Logcat do sistema.
            Log.i(TAG, "Signed in")
            SignInResult.Success(email)
        } catch (e: GetCredentialCancellationException) {
            Log.i(TAG, "Sign-in cancelled by user")
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            // AJUSTE (Rodada 12, auditoria Q11): sem conta no aparelho não é falha técnica.
            Log.i(TAG, "No Google account available")
            SignInResult.NoAccount
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Cancelamento da corrotina (tela fechada) não vira erro de login.
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sign-in failed", e)
            SignInResult.Error(e.message ?: "sign-in failed")
        }
    }

    suspend fun signOut() {
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        }.onFailure { Log.w(TAG, "clearCredentialState failed", it) }
        prefs.clearAll()
        // AJUSTE (Rodada 12, auditoria S06): sair da conta cancela o envio agendado do modo viagem.
        TravelModeBackupWorker.cancelPending(context)
        Log.i(TAG, "Signed out")
    }

    /**
     * Resolves a Drive access token via AuthorizationClient. Silent when the user
     * already consented; otherwise returns the consent PendingIntent for the UI
     * to launch. Never persisted.
     */
    suspend fun getAccessToken(): AuthTokenResult {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
            .build()
        return try {
            val result = Identity.getAuthorizationClient(context).authorize(request).await()
            when {
                result.hasResolution() -> {
                    val pi = result.pendingIntent
                    if (pi != null) AuthTokenResult.NeedsConsent(pi)
                    else AuthTokenResult.Error("authorization requires consent but no intent provided")
                }
                result.accessToken != null -> AuthTokenResult.Token(result.accessToken!!)
                else -> AuthTokenResult.Error("authorization returned no token")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Drive authorization failed", e)
            AuthTokenResult.Error(e.message ?: "authorization failed")
        }
    }

    companion object {
        private const val TAG = "CloudBackup"
        private const val WEB_CLIENT_ID =
            "655957581949-hoj5rpd0nk1hc9cfj5qnp6lrc829486d.apps.googleusercontent.com"
        private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    }
}
