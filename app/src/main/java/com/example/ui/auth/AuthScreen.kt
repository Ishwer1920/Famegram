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

    LaunchedEffect(skipAutoSignIn) {
        if (skipAutoSignIn) {
            isAutoChecking = false
            return@LaunchedEffect
        }
        withFrameNanos { }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            skipAutoSignIn = false,
            onAuthSuccess = {
                isAutoChecking = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAutoChecking = false
            },
            scope = scope
        )
    }

    val heroBgRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_landing_hero)
            .crossfade(true)
            .build()
    }
    val emblemRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_launcher_mark)
            .crossfade(true)
            .build()
    }

    val accentLavender = Color(0xFFB79CFF)
    val deepObsidian = Color(0xFF06060B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepObsidian)
    ) {
        // Full-bleed cinematic studio hero artwork
        AsyncImage(
            model = heroBgRequest,
            contentDescription = "FameGram creator studio key art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Seamless vertical cinematic poster vignette fading cleanly into pure obsidian
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x6605080F),
                        0.28f to Color(0x1805080F),
                        0.56f to Color(0xAA06060B),
                        0.76f to Color(0xF506060B),
                        1.00f to deepObsidian
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal official top bar: EVOKIN STUDIOS emblem left, subtle Admin/Team icon right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("welcome_evokin_badge")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x990B0E17))
                            .padding(2.dp)
                            .clip(CircleShape)
                    ) {
                        AsyncImage(
                            model = emblemRequest,
                            contentDescription = "FameGram official emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = "EVOKIN STUDIOS",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(2.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                    )
                }

                // Clean translucent circular button for Team / Admin access (keeps main CTA stack pure)
                Surface(
                    onClick = {
                        if (!isSigningIn && !isAutoChecking) {
                            errorMessage = null
                            showDedicatedAdminDialog = true
                        }
                    },
                    shape = CircleShape,
                    color = Color(0x66101522),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("team_admin_login_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Team / Admin Sign-In",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom editorial title lockup + crisp two-button CTA stack
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Editorial category dash + label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentLavender)
                    )
                    Text(
                        text = "CREATOR LIFE SIMULATOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE6E4F0),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(2.0f, androidx.compose.ui.unit.TextUnitType.Sp)
                    )
                }

                // Bold official FameGram display poster wordmark
                Column(verticalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Text(
                        text = "FAME",
                        fontSize = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp),
                        lineHeight = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp),
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "GRAM",
                            fontSize = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp),
                            lineHeight = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp),
                            fontWeight = FontWeight.Black,
                            color = accentLavender,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x33B79CFF),
                            border = BorderStroke(1.dp, accentLavender.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "SIM",
                                color = accentLavender,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "From your first post to global stardom.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFBFC4D6)
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (errorMessage != null) {
                    Surface(
                        color = Color(0x33FF3E6C),
                        border = BorderStroke(1.dp, Color(0x55FF3E6C)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = Color(0xFFFFB3C6),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Primary CTA Pill: Continue with Google
                Button(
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
                    enabled = !isSigningIn && !isAutoChecking,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentLavender,
                        disabledContainerColor = Color(0xFF3E3A54),
                        contentColor = Color(0xFF0A0912),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("google_sign_in_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isSigningIn || isAutoChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isAutoChecking -> "Restoring studio..."
                                    isSigningIn -> "Signing in..."
                                    else -> "Continue with Google"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (!isSigningIn && !isAutoChecking) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Secondary Dark Glass Pill: Explore as Guest
                Surface(
                    onClick = {
                        if (!isSigningIn && !isAutoChecking) {
                            errorMessage = null
                            onContinueAsGuest()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC11121A),
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("continue_as_guest_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Explore as Guest",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Free Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF9EA2B8),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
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
