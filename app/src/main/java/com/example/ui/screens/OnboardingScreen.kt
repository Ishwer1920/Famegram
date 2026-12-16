package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.absoluteValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.copyPickedMediaToAppStorage
import com.example.engine.AvatarCatalog
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.InteractiveAvatarPickerBox
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeModeSelectorGrid
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val MIN_REQUIRED_CATEGORIES = 3
private const val MIN_REQUIRED_VIBES = 3

private data class InterestChoice(
    val label: String,
    val icon: ImageVector
)

private data class ContentVibeChoice(
    val label: String,
    val subtitle: String,
    val icon: ImageVector
)

private data class CreatorOriginChoice(
    val id: String,
    val title: String,
    val perk: String,
    val defaultBio: String,
    val icon: ImageVector
)

private val ALL_ONBOARDING_INTERESTS = listOf(
    InterestChoice("Music", Icons.Default.MusicNote),
    InterestChoice("Gaming", Icons.Default.SportsEsports),
    InterestChoice("Photography", Icons.Default.CameraAlt),
    InterestChoice("Fashion", Icons.Default.Checkroom),
    InterestChoice("Fitness", Icons.Default.FitnessCenter),
    InterestChoice("Travel", Icons.Default.Flight),
    InterestChoice("Movies", Icons.Default.Movie),
    InterestChoice("Entertainment", Icons.Default.TheaterComedy),
    InterestChoice("Technology", Icons.Default.Devices),
    InterestChoice("Sports", Icons.Default.SportsBasketball),
    InterestChoice("Lifestyle", Icons.Default.AutoAwesome),
    InterestChoice("Education", Icons.Default.School),
    InterestChoice("Business", Icons.Default.Work),
    InterestChoice("Art", Icons.Default.Brush),
    InterestChoice("Food", Icons.Default.Restaurant)
)

private val CONTENT_VIBE_CHOICES = listOf(
    ContentVibeChoice("Creators", "Viral vlogs & rising stars", Icons.Default.AutoAwesome),
    ContentVibeChoice("Celebrities", "A-list drops & red carpets", Icons.Default.Star),
    ContentVibeChoice("Gaming", "Streams, clutches & esports", Icons.Default.SportsEsports),
    ContentVibeChoice("Music", "Studio sessions & live gigs", Icons.Default.MusicNote),
    ContentVibeChoice("Lifestyle", "Daily aesthetics & luxury", Icons.Default.Checkroom),
    ContentVibeChoice("Comedy", "Skits, memes & quick laughs", Icons.Default.TheaterComedy),
    ContentVibeChoice("Sports", "Training & highlights", Icons.Default.SportsBasketball),
    ContentVibeChoice("Photography", "Cinema frames & street art", Icons.Default.CameraAlt),
    ContentVibeChoice("Travel", "Dream vistas & hidden spots", Icons.Default.Flight),
    ContentVibeChoice("Tech", "Setups, gadgets & AI", Icons.Default.Devices)
)

private val CREATOR_ORIGINS = listOf(
    CreatorOriginChoice(
        id = "CREATOR_ACADEMY",
        title = "Creator Studio",
        perk = "Storytelling & viral reel momentum",
        defaultBio = "Visual storyteller chasing viral moments on FameGram.",
        icon = Icons.Default.Movie
    ),
    CreatorOriginChoice(
        id = "INDIE_TRENDSETTER",
        title = "Indie Trendsetter",
        perk = "High-aesthetic drops & brand appeal",
        defaultBio = "Curating bold aesthetics, lifestyle drops & studio edits.",
        icon = Icons.Default.AutoAwesome
    ),
    CreatorOriginChoice(
        id = "ONLINE_STREAMER",
        title = "Rising Streamer",
        perk = "Live stage hype & fast squad growth",
        defaultBio = "Going live, building squads & climbing the global creator charts.",
        icon = Icons.Default.LiveTv
    )
)

private val QUICK_FEATURED_AVATARS = listOf(
    "avatar_char_01",
    "avatar_char_09",
    "avatar_char_10",
    "avatar_scene_01",
    "avatar_char_15"
)

