package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.ui.strings.TvStrings
import com.example.ui.theme.LocalIsTvMode
import com.example.ui.theme.OeBoxPalette
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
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
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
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
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    strings: TvStrings,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val isTv = LocalIsTvMode.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val signInFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (isTv) {
            signInFocus.requestFocus()
        }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val startGoogleSignIn: () -> Unit = {
        errorMessage = null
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
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OeBoxPalette.ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_cinema),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.35f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OeBoxPalette.ObsidianBg.copy(alpha = 0.88f),
                            OeBoxPalette.ObsidianBg.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        if (isTv) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 56.dp, vertical = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    AdFreeBadge(strings.adFreeBadge)
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = OeBoxPalette.TextPrimary
                    )
                    Text(
                        text = strings.signInHeadline,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OeBoxPalette.CyanPrimary
                    )
                    Text(
                        text = strings.signInSubhead,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OeBoxPalette.TextSecondary,
                        modifier = Modifier.widthIn(max = 560.dp)
                    )
                    AuthErrorCard(errorMessage)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoogleSignInActionButton(
                            strings = strings,
                            isLoading = isLoading,
                            onClick = startGoogleSignIn,
                            modifier = Modifier
                                .focusRequester(signInFocus)
                                .testTag("google_sign_in_button")
                        )
                        LanguageToggleActionButton(strings = strings, onClick = onToggleLanguage)
                    }
                }

                AuthFeatureSummaryCard(
                    strings = strings,
                    iconSize = 140,
                    modifier = Modifier.weight(0.8f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art),
                    contentDescription = strings.appTitle,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
                AdFreeBadge(strings.adFreeBadge)
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displayLarge,
                    color = OeBoxPalette.TextPrimary
                )
                Text(
                    text = strings.signInHeadline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OeBoxPalette.CyanPrimary
                )
                Text(
                    text = strings.signInSubhead,
                    style = MaterialTheme.typography.bodyLarge,
                    color = OeBoxPalette.TextSecondary
                )
                AuthErrorCard(errorMessage)

                GoogleSignInActionButton(
                    strings = strings,
                    isLoading = isLoading,
                    onClick = startGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                )

                LanguageToggleActionButton(
                    strings = strings,
                    onClick = onToggleLanguage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )

                AuthFeatureSummaryCard(
                    strings = strings,
                    iconSize = 72,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AdFreeBadge(text: String) {
    Surface(
        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.CyanContainer.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = OeBoxPalette.CyanPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = OeBoxPalette.CyanPrimary
            )
        }
    }
}

@Composable
private fun AuthErrorCard(errorMessage: String?) {
    if (errorMessage != null) {
        Surface(
            colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.ErrorCoral.copy(alpha = 0.16f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = errorMessage,
                color = OeBoxPalette.ErrorCoral,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun GoogleSignInActionButton(
    strings: TvStrings,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = OeBoxPalette.CyanPrimary,
            contentColor = Color(0xFF041B29),
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF041B29)
        ),
        border = ButtonDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, OeBoxPalette.CyanPrimary))
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color(0xFF041B29)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(strings.signingIn)
        } else {
            Icon(
                imageVector = Icons.Default.Login,
                contentDescription = strings.signInButton,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(strings.signInButton)
        }
    }
}

@Composable
private fun LanguageToggleActionButton(
    strings: TvStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.testTag("auth_language_toggle"),
        colors = ButtonDefaults.colors(
            containerColor = OeBoxPalette.SurfaceVariantDark,
            contentColor = OeBoxPalette.TextPrimary,
            focusedContainerColor = OeBoxPalette.VioletSecondary,
            focusedContentColor = Color(0xFF1E1042)
        )
    ) {
        Text(if (strings.navHome == "ملفاتي") "English" else "العربية")
    }
}

@Composable
private fun AuthFeatureSummaryCard(
    strings: TvStrings,
    iconSize: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        colors = SurfaceDefaults.colors(containerColor = OeBoxPalette.SurfaceDark.copy(alpha = 0.88f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (iconSize >= 100) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art),
                    contentDescription = strings.appTitle,
                    modifier = Modifier
                        .size(iconSize.dp)
                        .clip(RoundedCornerShape(28.dp))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleFilled,
                    contentDescription = null,
                    tint = OeBoxPalette.CyanPrimary
                )
                Text(
                    text = "Media3 4K / HLS / MP3",
                    style = MaterialTheme.typography.titleMedium,
                    color = OeBoxPalette.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = OeBoxPalette.EmeraldTertiary
                )
                Text(
                    text = strings.settingsStorage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OeBoxPalette.TextSecondary
                )
            }
        }
    }
}
