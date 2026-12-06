package com.example.ui.motion

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.fameGramMotionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "famegram_motion_preferences"
)

/**
 * Three performance-calibrated graphics modes for FameGram 4.0.
 * NOTE: ULTRA_EXPERIENCE enhances visual rendering fidelity only and NEVER bypasses subscription entitlements.
 */
enum class GraphicsQualityMode(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    BATTERY_SAVER(
        id = "BATTERY_SAVER",
        displayName = "Battery Saver",
        subtitle = "Static frames, no backdrop blur, minimal particles"
    ),
    BALANCED(
        id = "BALANCED",
        displayName = "Balanced",
        subtitle = "Smooth transitions, frosted glass & animated frames"
    ),
    ULTRA_EXPERIENCE(
        id = "ULTRA_EXPERIENCE",
        displayName = "Ultra Experience",
        subtitle = "Full glass reflections, richer particles & premium shimmers"
    );

    companion object {
        fun fromId(raw: String?): GraphicsQualityMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

@Immutable
data class MotionSettings(
    val qualityMode: GraphicsQualityMode = GraphicsQualityMode.BALANCED,
    val glassBlurEnabled: Boolean = true,
    val animatedProfileFramesEnabled: Boolean = true,
    val celebrationParticlesEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val animationIntensity: Float = 1.0f // 0.5f .. 1.5f
) {
    val effectiveReducedMotion: Boolean
        get() = reducedMotionEnabled

    val allowContinuousFrames: Boolean
        get() = !reducedMotionEnabled &&
            animatedProfileFramesEnabled &&
            qualityMode != GraphicsQualityMode.BATTERY_SAVER

    val allowGlassBlur: Boolean
        get() = glassBlurEnabled &&
            qualityMode != GraphicsQualityMode.BATTERY_SAVER &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val allowParticles: Boolean
        get() = !reducedMotionEnabled &&
            celebrationParticlesEnabled &&
            qualityMode != GraphicsQualityMode.BATTERY_SAVER

    val allowCardShimmer: Boolean
        get() = !reducedMotionEnabled &&
            qualityMode != GraphicsQualityMode.BATTERY_SAVER

    val particleBudgetMultiplier: Float
        get() = when {
            !allowParticles -> 0f
            qualityMode == GraphicsQualityMode.ULTRA_EXPERIENCE -> 1.25f * animationIntensity.coerceIn(0.5f, 1.5f)
            else -> 0.85f * animationIntensity.coerceIn(0.5f, 1.5f)
        }

    fun scaleDurationMs(baseMs: Int): Int {
        if (reducedMotionEnabled) return 1
        val speedFactor = when (qualityMode) {
            GraphicsQualityMode.BATTERY_SAVER -> 0.72f
            GraphicsQualityMode.BALANCED -> 1.0f
            GraphicsQualityMode.ULTRA_EXPERIENCE -> 1.0f
        }
        return (baseMs * speedFactor).toInt().coerceAtLeast(80)
    }

    companion object {
        fun forPreset(mode: GraphicsQualityMode, current: MotionSettings = MotionSettings()): MotionSettings {
            return when (mode) {
                GraphicsQualityMode.BATTERY_SAVER -> current.copy(
                    qualityMode = mode,
                    glassBlurEnabled = false,
                    animatedProfileFramesEnabled = false,
                    celebrationParticlesEnabled = false,
                    animationIntensity = 0.75f
                )
                GraphicsQualityMode.BALANCED -> current.copy(
                    qualityMode = mode,
                    glassBlurEnabled = true,
                    animatedProfileFramesEnabled = true,
                    celebrationParticlesEnabled = true,
                    animationIntensity = 1.0f
                )
                GraphicsQualityMode.ULTRA_EXPERIENCE -> current.copy(
                    qualityMode = mode,
                    glassBlurEnabled = true,
                    animatedProfileFramesEnabled = true,
                    celebrationParticlesEnabled = true,
                    animationIntensity = 1.25f
                )
            }
        }
    }
}

/**
 * Runtime lifecycle & performance context provided to all animated composables.
 * Automatically pauses continuous frame/shimmer loops when the app is backgrounded.
 */
@Immutable
data class MotionRuntimeState(
    val settings: MotionSettings = MotionSettings(),
    val isAppForeground: Boolean = true,
    val systemAnimationsDisabled: Boolean = false
) {
    val isReducedMotion: Boolean
        get() = settings.reducedMotionEnabled || systemAnimationsDisabled

    val shouldRunContinuousAnimations: Boolean
        get() = isAppForeground && !isReducedMotion && settings.qualityMode != GraphicsQualityMode.BATTERY_SAVER

    val shouldAnimateProfileFrames: Boolean
        get() = isAppForeground && !isReducedMotion && settings.allowContinuousFrames

    val shouldRenderParticles: Boolean
        get() = isAppForeground && !isReducedMotion && settings.allowParticles
}

val LocalMotionRuntime = staticCompositionLocalOf { MotionRuntimeState() }

/**
 * Centralized FameGram 4.0 Design & Motion Tokens across all 5 Motion Intensity Levels.
 */
object MotionTokens {
    // 5 Motion Intensity Levels (in milliseconds)
    const val LEVEL1_MICRO_FAST_MS = 140
    const val LEVEL1_MICRO_MS = 220

    const val LEVEL2_TRANSITION_FAST_MS = 250
    const val LEVEL2_TRANSITION_MS = 320
    const val LEVEL2_SHEET_MS = 350

    const val LEVEL3_GAMEPLAY_MS = 560
    const val LEVEL3_COUNTER_MS = 640
    const val LEVEL3_POLL_MS = 520

    const val LEVEL4_SPECIAL_MS = 1_050
    const val LEVEL4_CONNECT_MS = 1_250

    const val LEVEL5_CELEBRATION_MS = 1_900

    // Corner Radius Tokens
    val RadiusSmallControl: Dp = 12.dp
    val RadiusCard: Dp = 18.dp
    val RadiusMediaCard: Dp = 22.dp
    val RadiusGlassNav: Dp = 30.dp
    val RadiusSheetTop: Dp = 28.dp

    // Glass Opacity & Blur Tokens
    const val GLASS_LIGHT_ALPHA = 0.86f
    const val GLASS_DARK_ALPHA = 0.82f
    const val GLASS_BORDER_LIGHT_ALPHA = 0.65f
    const val GLASS_BORDER_DARK_ALPHA = 0.18f
    val GlassBlurRadius: Dp = 18.dp

    // Easing Curves
    val StandardEmphasizedEasing: Easing = CubicBezierEasing(0.20f, 0.0f, 0.0f, 1.0f)
    val SmoothDecelerateEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    fun <T> microSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> navIndicatorSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.76f,
        stiffness = 380f
    )

    fun <T> gentleTransitionTween(durationMs: Int = LEVEL2_TRANSITION_MS): TweenSpec<T> = tween(
        durationMillis = durationMs,
        easing = FastOutSlowInEasing
    )
}

/**
 * Persists Motion & Graphics preferences cleanly in Jetpack DataStore without touching gameplay records.
 */
class MotionPreferencesManager(private val context: Context) {

    private object Keys {
        val QUALITY_MODE = stringPreferencesKey("graphics_quality_mode")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur_enabled")
        val ANIMATED_FRAMES = booleanPreferencesKey("animated_profile_frames_enabled")
        val PARTICLES = booleanPreferencesKey("celebration_particles_enabled")
        val HAPTICS = booleanPreferencesKey("haptic_feedback_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion_enabled")
        val INTENSITY = floatPreferencesKey("animation_intensity")
    }

    val settingsFlow: Flow<MotionSettings> = context.fameGramMotionDataStore.data
        .map { prefs ->
            MotionSettings(
                qualityMode = GraphicsQualityMode.fromId(prefs[Keys.QUALITY_MODE]),
                glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
                animatedProfileFramesEnabled = prefs[Keys.ANIMATED_FRAMES] ?: true,
                celebrationParticlesEnabled = prefs[Keys.PARTICLES] ?: true,
                hapticFeedbackEnabled = prefs[Keys.HAPTICS] ?: true,
                reducedMotionEnabled = prefs[Keys.REDUCED_MOTION] ?: false,
                animationIntensity = (prefs[Keys.INTENSITY] ?: 1.0f).coerceIn(0.5f, 1.5f)
            )
        }
        .catch { emit(MotionSettings()) }

    suspend fun saveSettings(settings: MotionSettings) {
        context.fameGramMotionDataStore.edit { prefs ->
            prefs[Keys.QUALITY_MODE] = settings.qualityMode.id
            prefs[Keys.GLASS_BLUR] = settings.glassBlurEnabled
            prefs[Keys.ANIMATED_FRAMES] = settings.animatedProfileFramesEnabled
            prefs[Keys.PARTICLES] = settings.celebrationParticlesEnabled
            prefs[Keys.HAPTICS] = settings.hapticFeedbackEnabled
            prefs[Keys.REDUCED_MOTION] = settings.reducedMotionEnabled
            prefs[Keys.INTENSITY] = settings.animationIntensity.coerceIn(0.5f, 1.5f)
        }
    }

    suspend fun selectQualityPreset(mode: GraphicsQualityMode, current: MotionSettings) {
        saveSettings(MotionSettings.forPreset(mode, current))
    }
}

/**
 * Provides lifecycle-aware [MotionRuntimeState] to the entire Compose hierarchy.
 * Reads Android's system `ANIMATOR_DURATION_SCALE` so reduced-motion accessibility is honored automatically.
 */
@Composable
fun ProvideFameGramMotion(
    settings: MotionSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }

    val systemDisabled = remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val runtime = remember(settings, isForeground, systemDisabled) {
        MotionRuntimeState(
            settings = settings,
            isAppForeground = isForeground,
            systemAnimationsDisabled = systemDisabled
        )
    }

    CompositionLocalProvider(LocalMotionRuntime provides runtime, content = content)
}

