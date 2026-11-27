package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CURATED_MEDIA_PRESETS
import com.example.core.copyPickedImageToAppStorage
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.model.BrandSponsorship
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta

@Composable
fun CreateContentScreen(
    initialTab: Int = 0, // 0 = Photo, 1 = Reel, 2 = Story
    activeSponsorships: List<BrandSponsorship>,
    isPublishing: Boolean,
    onPublishPost: (
        mediaType: String,
        mediaKey: String,
        caption: String,
        hashtagsRaw: String,
        location: String,
        taggedUsers: List<String>,
        audioTrack: String,
        sponsoredDealId: String?
    ) -> Unit,
    onPublishStory: (
        mediaType: String,
        mediaKey: String,
        overlayText: String,
        sticker: String,
        musicTrack: String
    ) -> Unit,
    onNavigateAfterPublish: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var mediaKey by remember { mutableStateOf("preset_lifestyle") }
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("#creator #aesthetic #trending") }
    var location by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedAudio by remember { mutableStateOf(MilestoneAndTaskCatalog.TRENDING_AUDIOS.first().title) }
    var selectedDealId by remember { mutableStateOf<String?>(null) }

    // Story-specific state
    var storyMediaType by remember { mutableStateOf("PHOTO") }
    var storyOverlayText by remember { mutableStateOf("") }
    var storySticker by remember { mutableStateOf("SPARK") }
    var storyMusic by remember { mutableStateOf("Golden Hour Lo-Fi") }

    val context = LocalContext.current

    // Zero-permission Android Photo Picker (Google Play Policy Compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaKey = copyPickedImageToAppStorage(context, uri) ?: uri.toString().take(300)
        }
    }

    val taggableAccounts = remember {
        CelebrityCatalog.DIRECTORY.take(8).map { "@${it.handle}" }
    }

    val parsedHashtags = remember(hashtagsRaw) {
        hashtagsRaw.split(" ", ",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val previewQuality = remember(selectedTab, caption, parsedHashtags, location, selectedTags, selectedAudio) {
        FollowerSimulationEngine.calculateContentQuality(
            caption = caption,
            hashtags = parsedHashtags,
            location = location,
            taggedUsers = selectedTags,
            audioTrack = selectedAudio,
            isReel = selectedTab == 1
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Creator Studio",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Image Post") },
                modifier = Modifier.testTag("create_tab_photo")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Video / Reel") },
                modifier = Modifier.testTag("create_tab_reel")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("24h Story") },
                modifier = Modifier.testTag("create_tab_story")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Media Preview & Picker
            item(key = "media_preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (selectedTab == 0) 1.25f else 0.95f)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        MediaArtwork(
                            mediaKey = mediaKey,
                            contentDescription = "Selected media preview",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (selectedTab == 2 && storyOverlayText.isNotBlank()) {
                            Surface(
                                color = Color(0xAA000000),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = storyOverlayText,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (selectedTab == 2 && storySticker.isNotBlank()) {
                            Surface(
                                color = BrandCoral,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = storySticker,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_gallery_media_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload from Device")
                        }
                    }

                    Text(
                        text = "Or pick a Studio Shot Preset",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CURATED_MEDIA_PRESETS, key = { it.key }) { preset ->
                            val isSelected = mediaKey == preset.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(86.dp)
                                    .clickable { mediaKey = preset.key }
                                    .testTag("media_preset_${preset.key}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(78.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) BrandCoral else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    MediaArtwork(
                                        mediaKey = preset.key,
                                        contentDescription = preset.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = BrandCoral,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.niche,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0 || selectedTab == 1) {
                // Quality Score Preview Bar
                item(key = "quality_preview") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = BrandAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Projected Content Quality",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Text(
                                    text = "$previewQuality / 100",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (previewQuality >= 80) BrandEmerald else BrandAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { previewQuality / 100f },
                                color = if (previewQuality >= 80) BrandEmerald else BrandCoral,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }

                // Caption, Hashtags, Location
                item(key = "post_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(500) },
                            label = { Text("Write a compelling caption...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_caption_input")
                        )
                        OutlinedTextField(
                            value = hashtagsRaw,
                            onValueChange = { hashtagsRaw = it },
                            label = { Text("Hashtags (space separated)") },
                            leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_hashtags_input")
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it.take(80) },
                            label = { Text("Add Location (e.g., Mumbai, Tokyo, Santorini)") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_location_input")
                        )
                    }
                }

                // Trending Audio Selector for Reels
                if (selectedTab == 1) {
                    item(key = "reel_audio") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = BrandCoral)
                                Text(
                                    text = "Trending Reel Audio (Boosts Viral Chance)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { audio ->
                                    FilterChip(
                                        selected = selectedAudio == audio.title,
                                        onClick = { selectedAudio = audio.title },
                                        label = { Text("${audio.title} (+${audio.viralBonusPct}%)") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Tag Users
                item(key = "tag_users") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tag Collaborators / Creators",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(taggableAccounts) { handle ->
                                val isTagged = handle in selectedTags
                                FilterChip(
                                    selected = isTagged,
                                    onClick = {
                                        selectedTags = if (isTagged) selectedTags - handle else (selectedTags + handle).take(10)
                                    },
                                    label = { Text(handle) }
                                )
                            }
                        }
                    }
                }

                // Active Brand Sponsorship Deliverables
                val matchingDeals = activeSponsorships.filter {
                    it.status == "ACTIVE" &&
                        ((selectedTab == 0 && it.deliverableType == "PHOTO") ||
                            (selectedTab == 1 && it.deliverableType == "REEL"))
                }
                if (matchingDeals.isNotEmpty()) {
                    item(key = "sponsor_attachment") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Attach Active Brand Sponsorship",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandAmber
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(matchingDeals, key = { it.id }) { deal ->
                                    FilterChip(
                                        selected = selectedDealId == deal.id,
                                        onClick = {
                                            selectedDealId = if (selectedDealId == deal.id) null else deal.id
                                        },
                                        label = { Text("${deal.brandName} (${deal.completedPosts}/${deal.requiredPosts})") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Publish Post / Reel Button
                item(key = "publish_post_cta") {
                    Button(
                        onClick = {
                            val type = if (selectedTab == 1) "REEL" else "PHOTO"
                            onPublishPost(
                                type,
                                mediaKey,
                                caption,
                                hashtagsRaw,
                                location,
                                selectedTags,
                                if (selectedTab == 1) selectedAudio else "",
                                selectedDealId
                            )
                            caption = ""
                            selectedDealId = null
                            onNavigateAfterPublish()
                        },
                        enabled = !isPublishing,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("publish_content_button")
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (selectedTab == 1) "Publish Reel Now" else "Share Photo Post",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // 24h Story Studio
                item(key = "story_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = storyMediaType == "PHOTO",
                                onClick = { storyMediaType = "PHOTO" },
                                label = { Text("Photo Story") }
                            )
                            FilterChip(
                                selected = storyMediaType == "VIDEO",
                                onClick = { storyMediaType = "VIDEO" },
                                label = { Text("Video Clip Story") }
                            )
                        }
                        OutlinedTextField(
                            value = storyOverlayText,
                            onValueChange = { storyOverlayText = it.take(200) },
                            label = { Text("Story Text Overlay") },
                            placeholder = { Text("Behind the scenes at sunset...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_text_input")
                        )
                        Text("Sticker", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("SPARK", "POLL: HOT/YES", "Q&A", "NEW DROP", "LIVE BTS", "MUSIC")) { st ->
                                FilterChip(
                                    selected = storySticker == st,
                                    onClick = { storySticker = st },
                                    label = { Text(st) }
                                )
                            }
                        }
                        Text("Story Music", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MilestoneAndTaskCatalog.TRENDING_AUDIOS, key = { it.id }) { audio ->
                                FilterChip(
                                    selected = storyMusic == audio.title,
                                    onClick = { storyMusic = audio.title },
                                    label = { Text(audio.title) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onPublishStory(
                                    storyMediaType,
                                    mediaKey,
                                    storyOverlayText,
                                    storySticker,
                                    storyMusic
                                )
                                storyOverlayText = ""
                                onNavigateAfterPublish()
                            },
                            enabled = !isPublishing,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("publish_story_button")
                        ) {
                            Text(
                                text = "Publish 24h Story",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
