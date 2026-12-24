package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.StoryRingGradient
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.example.core.UserFacingErrorMapper
import com.example.engine.AdminSecurityEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.functions.functions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun checkPlayServicesAvailable(context: Context): Boolean {
    return try {
        val code = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        AuthErrorMapper.isPlayServicesStatusUsable(code)
    } catch (_: Throwable) {
        true
    }
}

/**
 * Silent session restore ONLY when the user did NOT explicitly sign out or switch accounts.
 * Uses `GetGoogleIdOption` exclusively for returning authorized sessions without trapping users
 * on a single Gmail account when they want to pick another account.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    skipAutoSignIn: Boolean = false,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (skipAutoSignIn) {
        onUnauthenticated()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    if (!checkPlayServicesAvailable(context)) {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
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
            val activityContext = context.findActivity() ?: run {
                onUnauthenticated()
                return@launch
            }
            val cred = credentialManager.getCredential(activityContext, request).credential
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

/**
 * Interactive Google Sign-In supporting ALL Gmail accounts on the Android device (Phase 1).
 *
 * - Always uses `GetSignInWithGoogleOption` exclusively in its own `GetCredentialRequest`
 *   so Android Credential Manager presents the full Google account picker.
 * - Optionally clears stale Credential Manager state beforehand (`forceAccountPicker = true`)
 *   so users switching Gmail accounts are never locked into a previously cached account.
 * - Checks Google Play Services availability and maps all Credential Manager + Firebase Auth
 *   exceptions into clear, safe messages without logging tokens or credentials.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    forceAccountPicker: Boolean = false,
    onAuthCancelled: () -> Unit = {}
) {
    if (!checkPlayServicesAvailable(context)) {
        onAuthError("Google Play Services is unavailable or needs an update on this device to sign in with Google.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In configuration error: empty Web Client ID.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activityContext = context.findActivity()
                ?: throw IllegalStateException("Activity context required for Google Sign-In")
            if (forceAccountPicker) {
                runCatching {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                }
            }
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: Throwable) {
            val mapped = AuthErrorMapper.mapException(e)
            Log.w(AUTH_TAG, "Google Sign-In status=${mapped.diagnosticCode}")
            if (mapped.isCancellation) {
                onAuthCancelled()
            } else {
                onAuthError(mapped.userMessage)
            }
        }
    }
}

/**
 * Re-authenticates the currently signed-in Google user via Credential Manager prior to
 * sensitive operations such as full account deletion (Phase 4).
 */
suspend fun reauthenticateCurrentGoogleUser(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    val currentUser = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("No authenticated Google account."))
    if (!checkPlayServicesAvailable(context)) {
        return Result.failure(IllegalStateException("Google Play Services is unavailable on this device."))
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (e: Exception) {
        return Result.failure(e)
    }
    val activityContext = context.findActivity()
        ?: return Result.failure(IllegalStateException("Activity context required for reauthentication."))

    return try {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
            .build()
        val cred = credentialManager.getCredential(activityContext, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
            currentUser.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Google reauthentication did not return a valid ID token."))
        }
    } catch (e: Throwable) {
        val mapped = AuthErrorMapper.mapException(e)
        Log.w(AUTH_TAG, "Google reauthentication status=${mapped.diagnosticCode}")
        Result.failure(IllegalStateException(mapped.userMessage))
    }
}

fun signOutWithCleanup(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: (suspend () -> Unit)? = null,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut?.invoke()
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Pre-sign-out cleanup skipped: ${e.message}")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

private data class WelcomeShowcaseSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color
)