/**
 * Compact Activity Capsule event model with batching & priority coordination (Animation 09).
 */
enum class ActivityCapsuleCategory(val priority: Int) {
    ACHIEVEMENT(5),
    RANK_UP(4),
    VIRAL(4),
    PROMO_COMPLETE(3),
    COMMUNITY_GROWTH(2),
    REVENUE(2),
    FOLLOWERS(1)
}

@Immutable
data class ActivityCapsuleEvent(
    val id: String,
    val category: ActivityCapsuleCategory,
    val title: String,
    val detail: String = "",
    val deltaValue: Long = 0L,
    val suffixLabel: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Central Motion Event Dispatcher that batches rapid micro-events (like repeated follower or member ticks)
 * so the Dynamic Activity Capsule never spams or overlaps, and prioritizes major events cleanly.
 */
class MotionEventDispatcher {
    private val _activeCapsule = MutableStateFlow<ActivityCapsuleEvent?>(null)
    val activeCapsule: StateFlow<ActivityCapsuleEvent?> = _activeCapsule.asStateFlow()

    private val _pendingCelebration = MutableStateFlow<String?>(null)
    val pendingCelebration: StateFlow<String?> = _pendingCelebration.asStateFlow()

    fun emitCapsule(event: ActivityCapsuleEvent) {
        val current = _activeCapsule.value
        if (current != null) {
            // Batch identical category events into a single aggregated capsule
            if (current.category == event.category && (event.timestampMs - current.timestampMs) < 4_500L) {
                val combinedDelta = current.deltaValue + event.deltaValue
                _activeCapsule.value = event.copy(
                    id = current.id,
                    deltaValue = combinedDelta,
                    timestampMs = event.timestampMs
                )
                return
            }
            // Only preempt if the new event has equal or higher priority
            if (event.category.priority < current.category.priority) {
                return
            }
        }
        _activeCapsule.value = event
    }

    fun dismissCapsule(id: String? = null) {
        if (id == null || _activeCapsule.value?.id == id) {
            _activeCapsule.value = null
        }
    }

    fun requestCelebration(key: String): Boolean {
        if (_pendingCelebration.value != null) return false
        _pendingCelebration.value = key
        return true
    }

    fun clearCelebration() {
        _pendingCelebration.value = null
    }
}
