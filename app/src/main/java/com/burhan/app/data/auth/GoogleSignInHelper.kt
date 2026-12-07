package com.burhan.app.data.auth

import android.app.Activity
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import org.json.JSONObject

data class GoogleAccountInfo(val subject: String, val email: String, val displayName: String)

sealed interface GoogleResult {
    data class Success(val info: GoogleAccountInfo) : GoogleResult
    data object Cancelled : GoogleResult
    data object NoAccount : GoogleResult
    data object Failed : GoogleResult
}

/** Google sign-in through Credential Manager. Needs a free OAuth Web client ID (see README). */
class GoogleSignInHelper(
    private val context: android.content.Context,
    private val webClientId: String,
) {
    val isConfigured: Boolean get() = webClientId.isNotBlank()

    suspend fun signIn(activity: Activity): GoogleResult {
        if (!isConfigured) return GoogleResult.Failed
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val result = CredentialManager.create(context).getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                val subject = subjectFromJwt(google.idToken) ?: google.id
                GoogleResult.Success(
                    GoogleAccountInfo(
                        subject = subject,
                        email = google.id,
                        displayName = google.displayName ?: google.id.substringBefore('@'),
                    ),
                )
            } else {
                GoogleResult.Failed
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleResult.Cancelled
        } catch (e: NoCredentialException) {
            GoogleResult.NoAccount
        } catch (e: GetCredentialException) {
            GoogleResult.Failed
        } catch (e: GoogleIdTokenParsingException) {
            GoogleResult.Failed
        }
    }

    private fun subjectFromJwt(jwt: String): String? = runCatching {
        val payload = jwt.split(".")[1]
        val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
        JSONObject(json).optString("sub").ifBlank { null }
    }.getOrNull()
}
