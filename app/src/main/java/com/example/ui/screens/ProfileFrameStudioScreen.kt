package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.SubscriptionTier
import com.example.model.PlayerProfile
import com.example.ui.frames.AnimatedProfileAvatar
import com.example.ui.frames.FrameRenderMode
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.frames.ProfileFrameRegistry
import com.example.ui.frames.ProfileFrameSpec
import com.example.ui.frames.ProfileFrameTier
import com.example.ui.motion.premiumCardShimmer
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandStarGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

/**
 * Dedicated Profile Frame Studio (FameGram 5.5 — Liquid Glass Redesign):
 * - Live circular avatar stage: ONLY the selected frame runs FULL animation; grid cards use STATIC.
 * - Authoritative save feedback: displays saving spinner & friendly Retry card if an error occurs;
 *   never shows "Equipped" before the backend update actually succeeds.
 * - Strict entitlement rules: Free/Basic preview-only, Pro = 3 frames, Max = all 12 + customization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileFrameStudioScreen(
    profile: PlayerProfile,
    isEquipping: Boolean = false,
    equipError: String? = null,
    onDismissError: () -> Unit = {},
    onBack: () -> Unit,
    onEquipFrame: (frameId: String, customTintHex: String, speed: Float, intensity: Float) -> Unit,
    onRemoveFrame: () -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val activeTier = remember(
        profile.isPremium,
        profile.subscriptionTier,
        profile.premiumSubscriptionStatus,
        profile.premiumExpiresAtEpochMs
    ) {
        QuotaAndLoyaltyEngine.resolveActiveTier(profile)
    }

    val effectiveEquippedId = remember(profile, activeTier) {
        ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile).orEmpty()
    }
    val canUseMaxCustom = remember(activeTier) {
        ProfileFrameEntitlementManager.canUseMaxCustomizations(activeTier)
    }

    var previewFrameId by remember(effectiveEquippedId) { mutableStateOf(effectiveEquippedId) }
    var draftTintHex by remember(profile.profileFrameColor) { mutableStateOf(profile.profileFrameColor) }
    var draftSpeed by remember(profile.profileFrameAnimationSpeed) {
        mutableFloatStateOf(profile.profileFrameAnimationSpeed.coerceIn(0.6f, 1.6f))
    }
    var draftIntensity by remember(profile.profileFrameAnimationIntensity) {
        mutableFloatStateOf(profile.profileFrameAnimationIntensity.coerceIn(0.5f, 1.4f))
    }

    val previewSpec = remember(previewFrameId) { ProfileFrameRegistry.findById(previewFrameId) }
    val isPreviewUnlocked = remember(activeTier, previewFrameId) {
        ProfileFrameEntitlementManager.canEquipFrame(activeTier, previewFrameId)
    }
    val isCurrentlyEquipped = !isEquipping &&
        previewFrameId.isNotBlank() &&
        previewFrameId == effectiveEquippedId &&
        draftTintHex == profile.profileFrameColor &&
        kotlin.math.abs(draftSpeed - profile.profileFrameAnimationSpeed) < 0.05f &&
        kotlin.math.abs(draftIntensity - profile.profileFrameAnimationIntensity) < 0.05f

    val initials = remember(profile.displayName, profile.username) {
        profile.displayName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { profile.username.take(2).uppercase() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Profile Frame Studio", fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = when (activeTier) {
                            SubscriptionTier.MAX -> "MAX • All 12 animated frames unlocked"
                            SubscriptionTier.PRO -> "PRO • 3 animated frames unlocked"
                            else -> "${activeTier.displayName.uppercase()} • Preview all 12 frames"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("frame_studio_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Friendly Error & Retry Banner if save failed
            if (!equipError.isNullOrBlank()) {
                item(key = "frame_equip_error_banner") {
                    LiquidGlassCard(
                        variant = GlassVariant.CARD,
                        accentColor = BrandCoral,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("frame_studio_error_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = BrandCoral)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Frame save failed",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandCoral
                                )
                                Text(
                                    text = equipError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    onDismissError()
                                    if (previewSpec != null && isPreviewUnlocked) {
                                        onEquipFrame(
                                            previewSpec.id,
                                            if (canUseMaxCustom) draftTintHex else "",
                                            if (canUseMaxCustom) draftSpeed else 1.0f,
                                            if (canUseMaxCustom) draftIntensity else 1.0f
                                        )
                                    } else {
                                        onRemoveFrame()
                                    }
                                },
                                modifier = Modifier.testTag("frame_studio_retry_btn")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 1. Live Liquid Glass Circular Avatar Stage (ONLY active FULL-animation frame on screen)
            item(key = "live_preview_stage") {
                LiquidGlassCard(
                    variant = GlassVariant.PREMIUM,
                    accentColor = if (previewSpec?.requiredTier == ProfileFrameTier.MAX) BrandStarGold else ElectricViolet,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .premiumCardShimmer(
                            shimmerColor = if (previewSpec?.requiredTier == ProfileFrameTier.MAX) BrandStarGold else Color.White
                        )
                        .testTag("frame_studio_live_preview")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedProfileAvatar(
                            initials = initials,
                            mediaKey = profile.avatarPreset.ifBlank { null },
                            size = 104.dp,
                            frameId = previewFrameId.ifBlank { null },
                            customTintHex = if (canUseMaxCustom) draftTintHex else "",
                            animationSpeed = if (canUseMaxCustom) draftSpeed else 1.0f,
                            animationIntensity = if (canUseMaxCustom) draftIntensity else 1.0f,
                            renderMode = FrameRenderMode.FULL
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = previewSpec?.name ?: "Standard Circular Frame",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (previewSpec != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (previewSpec.requiredTier == ProfileFrameTier.MAX) {
                                            BrandStarGold.copy(alpha = 0.2f)
                                        } else {
                                            ElectricViolet.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = previewSpec.requiredTier.badgeLabel,
                                            color = if (previewSpec.requiredTier == ProfileFrameTier.MAX) {
                                                Color(0xFFB45309)
                                            } else {
                                                ElectricViolet
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = previewSpec?.subtitle ?: "Clean default static frame included with every FameGram account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Primary Action Row: Equip / Upgrade / Restore Default
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (previewSpec == null) {
                                OutlinedButton(
                                    onClick = {
                                        previewFrameId = ""
                                        draftTintHex = ""
                                        draftSpeed = 1.0f
                                        draftIntensity = 1.0f
                                        onRemoveFrame()
                                    },
                                    enabled = !isEquipping && effectiveEquippedId.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("frame_studio_restore_default_btn")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (isEquipping) "Saving..." else if (effectiveEquippedId.isBlank()) "Default Active" else "Restore Default",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (isPreviewUnlocked) {
                                Button(
                                    onClick = {
                                        onDismissError()
                                        onEquipFrame(
                                            previewSpec.id,
                                            if (canUseMaxCustom) draftTintHex else "",
                                            if (canUseMaxCustom) draftSpeed else 1.0f,
                                            if (canUseMaxCustom) draftIntensity else 1.0f
                                        )
                                    },
                                    enabled = !isEquipping && !isCurrentlyEquipped,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("frame_studio_equip_btn")
                                ) {
                                    if (isEquipping) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Saving Frame...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (isCurrentlyEquipped) "Equipped" else "Equip Frame",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (effectiveEquippedId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismissError()
                                            previewFrameId = ""
                                            onRemoveFrame()
                                        },
                                        enabled = !isEquipping,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("frame_studio_remove_btn")
                                    ) {
                                        Text("Remove", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onOpenUpgrade,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (previewSpec.requiredTier == ProfileFrameTier.MAX) {
                                            Color(0xFFD97706)
                                        } else {
                                            ElectricViolet
                                        },
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("frame_studio_upgrade_btn")
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Unlock with ${previewSpec.requiredTier.badgeLabel} Plan",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (!isPreviewUnlocked && previewSpec != null) {
                            Text(
                                text = "Preview mode active — upgrade to ${previewSpec.requiredTier.badgeLabel} to equip ${previewSpec.name}. Everyone on FameGram can view your equipped frame.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. Pro Collection (3 Frames: Aurora Flow, Curious Cat, Playful Puppy)
            item(key = "pro_collection_header") {
                FrameCollectionHeader(
                    title = "Pro Collection (3 Frames)",
                    badge = if (activeTier == SubscriptionTier.PRO || activeTier == SubscriptionTier.MAX) "UNLOCKED" else "PRO PLAN",
                    unlocked = activeTier == SubscriptionTier.PRO || activeTier == SubscriptionTier.MAX,
                    accent = ElectricViolet
                )
            }
            item(key = "pro_collection_grid") {
                FrameSpecGrid(
                    specs = ProfileFrameRegistry.proFrames,
                    activeTier = activeTier,
                    selectedPreviewId = previewFrameId,
                    equippedId = effectiveEquippedId,
                    initials = initials,
                    mediaKey = profile.avatarPreset.ifBlank { null },
                    onSelectPreview = {
                        onDismissError()
                        previewFrameId = it
                    }
                )
            }

            // 3. Max Exclusive Collection (9 Signature Frames — All 12 Unlocked on Max)
            item(key = "max_collection_header") {
                FrameCollectionHeader(
                    title = "Max Signature Collection (9 Exclusive Frames)",
                    badge = if (activeTier == SubscriptionTier.MAX) "ALL 12 UNLOCKED" else "MAX PLAN",
                    unlocked = activeTier == SubscriptionTier.MAX,
                    accent = BrandStarGold
                )
            }
            item(key = "max_collection_grid") {
                FrameSpecGrid(
                    specs = ProfileFrameRegistry.maxExclusiveFrames,
                    activeTier = activeTier,
                    selectedPreviewId = previewFrameId,
                    equippedId = effectiveEquippedId,
                    initials = initials,
                    mediaKey = profile.avatarPreset.ifBlank { null },
                    onSelectPreview = {
                        onDismissError()
                        previewFrameId = it
                    }
                )
            }

            // 4. Optional Max Customization Controls (Color Tint, Speed, Intensity)
            item(key = "max_customization_controls") {
                LiquidGlassCard(
                    variant = GlassVariant.CARD,
                    accentColor = BrandStarGold,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = null, tint = BrandStarGold)
                                Text(
                                    text = "Max Frame Customization",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (canUseMaxCustom) BrandEmerald.copy(alpha = 0.14f) else BrandStarGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (canUseMaxCustom) "ACTIVE" else "MAX ONLY",
                                    color = if (canUseMaxCustom) BrandEmerald else Color(0xFFB45309),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Custom Frame Accent Tint",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ProfileFrameRegistry.maxCustomTintPresets, key = { it.first.ifBlank { "orig" } }) { (hex, label) ->
                                val selected = draftTintHex == hex
                                val swatchColor = if (hex.isBlank()) MaterialTheme.colorScheme.primary else parseHexColor(hex)
                                Surface(
                                    onClick = { if (canUseMaxCustom) draftTintHex = hex },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) swatchColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) swatchColor else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Animation Speed", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${(draftSpeed * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = draftSpeed,
                                onValueChange = { if (canUseMaxCustom) draftSpeed = it },
                                valueRange = 0.6f..1.6f,
                                enabled = canUseMaxCustom
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Glow & Shimmer Intensity", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${(draftIntensity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = draftIntensity,
                                onValueChange = { if (canUseMaxCustom) draftIntensity = it },
                                valueRange = 0.5f..1.4f,
                                enabled = canUseMaxCustom
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameCollectionHeader(
    title: String,
    badge: String,
    unlocked: Boolean,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = if (unlocked) BrandEmerald.copy(alpha = 0.14f) else accent.copy(alpha = 0.16f)
        ) {
            Text(
                text = badge,
                color = if (unlocked) BrandEmerald else accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun FrameSpecGrid(
    specs: List<ProfileFrameSpec>,
    activeTier: SubscriptionTier,
    selectedPreviewId: String,
    equippedId: String,
    initials: String,
    mediaKey: String?,
    onSelectPreview: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        specs.chunked(3).forEach { rowSpecs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowSpecs.forEach { spec ->
                    val unlocked = ProfileFrameEntitlementManager.canEquipFrame(activeTier, spec.id)
                    val isSelected = selectedPreviewId == spec.id
                    val isEquipped = equippedId == spec.id
                    LiquidGlassCard(
                        variant = if (isSelected) GlassVariant.PREMIUM else GlassVariant.CARD,
                        accentColor = if (isSelected) MaterialTheme.colorScheme.primary else spec.accentGlow,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        onClick = { onSelectPreview(spec.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("frame_card_${spec.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                // Performance rule: grid thumbnails stay STATIC so only the main preview stage animates!
                                AnimatedProfileAvatar(
                                    initials = initials,
                                    mediaKey = mediaKey,
                                    size = 44.dp,
                                    frameId = spec.id,
                                    renderMode = FrameRenderMode.STATIC
                                )
                                if (!unlocked) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xCC15151B),
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Locked ${spec.requiredTier.badgeLabel} frame",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                } else if (isEquipped) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BrandEmerald,
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Equipped frame",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = spec.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when {
                                    isEquipped -> "Equipped"
                                    unlocked -> "Unlocked"
                                    else -> "Locked • ${spec.requiredTier.badgeLabel}"
                                },
                                fontSize = 10.sp,
                                color = when {
                                    isEquipped -> BrandEmerald
                                    unlocked -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                repeat(3 - rowSpecs.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
