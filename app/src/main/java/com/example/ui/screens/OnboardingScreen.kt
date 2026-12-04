package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PlayerProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.BrandCopperDark
import com.example.ui.theme.BrandCopperGlow
import com.example.ui.theme.BrandCopperSoft
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeModeSelectorGrid
import java.time.LocalDate
import java.time.Period

private data class InterestChoice(
    val label: String,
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

private val CONTENT_PREFERENCE_TOPICS = listOf(
    "Creators",
    "Celebrities",
    "Gaming",
    "Music",
    "Lifestyle",
    "Comedy",
    "Sports",
    "Photography"
)

private val AVATAR_PRESET_KEYS = listOf(
    "avatar_creator_hero",
    "avatar_maya",
    "avatar_aria",
    "avatar_liam",
    "avatar_kai",
    "avatar_zara",
    "avatar_elena",
    "avatar_marcus"
)

private val GENDER_OPTIONS = listOf(
    "" to "Prefer not to say",
    "WOMAN" to "Woman",
    "MAN" to "Man",
    "NON_BINARY" to "Non-binary",
    "OTHER" to "Other"
)

object OnboardingValidator {
    fun validateDobIso(dobIso: String): Pair<Boolean, String?> {
        val trimmed = dobIso.trim()
        if (trimmed.isBlank()) return true to null // optional if user skips, or validate when provided
        return try {
            val parsed = LocalDate.parse(trimmed)
            val years = Period.between(parsed, LocalDate.now()).years
            when {
                parsed.isAfter(LocalDate.now()) -> false to "Date of birth cannot be in the future."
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
 * Phase 2: 6-Step Guided Onboarding with automatic Firestore step persistence & resume.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    profile: PlayerProfile,
    selectedThemeMode: ThemeMode = ThemeMode.EDITORIAL_WHITE,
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
    var step by rememberSaveable { mutableIntStateOf(profile.onboardingStep.toInt().coerceIn(0, 5)) }
    var displayName by rememberSaveable { mutableStateOf(profile.displayName) }
    var username by rememberSaveable { mutableStateOf(profile.username) }
    var dateOfBirthIso by rememberSaveable { mutableStateOf(profile.dateOfBirth) }
    var gender by rememberSaveable { mutableStateOf(profile.genderOptional) }
    var countryRegion by rememberSaveable { mutableStateOf(profile.countryRegion.ifBlank { "India" }) }
    var bio by rememberSaveable { mutableStateOf(profile.bio) }
    var selectedInterests by rememberSaveable {
        mutableStateOf(
            profile.interests.ifEmpty { listOf("Music", "Travel", "Photography") }
        )
    }
    var selectedContentPrefs by rememberSaveable {
        mutableStateOf(
            profile.contentPreferences.ifEmpty { listOf("Creators", "Celebrities", "Music") }
        )
    }
    var avatarKey by rememberSaveable { mutableStateOf(profile.avatarPreset.ifBlank { "preset_studio" }) }
    var privateAccount by rememberSaveable { mutableStateOf(profile.privateAccount) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isFinishing by remember { mutableStateOf(false) }

    fun persistCurrent(nextStep: Int, completed: Boolean) {
        onSaveStep(
            nextStep,
            displayName.trim().ifBlank { profile.displayName },
            username.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                .ifBlank { profile.username },
            dateOfBirthIso.trim(),
            gender,
            countryRegion.trim(),
            bio.trim(),
            selectedInterests,
            selectedContentPrefs,
            avatarKey,
            privateAccount,
            completed
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("onboarding_screen")
    ) {
        // Top header bar + progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0 && step < 5) {
                IconButton(
                    onClick = {
                        validationError = null
                        step -= 1
                    },
                    modifier = Modifier.testTag("onboarding_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }

            Text(
                text = "Step ${step + 1} of 6",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (step in 1..4) {
                TextButton(
                    onClick = {
                        validationError = null
                        val next = (step + 1).coerceAtMost(5)
                        step = next
                        persistCurrent(next, completed = false)
                    },
                    modifier = Modifier.testTag("onboarding_skip_step_button")
                ) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        LinearProgressIndicator(
            progress = { (step + 1) / 6f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = BrandCopper,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(Modifier.height(18.dp))

        // Main step body
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        // STEP 1: Welcome
                        0 -> {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = com.example.ui.theme.BrandApertureMagenta.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, com.example.ui.theme.BrandStarGold.copy(alpha = 0.42f)),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = "EVOKIN STUDIOS  •  CREATOR ONBOARDING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // Layered circular visual collage anchored by the new FameGram aperture logo
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy((-18).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CreatorAvatar(
                                        initials = "AR",
                                        colorHex = "#DF2B8F",
                                        mediaKey = "preset_fashion",
                                        size = 82.dp,
                                        showStoryRing = true
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(CircleShape)
                                            .background(com.example.ui.theme.StoryRingGradient)
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(com.example.ui.theme.BrandObsidianInk),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.foundation.Image(
                                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.img_launcher_mark),
                                            contentDescription = "FameGram logo",
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    CreatorAvatar(
                                        initials = "MY",
                                        colorHex = "#9E7BFF",
                                        mediaKey = "preset_travel",
                                        size = 82.dp,
                                        showStoryRing = true
                                    )
                                }
                            }
                            Text(
                                text = "Welcome to FameGram",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Build your creator presence, share photos, reels and live moments, and discover vibrant communities tailored to your interests.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "What we will set up in 60 seconds",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandCopperSoft
                                    )
                                    Text("• Your creator profile, handle & privacy settings", style = MaterialTheme.typography.bodySmall)
                                    Text("• Interests & content topics for your For You feed", style = MaterialTheme.typography.bodySmall)
                                    Text("• Multi-profile creator studio crafted by EVOKIN STUDIOS", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                text = "Choose Your App Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            ThemeModeSelectorGrid(
                                selectedMode = selectedThemeMode,
                                onSelectMode = onSelectThemeMode
                            )
                        }

                        // STEP 2: Basic Information
                        1 -> {
                            Text(
                                text = "Tell us about you",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Personalize your FameGram identity. Gender is completely optional.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it.take(40) },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it.take(28) },
                                label = { Text("Username (@handle)") },
                                prefix = { Text("@") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_username_input")
                            )
                            OutlinedTextField(
                                value = dateOfBirthIso,
                                onValueChange = {
                                    dateOfBirthIso = it.take(10)
                                    validationError = null
                                },
                                label = { Text("Date of Birth (YYYY-MM-DD, 13+)") },
                                placeholder = { Text("2003-08-15") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_dob_input")
                            )
                            OutlinedTextField(
                                value = countryRegion,
                                onValueChange = { countryRegion = it.take(60) },
                                label = { Text("Country / Region") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Gender (optional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GENDER_OPTIONS.forEach { (code, label) ->
                                    val selected = gender == code
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) BrandCopper else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) BrandCopperSoft else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.clickable { gender = code }
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it.take(140) },
                                label = { Text("Short Bio") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // STEP 3: Interests Selection (Final UI Direction hero screen)
                        2 -> {
                            Text(
                                text = "Tell us what you're into",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Pick at least 3 interests so we can craft your For You feed, Explore grid, and creator recommendations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ALL_ONBOARDING_INTERESTS.forEach { item ->
                                    val selected = item.label in selectedInterests
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) BrandCopper else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) BrandCopperGlow else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .clickable {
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
                                                tint = if (selected) Color.White else BrandCopperSoft,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = item.label,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "${selectedInterests.size} selected",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandCopperSoft
                            )
                        }

                        // STEP 4: Content Preferences
                        3 -> {
                            Text(
                                text = "Choose your content vibe",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Select the creator categories you want to see first across Home, Reels, and Explore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CONTENT_PREFERENCE_TOPICS.forEach { topic ->
                                    val selected = topic in selectedContentPrefs
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) BrandCopper.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.5.dp,
                                            if (selected) BrandCopper else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .clickable {
                                                selectedContentPrefs = if (selected) {
                                                    selectedContentPrefs - topic
                                                } else {
                                                    selectedContentPrefs + topic
                                                }
                                            }
                                            .testTag("content_pref_${topic.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.Explore,
                                                contentDescription = null,
                                                tint = if (selected) BrandCopperSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = topic,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 5: Profile Setup & Privacy Preview
                        4 -> {
                            Text(
                                text = "Style your profile",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pick an avatar and choose whether your account starts public or private.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // Live Profile Preview Card
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BrandCopper.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CreatorAvatar(
                                        initials = displayName.take(2).ifBlank { "FG" },
                                        colorHex = "#D9733F",
                                        mediaKey = avatarKey,
                                        size = 68.dp,
                                        showStoryRing = true
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName.ifBlank { profile.displayName },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${username.ifBlank { profile.username }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandCopperSoft
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = bio.ifBlank { "Creator on FameGram" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Choose Avatar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf(
                                    "preset_studio",
                                    "preset_travel",
                                    "preset_fashion",
                                    "preset_lifestyle",
                                    "preset_neon",
                                    "preset_sunset",
                                    "preset_music",
                                    "preset_fitness"
                                ).forEach { preset ->
                                    val selected = avatarKey == preset
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) BrandCopper else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                            .clickable { avatarKey = preset }
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CreatorAvatar(
                                            initials = displayName.take(2).ifBlank { "FG" },
                                            colorHex = "#D9733F",
                                            mediaKey = preset,
                                            size = 54.dp
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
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
                                            tint = BrandCopperSoft
                                        )
                                        Column {
                                            Text(
                                                text = if (privateAccount) "Private Account" else "Public Creator Account",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (privateAccount) "Approve followers manually before they see your posts." else "Anyone on FameGram can discover and follow your content.",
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

                        // STEP 6: Finish
                        5 -> {
                            Spacer(Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(BrandCopperSoft, BrandCopper, BrandGold))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "All set",
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Text(
                                text = "You're all set, ${displayName.ifBlank { profile.displayName }}!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Your personalized FameGram feed, Explore grid, and creator profile are ready.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Profile Summary",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandCopperSoft
                                    )
                                    Text("Handle: @${username.ifBlank { profile.username }}", style = MaterialTheme.typography.bodySmall)
                                    Text("Interests: ${selectedInterests.take(5).joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                    Text("Privacy: ${if (privateAccount) "Private" else "Public"}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = BrandEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Saved securely to your cloud profile",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrandEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Bottom CTA
        Button(
            onClick = {
                validationError = null
                when (step) {
                    1 -> {
                        if (displayName.trim().length < 2) {
                            validationError = "Please enter a name (at least 2 characters)."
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
                        if (selectedInterests.isEmpty()) {
                            validationError = "Please pick at least one interest to personalize your feed."
                            return@Button
                        }
                        step = 3
                        persistCurrent(3, completed = false)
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
                .height(54.dp)
                .testTag("onboarding_continue_button"),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandCopper,
                contentColor = Color.White
            )
        ) {
            if (isFinishing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Entering FameGram...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = when (step) {
                        0 -> "Get Started"
                        5 -> "Continue to FameGram"
                        else -> "Continue"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}
