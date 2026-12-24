package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.FlashHighlightItem
import com.example.data.deriveUsernameShortForm
import com.example.model.CreatorStory
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismRose
import java.util.UUID

val HIGHLIGHT_SQUIRCLE_SHAPE = RoundedCornerShape(20.dp)
val HIGHLIGHT_INNER_SQUIRCLE_SHAPE = RoundedCornerShape(17.dp)

val HIGHLIGHT_GRADIENTS: List<List<Color>> = listOf(
    listOf(Color(0xFF1E3A8A), Color(0xFF06B6D4)), // Midnight Cyan
    listOf(Color(0xFF4C1D95), Color(0xFFEC4899)), // Prism Orchid
    listOf(Color(0xFF064E3B), Color(0xFF10B981)), // Liquid Emerald
    listOf(Color(0xFF78350F), Color(0xFFF59E0B)), // Champagne Amber
    listOf(Color(0xFF7F1D1D), Color(0xFFF43F5E)), // Velvet Rose
    listOf(Color(0xFF18181B), Color(0xFF64748B))  // Obsidian Silver
)

@Composable
fun SquircleHighlightTile(
    title: String,
    coverType: String,
    mediaKey: String,
    monogramText: String,
    gradientIndex: Int,
    size: Dp = 64.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val palette = HIGHLIGHT_GRADIENTS[gradientIndex.coerceIn(0, HIGHLIGHT_GRADIENTS.lastIndex)]
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(size + 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .let { if (testTag.isNotBlank()) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(HIGHLIGHT_SQUIRCLE_SHAPE)
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                            palette.last().copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.18f)
                        )
                    ),
                    shape = HIGHLIGHT_SQUIRCLE_SHAPE
                )
                .padding(3.dp)
                .clip(HIGHLIGHT_INNER_SQUIRCLE_SHAPE),
            contentAlignment = Alignment.Center
        ) {
            if (coverType == "IMAGE" && mediaKey.isNotBlank()) {
                MediaArtwork(
                    mediaKey = mediaKey,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.14f),
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.25f)
                            )
                        )
                )
            } else {
                // Soft blurred liquid-glass word / username short-form sphere
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(palette))
                )
                // Optional subtle blurred backdrop texture if a Flash image is linked
                if (mediaKey.isNotBlank()) {
                    MediaArtwork(
                        mediaKey = mediaKey,
                        contentDescription = title,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    palette.map { it.copy(alpha = 0.62f) }
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                val label = monogramText.trim().ifBlank { title.take(3) }.uppercase().take(6)
                val dynamicSize = when {
                    label.length <= 2 -> 19.sp
                    label.length <= 3 -> 16.sp
                    label.length <= 4 -> 13.sp
                    else -> 11.sp
                }
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = dynamicSize,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = title.ifBlank { "Flash" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NewHighlightSquircleTile(
    size: Dp = 64.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(size + 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("profile_add_highlight_button")
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(HIGHLIGHT_SQUIRCLE_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .border(
                    width = 1.4.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = HIGHLIGHT_SQUIRCLE_SHAPE
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "New Highlight",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = "New",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun FlashHighlightEditorDialog(
    username: String,
    displayName: String,
    availableStories: List<CreatorStory>,
    existingHighlight: FlashHighlightItem? = null,
    preselectedStory: CreatorStory? = null,
    onDismiss: () -> Unit,
    onSave: (FlashHighlightItem) -> Unit,
    onDelete: ((FlashHighlightItem) -> Unit)? = null
) {
    val defaultShortForm = remember(username, displayName) {
        deriveUsernameShortForm(username, displayName)
    }
    var title by remember {
        mutableStateOf(
            existingHighlight?.title
                ?: preselectedStory?.highlightTitle?.takeIf { it.isNotBlank() }
                ?: ""
        )
    }
    var coverType by remember {
        mutableStateOf(
            existingHighlight?.coverType
                ?: if (preselectedStory?.mediaKey?.isNotBlank() == true) "IMAGE" else "MONOGRAM"
        )
    }
    var mediaKey by remember {
        mutableStateOf(existingHighlight?.mediaKey ?: preselectedStory?.mediaKey.orEmpty())
    }
    var monogramText by remember {
        mutableStateOf(
            existingHighlight?.monogramText?.ifBlank { defaultShortForm } ?: defaultShortForm
        )
    }
    var gradientIndex by remember {
        mutableIntStateOf(existingHighlight?.gradientIndex ?: 0)
    }
    var linkedStoryId by remember {
        mutableStateOf(
            existingHighlight?.linkedStoryId
                ?: preselectedStory?.id
                ?: availableStories.firstOrNull()?.id.orEmpty()
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaKey = uri.toString()
            coverType = "IMAGE"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingHighlight == null) "New Flash Highlight" else "Edit Highlight",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (existingHighlight != null && onDelete != null) {
                        TextButton(
                            onClick = { onDelete(existingHighlight) },
                            modifier = Modifier.testTag("highlight_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Highlight",
                                tint = PrismRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", color = PrismRose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Live Squircle Preview
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SquircleHighlightTile(
                        title = title.ifBlank { "Flash" },
                        coverType = coverType,
                        mediaKey = mediaKey,
                        monogramText = monogramText.ifBlank { defaultShortForm },
                        gradientIndex = gradientIndex,
                        size = 86.dp,
                        onClick = {}
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(18) },
                    label = { Text("Highlight Name") },
                    placeholder = { Text("e.g. Travel, Drops, BTS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("highlight_title_input")
                )

                // Cover Mode Toggle: Blur Word vs Image
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("MONOGRAM", "Blur Word", Icons.Rounded.BlurOn),
                        Triple("IMAGE", "Image Cover", Icons.Rounded.Image)
                    ).forEach { (mode, label, icon) ->
                        val selected = coverType == mode
                        val tint = if (mode == "MONOGRAM") PrismCyan else BrandGold
                        Surface(
                            onClick = { coverType = mode },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) tint.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) tint else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("highlight_cover_${mode.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) tint else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (coverType == "MONOGRAM") {
                    OutlinedTextField(
                        value = monogramText,
                        onValueChange = { monogramText = it.uppercase().take(6) },
                        label = { Text("Cover Word / Short Form") },
                        supportingText = { Text("Defaults to your username initials ($defaultShortForm)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("highlight_monogram_input")
                    )

                    Text(
                        text = "Glass Blur Tone",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HIGHLIGHT_GRADIENTS.forEachIndexed { idx, colors ->
                            val selected = gradientIndex == idx
                            Surface(
                                onClick = { gradientIndex = idx },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (selected) 2.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("highlight_gradient_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(colors))
                                )
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("highlight_pick_image_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Photo from Gallery", fontWeight = FontWeight.Bold)
                    }
                }

                // Pick Flash to link
                if (availableStories.isNotEmpty()) {
                    Text(
                        text = "Link a Saved Flash",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableStories.forEach { st ->
                            val sel = st.id == linkedStoryId
                            Surface(
                                onClick = {
                                    linkedStoryId = st.id
                                    if (st.mediaKey.isNotBlank() && (coverType == "IMAGE" || mediaKey.isBlank())) {
                                        mediaKey = st.mediaKey
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (sel) 2.dp else 1.dp,
                                    if (sel) BrandEmerald else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.size(54.dp)
                            ) {
                                MediaArtwork(
                                    mediaKey = st.mediaKey,
                                    contentDescription = st.overlayText.ifBlank { "Flash" },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val item = FlashHighlightItem(
                                id = existingHighlight?.id ?: "hl_${UUID.randomUUID().toString().take(8)}",
                                title = title.trim().ifBlank { "Flash" },
                                coverType = coverType,
                                mediaKey = mediaKey,
                                monogramText = monogramText.trim().ifBlank { defaultShortForm }.uppercase(),
                                gradientIndex = gradientIndex,
                                linkedStoryId = linkedStoryId,
                                createdEpochMs = existingHighlight?.createdEpochMs ?: System.currentTimeMillis()
                            )
                            onSave(item)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("highlight_save_button")
                    ) {
                        Text(if (existingHighlight == null) "Save" else "Update", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
