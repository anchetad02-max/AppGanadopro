package com.example.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.FarmProfilePrefs
import com.example.data.LivestockRepository
import com.example.data.LocalLivestockDatabase
import com.example.data.StrawCatalogStore
import com.example.drive.DriveBackupStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@SuppressLint("DiscouragedApi")
private fun resolveStringResource(context: Context, name: String): String? {
    val appCtx = context.applicationContext ?: context
    val resId = appCtx.resources.getIdentifier(name, "string", appCtx.packageName)
    if (resId == 0) return null
    return runCatching { appCtx.getString(resId) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
}

fun isFirebaseConfigured(context: Context): Boolean {
    val appCtx = context.applicationContext ?: context
    if (runCatching { FirebaseApp.getApps(appCtx).isNotEmpty() }.getOrDefault(false)) {
        return true
    }
    if (runCatching { FirebaseApp.initializeApp(appCtx) != null }.getOrDefault(false)) {
        return true
    }
    val appId = resolveStringResource(appCtx, "google_app_id") ?: return false
    val apiKey = resolveStringResource(appCtx, "google_api_key") ?: return false
    val optionsBuilder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
    resolveStringResource(appCtx, "project_id")?.let { optionsBuilder.setProjectId(it) }
    resolveStringResource(appCtx, "gcm_defaultSenderId")?.let { optionsBuilder.setGcmSenderId(it) }
    resolveStringResource(appCtx, "google_storage_bucket")?.let { optionsBuilder.setStorageBucket(it) }
    val initialized = runCatching {
        FirebaseApp.initializeApp(appCtx, optionsBuilder.build())
    }.isSuccess
    return initialized || runCatching { FirebaseApp.getApps(appCtx).isNotEmpty() }.getOrDefault(false)
}

private fun resolveWebClientId(context: Context): String? =
    resolveStringResource(context, "default_web_client_id")

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseConfigured(context)) {
        onUnauthenticated()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    if (!isFirebaseConfigured(context)) {
        onAuthError("Esta versión se ejecuta en modo dispositivo. Toca \"Entrar a GanadoPro\" o usa Drive y Agenda del teléfono.")
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onAuthError("Falta el identificador web de Google Sign-In en esta compilación. Puedes continuar en modo local y respaldar en Google Drive del teléfono.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activityContext = context as? Activity
            if (activityContext == null) {
                onAuthError("No se pudo iniciar la ventana de autenticación.")
                return@launch
            }
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipo de credencial inesperado.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials found on device: ${e.message}", e)
            onAuthError("No se encontró una cuenta Google activa para iniciar sesión en este teléfono. Agrega una cuenta en Ajustes o usa el Modo local.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = if (
                raw.contains("16:") ||
                raw.contains("UNREGISTERED", ignoreCase = true) ||
                raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                raw.contains("Developer console", ignoreCase = true)
            ) {
                "Google Sign-In no está autorizado para la firma de este APK en este dispositivo. Puedes usar el Modo local y conectar tu agenda y copias de Excel directamente con las cuentas del teléfono."
            } else {
                raw.ifBlank { "No se pudo iniciar sesión con Google." }
            }
            onAuthError(friendly)
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBeforeClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            onBeforeClick()
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag("google_sign_in_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.sign_in_google),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}

suspend fun clearAllDeviceData(context: Context) {
    val appCtx = context.applicationContext
    withContext(Dispatchers.IO) {
        runCatching { LocalLivestockDatabase.clearAllLocalData(appCtx) }
        runCatching { StrawCatalogStore.clearAll(appCtx) }
        runCatching { DriveBackupStore.clearAll(appCtx) }
        runCatching { FarmProfilePrefs.clearAll(appCtx) }
    }
}

fun deleteCloudAccountAndData(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit = {}
) {
    if (!isFirebaseConfigured(context)) {
        onError("No hay una cuenta en la nube activa en esta compilación.")
        return
    }
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError("Debes iniciar sesión con Google para eliminar tu cuenta en la nube.")
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onError("No se pudo verificar tu cuenta de Google en esta compilación.")
        return
    }
    val activityContext = context as? Activity
    if (activityContext == null) {
        onError("No se pudo abrir la confirmación de seguridad de Google.")
        return
    }

    val targetUid = user.uid
    val expectedEmail = user.email?.trim().orEmpty()

    scope.launch {
        try {
            // Re-authenticate first so the user can safely cancel without losing data
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                onError("No se pudo confirmar tu identidad con Google.")
                return@launch
            }
            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
            if (expectedEmail.isNotBlank() && !googleCred.id.equals(expectedEmail, ignoreCase = true)) {
                onError("Selecciona la misma cuenta de Google ($expectedEmail) para confirmar la eliminación.")
                return@launch
            }
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            user.reauthenticate(firebaseCred).await()

            withContext(NonCancellable) {
                val repo = LivestockRepository(context.applicationContext, targetUid)
                val wipeResult = repo.deleteAllUserData()
                if (wipeResult.isFailure) {
                    onError("No se pudieron borrar todos los registros de la nube. Verifica tu conexión e intenta de nuevo.")
                    return@withContext
                }
                user.delete().await()
                clearAllDeviceData(context.applicationContext)
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                runCatching { Firebase.auth.signOut() }
                onSuccess()
            }
        } catch (_: GetCredentialCancellationException) {
            onCancelled()
        } catch (_: Exception) {
            onError("No se pudo completar la eliminación de la cuenta. Verifica tu conexión e intenta nuevamente.")
        }
    }
}