object OnboardingValidator {
    fun validateDobIso(dobIso: String): Pair<Boolean, String?> {
        val trimmed = dobIso.trim()
        if (trimmed.isBlank()) return true to null
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) {
            return false to "Use YYYY-MM-DD format (e.g., 2003-08-15)."
        }
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsedDate = sdf.parse(trimmed)
                ?: return false to "Use YYYY-MM-DD format (e.g., 2003-08-15)."
            val dobCal = Calendar.getInstance().apply { time = parsedDate }
            val today = Calendar.getInstance()
            if (dobCal.after(today)) {
                return false to "Date of birth cannot be in the future."
            }
            var years = today.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR)
            val todayMonth = today.get(Calendar.MONTH)
            val dobMonth = dobCal.get(Calendar.MONTH)
            if (todayMonth < dobMonth ||
                (todayMonth == dobMonth && today.get(Calendar.DAY_OF_MONTH) < dobCal.get(Calendar.DAY_OF_MONTH))
            ) {
                years -= 1
            }
            when {
                years < 13 -> false to "You must be at least 13 years old to use FameGram."
                years > 120 -> false to "Please enter a valid date of birth (YYYY-MM-DD)."
                else -> true to null
            }
        } catch (_: Exception) {
            false to "Use YYYY-MM-DD format (e.g., 2003-08-15)."
        }
    }
}

