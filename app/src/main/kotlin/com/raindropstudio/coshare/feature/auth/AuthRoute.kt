package com.raindropstudio.coshare.feature.auth

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.raindropstudio.coshare.BuildConfig
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.navigation.LocalSnackbarHostState
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun AuthRoute(
  viewModel: AuthViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = LocalSnackbarHostState.current

  val resolvedError = uiState.errorMessage?.asString()
  val missingClientIdMessage = stringResource(R.string.auth_google_missing_client_id)
  LaunchedEffect(resolvedError) {
    if (resolvedError != null) {
      snackbarHostState.showSnackbar(resolvedError)
      viewModel.onAction(AuthAction.DismissError)
    }
  }

  AuthScreen(
    uiState = uiState,
    onAction = viewModel::onAction,
    onLaunchGoogleSignIn = {
      val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
      if (webClientId.isBlank()) {
        viewModel.onAction(AuthAction.ReportGoogleSignInError(missingClientIdMessage))
        return@AuthScreen
      }
      scope.launch {
        viewModel.onAction(AuthAction.RequestGoogleSignIn)
        launchGoogleCredentialSignIn(
          context = context,
          webClientId = webClientId,
          onSuccess = { idToken, nonce ->
            viewModel.onAction(AuthAction.SubmitGoogleToken(idToken, nonce))
          },
          onCancel = { viewModel.onAction(AuthAction.CancelGoogleSignIn) },
          onError = { message -> viewModel.onAction(AuthAction.ReportGoogleSignInError(message)) },
        )
      }
    },
  )
}

private suspend fun launchGoogleCredentialSignIn(
  context: Context,
  webClientId: String,
  onSuccess: (idToken: String, nonce: String) -> Unit,
  onCancel: () -> Unit,
  onError: (String?) -> Unit,
) {
  val rawNonce = UUID.randomUUID().toString()
  val hashedNonce = sha256Hex(rawNonce)
  val credentialManager = CredentialManager.create(context)

  suspend fun requestWithFilter(authorizedOnly: Boolean): androidx.credentials.GetCredentialResponse {
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(authorizedOnly)
      .setServerClientId(webClientId)
      .setAutoSelectEnabled(authorizedOnly)
      .setNonce(hashedNonce)
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()
    return credentialManager.getCredential(request = request, context = context)
  }

  val result = try {
    try {
      requestWithFilter(authorizedOnly = true)
    } catch (_: NoCredentialException) {
      requestWithFilter(authorizedOnly = false)
    }
  } catch (_: GetCredentialCancellationException) {
    onCancel()
    return
  } catch (_: NoCredentialException) {
    // Google found no usable account for this app on this phone (none added, or the app's
    // signing key is not registered). Say what a person can do about it.
    onError(context.getString(R.string.auth_google_no_account))
    return
  } catch (_: GetCredentialException) {
    onError(null)
    return
  }

  val credential = result.credential
  if (credential is CustomCredential &&
    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
  ) {
    val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
    onSuccess(googleCredential.idToken, rawNonce)
  } else {
    onError(null)
  }
}

private fun sha256Hex(input: String): String {
  val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
  return digest.joinToString(separator = "") { "%02x".format(it) }
}
