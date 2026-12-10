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

    val showcaseSlides = remember {
        listOf(
            WelcomeShowcaseSlide(
                badge = "CREATOR SOCIAL FEED",
                title = "Share Moments, Reels & Live Stages",
                subtitle = "Publish photo carousels, vertical reels, 24h interactive stories, and real-time CameraX live broadcasts.",
                icon = Icons.Default.CameraAlt,
                accent = BrandCoral
            ),
            WelcomeShowcaseSlide(
                badge = "AI CELEBRITIES & COMMUNITIES",
                title = "Connect, Chat & Build Squads",
                subtitle = "DM lifelike AI creators, join trending interest communities, and collaborate on brand campaigns.",
                icon = Icons.Default.Verified,
                accent = BrandViolet
            ),
            WelcomeShowcaseSlide(
                badge = "BY EVOKIN STUDIOS",
                title = "Crafted for Next-Gen Creators",
                subtitle = "Multi-profile switching, animated analytics, cloud sync, and an evolving creator universe built by EVOKIN STUDIOS.",
                icon = Icons.Default.AutoAwesome,
                accent = BrandAmber
            )
        )
    }

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { showcaseSlides.size })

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

    // Gentle auto-advance on the welcome showcase pager
    LaunchedEffect(pagerState) {
        while (true) {
            kotlinx.coroutines.delay(4_200L)
            val next = (pagerState.currentPage + 1) % showcaseSlides.size
            runCatching { pagerState.animateScrollToPage(next) }
        }
    }

    val heroBgRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_feed_studio)
            .crossfade(true)
            .build()
    }
    val emblemRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_launcher_mark)
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Atmospheric hero studio photography backdrop
        AsyncImage(
            model = heroBgRequest,
            contentDescription = "Creator studio background",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.TopCenter)
        )

        // Rich obsidian gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x880D0B18),
                        0.32f to Color(0xCC0D0B18),
                        0.52f to DarkBackground,
                        1.0f to DarkBackground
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Organization Presenter Pill (EVOKIN STUDIOS)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x88151326),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            com.example.ui.theme.BrandApertureMagenta.copy(alpha = 0.65f),
                            com.example.ui.theme.BrandStarGold.copy(alpha = 0.65f)
                        )
                    )
                ),
                modifier = Modifier.testTag("welcome_evokin_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = com.example.ui.theme.BrandStarGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "EVOKIN STUDIOS  •  PRESENTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Center Brand Hero + Interactive 3-Slide Social Welcome Showcase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Iconic New FameGram Aperture-Starburst Logo in Glowing Ring
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(StoryRingGradient)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.BrandObsidianInk),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = emblemRequest,
                        contentDescription = "FameGram emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Fame",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Gram",
                        style = MaterialTheme.typography.displayLarge.copy(
                            brush = com.example.ui.theme.FameLogoGradient
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive Swipeable Social Welcome Card
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_showcase_pager")
                ) { page ->
                    val slide = showcaseSlides[page]
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xCC161426),
                        border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = slide.accent.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = slide.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = slide.accent,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFC2BED9),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Animated pill page indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(showcaseSlides.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) com.example.ui.theme.FameLogoGradient
                                    else Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x55FFFFFF)))
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick ecosystem highlights
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeaturePill(
                        icon = Icons.Default.CameraAlt,
                        label = "Posts & Reels",
                        tint = BrandCoral,
                        modifier = Modifier.weight(1f)
                    )
                    FeaturePill(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        label = "Live Studio",
                        tint = BrandAmber,
                        modifier = Modifier.weight(1f)
                    )
                    FeaturePill(
                        icon = Icons.Default.Verified,
                        label = "AI Celeb DMs",
                        tint = BrandViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom Auth CTAs + EVOKIN STUDIOS Footer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = Color(0x33FF3E6C),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = Color(0xFFFFB3C6),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (!isSigningIn && !isAutoChecking) {
                                com.example.ui.theme.CopperPrimaryGradient
                            } else {
                                Brush.linearGradient(listOf(Color(0xFF3E3A54), Color(0xFF2D2A3E)))
                            }
                        )
                ) {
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
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn || isAutoChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isAutoChecking) "Restoring studio..." else "Choosing Google account...",
                                style = MaterialTheme.typography.titleMedium
                            )
                        } else {
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        onContinueAsGuest()
                    },
                    enabled = !isSigningIn && !isAutoChecking,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0x48FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("continue_as_guest_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Explore as Guest",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = {
                        errorMessage = null
                        showDedicatedAdminDialog = true
                    },
                    enabled = !isSigningIn && !isAutoChecking,
                    modifier = Modifier.testTag("team_admin_login_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = Color(0xFFC2BED9),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Team / Admin Sign-In",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFC2BED9),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "EVOKIN STUDIOS • Cloud sync, multi-profile switching & creator analytics",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF938FB0),
                    textAlign = TextAlign.Center
                )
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