/**
 * Modern Studio-Grade 6-Step Creator Onboarding Flow:
 * 0: Choose Studio Theme
 * 1: Creator Profile & Origin (game-feel live banner card)
 * 2: Tell Us What You're Into (minimum 3 categories, up to all)
 * 3: Choose Your Content Vibe (minimum 3 vibes, up to all)
 * 4: Interactive Avatar Studio Box (32 high-res characters & scenes + gallery upload + privacy)
 * 5: Launch Creator Career Summary
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    profile: PlayerProfile,
    selectedThemeMode: ThemeMode = ThemeMode.OBSIDIAN_BLACK,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSaveStep: (
        step: Int,
        displayName: String,
        username: String,
        dateOfBirthIso: String,
        gender: String,
        countryRegion: String,
        bio: String,
        interests: List<String>,
        contentPreferences: List<String>,
        avatarKey: String,
        privateAccount: Boolean,
        completed: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableIntStateOf(profile.onboardingStep.toInt().coerceIn(0, 5)) }
    var displayName by rememberSaveable { mutableStateOf(profile.displayName) }
    var username by rememberSaveable { mutableStateOf(profile.username) }
    var dateOfBirthIso by rememberSaveable { mutableStateOf(profile.dateOfBirth) }
    var gender by rememberSaveable { mutableStateOf(profile.genderOptional) }
    var countryRegion by rememberSaveable { mutableStateOf(profile.countryRegion.ifBlank { "Global" }) }
    var bio by rememberSaveable { mutableStateOf(profile.bio) }
    var selectedOriginId by rememberSaveable { mutableStateOf(CREATOR_ORIGINS.first().id) }
    var selectedInterests by rememberSaveable {
        mutableStateOf(
            if (profile.interests.size >= MIN_REQUIRED_CATEGORIES) profile.interests
            else profile.interests
        )
    }
    var selectedContentPrefs by rememberSaveable {
        mutableStateOf(
            if (profile.contentPreferences.size >= MIN_REQUIRED_VIBES) profile.contentPreferences
            else profile.contentPreferences
        )
    }
    var avatarKey by rememberSaveable {
        mutableStateOf(
            if (AvatarCatalog.findByKey(profile.avatarPreset) != null ||
                profile.avatarPreset.startsWith("file://") ||
                profile.avatarPreset.startsWith("content://")
            ) {
                profile.avatarPreset
            } else {
                AvatarCatalog.DEFAULT_AVATAR_KEY
            }
        )
    }
    var privateAccount by rememberSaveable { mutableStateOf(profile.privateAccount) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isFinishing by remember { mutableStateOf(false) }

    val customAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = copyPickedMediaToAppStorage(context, uri, extension = "jpg")
                avatarKey = copied ?: uri.toString()
            }
        }
    }

    fun persistCurrent(nextStep: Int, completed: Boolean) {
        val origin = CREATOR_ORIGINS.firstOrNull { it.id == selectedOriginId }
        val resolvedBio = bio.trim().ifBlank { origin?.defaultBio ?: "Creator on FameGram" }
        onSaveStep(
            nextStep,
            displayName.trim().ifBlank { profile.displayName.ifBlank { "New Creator" } },
            username.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                .ifBlank { profile.username.ifBlank { "creator" } },
            dateOfBirthIso.trim(),
            gender,
            countryRegion.trim(),
            resolvedBio,
            selectedInterests,
            selectedContentPrefs,
            avatarKey.ifBlank { AvatarCatalog.DEFAULT_AVATAR_KEY },
            privateAccount,
            completed
        )
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val stepTitles = listOf("THEME", "PROFILE", "INTERESTS", "VIBE", "AVATAR", "LAUNCH")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("onboarding_screen")
    ) {
        // Sleek Studio Header Bar matching Director Profile aesthetic
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0 && step < 5) {
                Surface(
                    onClick = {
                        validationError = null
                        step -= 1
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("onboarding_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(44.dp))
            }

            Text(
                text = "NEW CREATOR  /  STEP 0${step + 1} • ${stepTitles.getOrElse(step) { "SETUP" }}",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { (step + 1) / 6f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(Modifier.height(18.dp))

        // Main Step Content
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (currentStep) {
                        // STEP 0: Modern Studio Theme Selector
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Choose your theme",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Pick the visual atmosphere for your FameGram studio. You can switch anytime.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            ThemeModeSelectorGrid(
                                selectedMode = selectedThemeMode,
                                onSelectMode = onSelectThemeMode
                            )

                            // Live miniature atmosphere card previewing current theme
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Active Theme: ${selectedThemeMode.displayName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Instant live preview across feeds, reels, profiles & studio tools.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // STEP 1: Game-Feel Creator Profile (inspired by Director Profile reference!)
                        1 -> {
                            Text(
                                text = "Creator profile",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black
                            )

                            // Live Cinematic Creator Banner Card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                            ) {
                                MediaArtwork(
                                    mediaKey = avatarKey,
                                    contentDescription = "Selected creator avatar banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                0.0f to Color(0xE80A0912),
                                                0.55f to Color(0x880A0912),
                                                1.0f to Color(0x220A0912)
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = CREATOR_ORIGINS.firstOrNull { it.id == selectedOriginId }?.title?.uppercase()
                                            ?: "CREATOR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = displayName.ifBlank { "Your name" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${username.ifBlank { "yourhandle" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFD0CEE0)
                                    )
                                }
                            }

                            // Quick circular avatar preview strip right below the hero banner
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(QUICK_FEATURED_AVATARS, key = { it }) { quickKey ->
                                    val isSelected = avatarKey == quickKey
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            )
                                            .clickable { avatarKey = quickKey }
                                            .padding(2.dp)
                                    ) {
                                        MediaArtwork(
                                            mediaKey = quickKey,
                                            contentDescription = "Quick avatar",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }

                            // Screen Name & Handle inputs with sleek tracked uppercase labels
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "CREATOR NAME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.3.sp
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = {
                                        displayName = it.take(40)
                                        validationError = null
                                    },
                                    placeholder = { Text("Enter your creator name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedBorderColor = accentColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_name_input")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "USERNAME HANDLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.3.sp
                                )
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = {
                                        username = it.take(28)
                                        validationError = null
                                    },
                                    prefix = { Text("@", fontWeight = FontWeight.Bold) },
                                    placeholder = { Text("yourhandle") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedBorderColor = accentColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_username_input")
                                )
                            }

                            // Game-Feel Creator Background Cards (matching Director profile mockup)
                            Text(
                                text = "Choose your background",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CREATOR_ORIGINS.forEach { origin ->
                                    val selected = selectedOriginId == origin.id
                                    Surface(
                                        onClick = {
                                            selectedOriginId = origin.id
                                            if (bio.isBlank() || CREATOR_ORIGINS.any { it.defaultBio == bio }) {
                                                bio = origin.defaultBio
                                            }
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            width = if (selected) 1.8.dp else 1.dp,
                                            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_origin_${origin.id.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Icon(
                                                imageVector = origin.icon,
                                                contentDescription = null,
                                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = origin.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = origin.perk,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (selected) Icons.Default.Check else Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Optional compact Bio input
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it.take(140) },
                                label = { Text("Creator Bio (optional)") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // STEP 2: Tell us what you're into (MINIMUM 3 CATEGORIES -> UP TO ALL)
                        2 -> {
                            val meetsMin = selectedInterests.size >= MIN_REQUIRED_CATEGORIES
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tell us what you're into",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Pick at least $MIN_REQUIRED_CATEGORIES categories (or select all) to shape your world, trending feed, and rival creators.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Live Requirement Progress Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (meetsMin) BrandEmerald.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (meetsMin) BrandEmerald.copy(alpha = 0.5f) else accentColor.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = if (meetsMin) {
                                            "${selectedInterests.size} selected • Ready!"
                                        } else {
                                            "${selectedInterests.size} / $MIN_REQUIRED_CATEGORIES minimum selected"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (meetsMin) BrandEmerald else accentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        selectedInterests = if (selectedInterests.size == ALL_ONBOARDING_INTERESTS.size) {
                                            emptyList()
                                        } else {
                                            ALL_ONBOARDING_INTERESTS.map { it.label }
                                        }
                                        validationError = null
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (selectedInterests.size == ALL_ONBOARDING_INTERESTS.size) "Clear all" else "Select all",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ALL_ONBOARDING_INTERESTS.forEach { item ->
                                    val selected = item.label in selectedInterests
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) accentColor.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            width = if (selected) 1.8.dp else 1.dp,
                                            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                validationError = null
                                                selectedInterests = if (selected) {
                                                    selectedInterests - item.label
                                                } else {
                                                    selectedInterests + item.label
                                                }
                                            }
                                            .testTag("interest_chip_${item.label.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = item.label,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: Choose your content vibe (MINIMUM 3 VIBES -> UP TO ALL)
                        3 -> {
                            val meetsMinVibes = selectedContentPrefs.size >= MIN_REQUIRED_VIBES
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Choose your content vibe",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Select at least $MIN_REQUIRED_VIBES vibes (up to all) to tune your For You feed, AI creators & Explore grid.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (meetsMinVibes) BrandEmerald.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (meetsMinVibes) BrandEmerald.copy(alpha = 0.5f) else accentColor.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = if (meetsMinVibes) {
                                            "${selectedContentPrefs.size} selected • Ready!"
                                        } else {
                                            "${selectedContentPrefs.size} / $MIN_REQUIRED_VIBES minimum selected"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (meetsMinVibes) BrandEmerald else accentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        selectedContentPrefs = if (selectedContentPrefs.size == CONTENT_VIBE_CHOICES.size) {
                                            emptyList()
                                        } else {
                                            CONTENT_VIBE_CHOICES.map { it.label }
                                        }
                                        validationError = null
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (selectedContentPrefs.size == CONTENT_VIBE_CHOICES.size) "Clear all" else "Select all",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // 3D-Perspective Swipeable "Pick Your Vibe" Card Deck
                            val vibePagerState = rememberPagerState(pageCount = { CONTENT_VIBE_CHOICES.size })
                            val vibeArtworkKeys = remember {
                                listOf(
                                    "avatar_scene_01", "avatar_char_09", "avatar_scene_02", "avatar_scene_03",
                                    "avatar_char_10", "avatar_scene_04", "avatar_scene_05", "avatar_scene_06",
                                    "avatar_scene_07", "avatar_scene_08"
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Pick Your Vibe",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center
                                )
                                HorizontalPager(
                                    state = vibePagerState,
                                    contentPadding = PaddingValues(horizontal = 66.dp),
                                    pageSpacing = 12.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .testTag("onboarding_vibe_3d_deck")
                                ) { page ->
                                    val vibe = CONTENT_VIBE_CHOICES[page]
                                    val isSelected = vibe.label in selectedContentPrefs
                                    val pageOffset = ((vibePagerState.currentPage - page) + vibePagerState.currentPageOffsetFraction)
                                        .coerceIn(-1.5f, 1.5f)
                                    val absOffset = pageOffset.absoluteValue
                                    val cardScale = (1f - absOffset * 0.16f).coerceIn(0.82f, 1f)
                                    val cardAlpha = (1f - absOffset * 0.35f).coerceIn(0.55f, 1f)

                                    Surface(
                                        onClick = {
                                            validationError = null
                                            selectedContentPrefs = if (isSelected) {
                                                selectedContentPrefs - vibe.label
                                            } else {
                                                selectedContentPrefs + vibe.label
                                            }
                                        },
                                        shape = RoundedCornerShape(24.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.2.dp else 1.dp,
                                            color = if (isSelected) accentColor else Color.White.copy(alpha = 0.20f)
                                        ),
                                        shadowElevation = if (absOffset < 0.3f) 12.dp else 4.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = cardScale
                                                scaleY = cardScale
                                                alpha = cardAlpha
                                                rotationY = pageOffset * 11f
                                                cameraDistance = 12f * density
                                            }
                                            .testTag("vibe_deck_card_${vibe.label.lowercase()}")
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            MediaArtwork(
                                                mediaKey = vibeArtworkKeys[page % vibeArtworkKeys.size],
                                                contentDescription = vibe.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0f to Color(0x3308090F),
                                                            0.52f to Color(0x6608090F),
                                                            1f to Color(0xEE08090F)
                                                        )
                                                    )
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = accentColor,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected vibe",
                                                        tint = Color(0xFF0A0912),
                                                        modifier = Modifier
                                                            .padding(4.dp)
                                                            .size(16.dp)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(14.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = vibe.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = vibe.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFD6D8E4),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            val prev = (vibePagerState.currentPage - 1).coerceAtLeast(0)
                                            scope.launch { vibePagerState.animateScrollToPage(prev) }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous vibe", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        text = "< swipe >",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.sp
                                    )
                                    Surface(
                                        onClick = {
                                            val next = (vibePagerState.currentPage + 1).coerceAtMost(CONTENT_VIBE_CHOICES.lastIndex)
                                            scope.launch { vibePagerState.animateScrollToPage(next) }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = "Next vibe", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // 2-Column sleek content vibe cards
                            val rows = CONTENT_VIBE_CHOICES.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { vibe ->
                                            val selected = vibe.label in selectedContentPrefs
                                            Surface(
                                                onClick = {
                                                    validationError = null
                                                    selectedContentPrefs = if (selected) {
                                                        selectedContentPrefs - vibe.label
                                                    } else {
                                                        selectedContentPrefs + vibe.label
                                                    }
                                                },
                                                shape = RoundedCornerShape(18.dp),
                                                color = if (selected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                border = BorderStroke(
                                                    width = if (selected) 1.8.dp else 1.dp,
                                                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("content_pref_${vibe.label.lowercase()}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = vibe.icon,
                                                            contentDescription = null,
                                                            tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Default.CheckCircle,
                                                                contentDescription = "Selected",
                                                                tint = accentColor,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = vibe.label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = vibe.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 4: Interactive Avatar Studio Box (32 High-Res Characters & Scenes!)
                        4 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Choose your avatar",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Preview your creator identity and pick from 32 high-resolution characters, scenes, or your own photo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Live Creator Identity Preview Header
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CreatorAvatar(
                                        initials = displayName.take(2).ifBlank { "FG" },
                                        mediaKey = avatarKey,
                                        size = 68.dp,
                                        showStoryRing = true
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = displayName.ifBlank { profile.displayName.ifBlank { "New Creator" } },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${username.ifBlank { profile.username.ifBlank { "creator" } }}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = selectedInterests.take(3).joinToString(" • ").ifBlank { "Rising Creator" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Interactive 32-Image Avatar Studio Box (Characters + Scenes + Device Photo)
                            InteractiveAvatarPickerBox(
                                selectedAvatarKey = avatarKey,
                                onSelectAvatar = { avatarKey = it },
                                onPickCustomPhoto = {
                                    customAvatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                gridHeight = 300.dp
                            )

                            // Clean Privacy Toggle Card
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (privateAccount) Icons.Default.Lock else Icons.Default.Public,
                                            contentDescription = null,
                                            tint = accentColor
                                        )
                                        Column {
                                            Text(
                                                text = if (privateAccount) "Private Account" else "Public Creator Account",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (privateAccount) "Approve followers manually." else "Discoverable across Explore, For You & Leagues.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = privateAccount,
                                        onCheckedChange = { privateAccount = it },
                                        modifier = Modifier.testTag("onboarding_privacy_switch")
                                    )
                                }
                            }
                        }

                        // STEP 5: Ready to Launch Career Pass
                        5 -> {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .border(1.5.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                            ) {
                                MediaArtwork(
                                    mediaKey = avatarKey,
                                    contentDescription = "Creator launch pass",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color(0x3307070D),
                                                0.5f to Color(0x9907070D),
                                                1f to Color(0xEE07070D)
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BrandEmerald.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "CREATOR PASS READY",
                                            color = BrandEmerald,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = displayName.ifBlank { profile.displayName.ifBlank { "Creator" } },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "@${username.ifBlank { profile.username }} • ${selectedInterests.size} interests • ${selectedContentPrefs.size} vibes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD0CEE0)
                                    )
                                }
                            }

                            Text(
                                text = "Your FameGram world is ready!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "AI creators, trending communities, viral reels, and your creator studio are tuned to your vibe.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CAREER SUMMARY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp
                                    )
                                    Text("Interests: ${selectedInterests.take(6).joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                    Text("Content Vibe: ${selectedContentPrefs.take(6).joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                    Text("Privacy: ${if (privateAccount) "Private Account" else "Public Creator"}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Groups,
                                            contentDescription = null,
                                            tint = BrandEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Synced securely to your cloud profile",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrandEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Full-Width High-Contrast Studio Pill CTA
        Button(
            onClick = {
                validationError = null
                when (step) {
                    1 -> {
                        if (displayName.trim().length < 2) {
                            validationError = "Please enter a creator name (at least 2 characters)."
                            return@Button
                        }
                        val (validDob, dobErr) = OnboardingValidator.validateDobIso(dateOfBirthIso)
                        if (!validDob) {
                            validationError = dobErr
                            return@Button
                        }
                        step = 2
                        persistCurrent(2, completed = false)
                    }
                    2 -> {
                        if (selectedInterests.size < MIN_REQUIRED_CATEGORIES) {
                            validationError = "Choose at least $MIN_REQUIRED_CATEGORIES categories to continue (${selectedInterests.size}/$MIN_REQUIRED_CATEGORIES selected)."
                            return@Button
                        }
                        step = 3
                        persistCurrent(3, completed = false)
                    }
                    3 -> {
                        if (selectedContentPrefs.size < MIN_REQUIRED_VIBES) {
                            validationError = "Choose at least $MIN_REQUIRED_VIBES content vibes to continue (${selectedContentPrefs.size}/$MIN_REQUIRED_VIBES selected)."
                            return@Button
                        }
                        step = 4
                        persistCurrent(4, completed = false)
                    }
                    5 -> {
                        if (!isFinishing) {
                            isFinishing = true
                            persistCurrent(5, completed = true)
                        }
                    }
                    else -> {
                        val next = (step + 1).coerceAtMost(5)
                        step = next
                        persistCurrent(next, completed = false)
                    }
                }
            },
            enabled = !isFinishing,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("onboarding_continue_button"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (isFinishing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Launching FameGram...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Continue with ${selectedThemeMode.displayName}"
                            1 -> "Next: Interests"
                            2 -> if (selectedInterests.size >= MIN_REQUIRED_CATEGORIES) {
                                "Continue (${selectedInterests.size} picked)"
                            } else {
                                "Pick ${MIN_REQUIRED_CATEGORIES - selectedInterests.size} more"
                            }
                            3 -> if (selectedContentPrefs.size >= MIN_REQUIRED_VIBES) {
                                "Continue (${selectedContentPrefs.size} picked)"
                            } else {
                                "Pick ${MIN_REQUIRED_VIBES - selectedContentPrefs.size} more"
                            }
                            4 -> "Lock In Avatar"
                            else -> "Begin Creator Career"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