@Composable
fun AuthScreen(
    skipAutoSignIn: Boolean = false,
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    onAdminAuthSuccess: () -> Unit = onAuthSuccess
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAutoChecking by remember(skipAutoSignIn) { mutableStateOf(!skipAutoSignIn) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDedicatedAdminDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isAutoChecking = false
    }

    val heroBgRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_landing_hero)
            .crossfade(true)
            .build()
    }
    val emblemRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_famegram_obsidian_logo)
            .crossfade(true)
            .build()
    }

    val glassInk = com.example.ui.theme.LiquidBlackBg
    val textPrimary = com.example.ui.theme.LiquidTextPrimary
    val textSecondary = com.example.ui.theme.LiquidTextSecondary
    val iceBlue = com.example.ui.theme.LiquidIceBlue

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glassInk)
    ) {
        // Full-bleed cinematic studio hero artwork softly darkened for Dark Liquid Glass depth
        AsyncImage(
            model = heroBgRequest,
            contentDescription = "FameGram creator studio key art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle pure-black Dark Liquid Glass vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x99050507),
                        0.28f to Color(0x45050507),
                        0.55f to Color(0xBA050507),
                        0.76f to Color(0xEE050507),
                        1.00f to glassInk
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Dark Liquid Glass FAMEGRAM badge + Team / Admin Sign-In button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                com.example.ui.theme.DarkLiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    elevated = true,
                    emphasizedEdge = true,
                    shadowElevation = 10.dp,
                    tintAlpha = 0.72f,
                    modifier = Modifier.testTag("welcome_evokin_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp)
                    ) {
                        AsyncImage(
                            model = emblemRequest,
                            contentDescription = "FameGram emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "FAMEGRAM",
                            style = MaterialTheme.typography.labelMedium,
                            color = textPrimary,
                            fontWeight = FontWeight.Black,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(2.0f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )
                    }
                }

                com.example.ui.theme.GlassIconButton(
                    icon = Icons.Default.AdminPanelSettings,
                    contentDescription = "Team or Admin Sign-In",
                    onClick = { showDedicatedAdminDialog = true },
                    tint = textSecondary,
                    testTag = "dedicated_admin_login_button"
                )
            }

            // Bottom Dark Liquid Glass panel with restored Google Sign-In + Offline Guest Mode
            com.example.ui.theme.DarkLiquidGlassSurface(
                shape = RoundedCornerShape(30.dp),
                elevated = false,
                emphasizedEdge = true,
                enableShimmer = true,
                shadowElevation = 20.dp,
                tintAlpha = 0.76f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(iceBlue.copy(alpha = 0.8f))
                        )
                        Text(
                            text = "EVOKEN STUDIOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(1.8f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )
                    }

                    Text(
                        text = "FameGram",
                        fontSize = androidx.compose.ui.unit.TextUnit(42f, androidx.compose.ui.unit.TextUnitType.Sp),
                        lineHeight = androidx.compose.ui.unit.TextUnit(44f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.Black,
                        color = textPrimary,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(-0.8f, androidx.compose.ui.unit.TextUnitType.Sp)
                    )

                    Text(
                        text = "Build your creator empire, launch viral reels, join communities, and sync across devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSecondary
                    )

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4B4),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Primary CTA: Restored Google Sign-In (Credential Manager + Firebase Auth)
                    Button(
                        enabled = !isSigningIn,
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                forceAccountPicker = true,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = textPrimary,
                            contentColor = glassInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = glassInk
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Signing in...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = glassInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Secondary Dark Liquid Glass CTA: Play Offline / Guest Mode
                    com.example.ui.theme.GlassButton(
                        text = "Play Offline (Guest Mode)",
                        leadingIcon = Icons.Default.PersonOutline,
                        onClick = {
                            errorMessage = null
                            onContinueAsGuest()
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "start_game_button"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = { showDedicatedAdminDialog = true },
                            enabled = !isSigningIn,
                            modifier = Modifier.testTag("team_admin_signin_link")
                        ) {
                            Text(
                                text = "Team / Admin Sign-In",
                                style = MaterialTheme.typography.labelMedium,
                                color = iceBlue.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDedicatedAdminDialog) {
        AdminDedicatedLoginDialog(
            onDismiss = { showDedicatedAdminDialog = false },
            onVerifyWithGoogle = { isFounderRecovery, codeInput, onDialogError, onDialogDone ->
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    forceAccountPicker = true,
                    onAuthSuccess = {
                        scope.launch {
                            try {
                                val user = Firebase.auth.currentUser
                                    ?: throw IllegalStateException("Google authentication did not complete.")
                                user.getIdToken(true).await()
                                if (isFounderRecovery) {
                                    Firebase.functions.getHttpsCallable("executeFounderRecovery")
                                        .call(hashMapOf("recoveryCode" to codeInput.trim().uppercase()))
                                        .await()
                                } else {
                                    Firebase.functions.getHttpsCallable("activateAdminInvitation")
                                        .call(hashMapOf("activationCode" to codeInput.trim().uppercase()))
                                        .await()
                                }
                                onDialogDone()
                                showDedicatedAdminDialog = false
                                onAdminAuthSuccess()
                            } catch (e: Exception) {
                                runCatching { Firebase.auth.signOut() }
                                onDialogError(UserFacingErrorMapper.messageFor(e, "admin"))
                            }
                        }
                    },
                    onAuthError = { msg -> onDialogError(msg) },
                    scope = scope,
                    onAuthCancelled = { onDialogError("Google Sign-In cancelled.") }
                )
            }
        )
    }
}

@Composable
private fun AdminDedicatedLoginDialog(
    onDismiss: () -> Unit,
    onVerifyWithGoogle: (
        isFounderRecovery: Boolean,
        codeInput: String,
        onDialogError: (String) -> Unit,
        onDialogDone: () -> Unit
    ) -> Unit
) {
    var recoveryMode by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        title = {
            Text(
                text = if (recoveryMode) "Emergency Founder Recovery" else "Team / Admin Sign-In",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !recoveryMode,
                        onClick = {
                            recoveryMode = false
                            localError = null
                        },
                        label = { Text("Admin Login") }
                    )
                    FilterChip(
                        selected = recoveryMode,
                        onClick = {
                            recoveryMode = true
                            localError = null
                        },
                        label = { Text("Founder Recovery") }
                    )
                }
                Text(
                    text = if (recoveryMode) {
                        "Sign in with your verified Primary Founder or Backup Owner Google account and enter a one-time recovery code (FG71-...)."
                    } else {
                        "Sign in directly to FameGram Admin with your invited Google email — no public creator profile required. Enter your one-time activation code if this is your first invite login."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it
                        localError = null
                    },
                    label = {
                        Text(if (recoveryMode) "One-Time Recovery Code (required)" else "Invitation Code (optional for active admins)")
                    },
                    singleLine = true,
                    enabled = !isVerifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dedicated_admin_code_input")
                )
                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandCoral
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isVerifying,
                onClick = {
                    if (recoveryMode) {
                        val formatErr = AdminSecurityEngine.validateFounderRecoveryCodeFormat(codeInput)
                        if (formatErr != null) {
                            localError = formatErr
                            return@Button
                        }
                    }
                    isVerifying = true
                    localError = null
                    onVerifyWithGoogle(
                        recoveryMode,
                        codeInput,
                        { err ->
                            isVerifying = false
                            localError = err
                        },
                        {
                            isVerifying = false
                        }
                    )
                },
                modifier = Modifier.testTag("dedicated_admin_continue_btn")
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (recoveryMode) "Verify & Recover" else "Continue with Google")
            }
        },
        dismissButton = {
            TextButton(enabled = !isVerifying, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun FeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF171526),
        border = BorderStroke(1.dp, Color(0x1EFFFFFF)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFEAE8F6),
                maxLines = 1
            )
        }
    }
}
