package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.ReelsCatalog
import com.example.model.AiCharacter
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.model.PublicProfileRecord
import com.example.model.UserAiCharacterState
import kotlinx.coroutines.delay
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.FictionalSimulationBadge
import com.example.ui.components.LiveBadgePill
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StaggeredEditorialCollage
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.BrandAmber
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import com.example.engine.GlobalSearchEngine
import com.example.model.CollaborationInvite
import com.example.ui.navigation.ExplorePreservedState
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandLiveRed
import com.example.ui.theme.BrandMagenta

private val TRENDING_HASHTAGS = GlobalSearchEngine.CURATED_HASHTAGS

private val GLOBAL_SEARCH_TABS = listOf(
    "All", "Creators", "Communities", "Posts", "Reels", "Hashtags", "Trending", "Live", "Collaborators", "AI World", "People", "Celebrities"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    profile: PlayerProfile,
    posts: List<CreatorPost> = emptyList(),
    liveSessions: List<LiveStreamSession> = emptyList(),
    communities: List<Community> = emptyList(),
    aiCharacters: List<AiCharacter> = emptyList(),
    userAiStates: Map<String, UserAiCharacterState> = emptyMap(),
    publicProfiles: List<PublicProfileRecord> = emptyList(),
    searchProfileResults: List<PublicProfileRecord> = emptyList(),
    isSearchingProfiles: Boolean = false,
    searchError: String? = null,
    collaborations: List<CollaborationInvite> = emptyList(),
    onSearchPublicProfiles: (String) -> Unit = {},
    onRetrySearch: () -> Unit = {},
    onOpenPublicProfile: (PublicProfileRecord) -> Unit = {},
    onToggleFollowPublicProfile: (PublicProfileRecord) -> Unit = {},
    onOpenAiCharacterProfile: (AiCharacter) -> Unit = {},
    onToggleFollowAiCharacter: (AiCharacter) -> Unit = {},
    onOpenPersonaProfile: (DirectoryPersona) -> Unit,
    onToggleFollowPersona: (DirectoryPersona) -> Unit,
    onMessagePersona: (DirectoryPersona) -> Unit,
    onOpenGoLive: () -> Unit = {},
    onOpenCommunity: (String) -> Unit = {},
    onOpenCommunitiesHub: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenReel: (String?) -> Unit = { onOpenReels() },
    onSaveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onUpdateDiscoveryPreferences: (
        genderPreference: String,
        priorityTags: List<String>,
        boostCelebrities: Boolean,
        boostNewCreators: Boolean
    ) -> Unit = { _, _, _, _ -> },
    onOpenPremium: () -> Unit = {},
    initialQuery: String = "",
    autoFocusSearchNonce: Int = 0,
    preservedState: ExplorePreservedState = ExplorePreservedState(),
    onPreservedStateChanged: (ExplorePreservedState) -> Unit = {}
) {
    var query by remember { mutableStateOf(initialQuery.ifBlank { preservedState.query }) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            query = initialQuery
        }
    }
    LaunchedEffect(autoFocusSearchNonce) {
        if (autoFocusSearchNonce > 0) {
            delay(120L)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    var searchTab by remember { mutableStateOf(preservedState.searchTab) }
    var selectedCategory by remember { mutableStateOf(preservedState.selectedCategory) }
    var visiblePeopleLimit by remember { mutableIntStateOf(preservedState.visiblePeopleLimit.coerceAtLeast(12)) }
    var showDiscoveryPrefsSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = preservedState.firstVisibleIndex,
        initialFirstVisibleItemScrollOffset = preservedState.firstVisibleOffset
    )
    val categoryFilters = CelebrityCatalog.DIRECTORY_CATEGORIES

    val normalizedQuery = GlobalSearchEngine.normalizeQuery(query)

    LaunchedEffect(
        query,
        searchTab,
        selectedCategory,
        visiblePeopleLimit,
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset
    ) {
        onPreservedStateChanged(
            ExplorePreservedState(
                query = query,
                searchTab = searchTab,
                selectedCategory = selectedCategory,
                visiblePeopleLimit = visiblePeopleLimit,
                firstVisibleIndex = listState.firstVisibleItemIndex,
                firstVisibleOffset = listState.firstVisibleItemScrollOffset
            )
        )
    }

    LaunchedEffect(normalizedQuery) {
        delay(GlobalSearchEngine.DEBOUNCE_MILLIS)
        onSearchPublicProfiles(query.trim())
    }

    val globalBundle = remember(
        query,
        selectedCategory,
        profile,
        publicProfiles,
        searchProfileResults,
        communities,
        posts,
        liveSessions,
        aiCharacters,
        collaborations
    ) {
        GlobalSearchEngine.search(
            rawQuery = query,
            selectedCategory = selectedCategory,
            viewerProfile = profile,
            publicProfiles = publicProfiles,
            remoteProfileResults = searchProfileResults,
            communities = communities,
            posts = posts,
            liveSessions = liveSessions,
            aiCharacters = aiCharacters,
            collaborations = collaborations
        )
    }

    val realCreatorMatches = globalBundle.realCreators

    // Instant autocomplete suggestions from real creators, personas, hashtags & communities
    val suggestions = remember(normalizedQuery, communities, realCreatorMatches) {
        if (normalizedQuery.length < 2) emptyList()
        else buildList {
            realCreatorMatches.take(3).forEach { add("@${it.username}") }
            CelebrityCatalog.DIRECTORY
                .filter { it.name.lowercase().contains(normalizedQuery) || it.handle.lowercase().contains(normalizedQuery) }
                .take(3)
                .forEach { add("@${it.handle}") }
            TRENDING_HASHTAGS
                .filter { it.lowercase().contains(normalizedQuery) }
                .take(2)
                .forEach { add(it) }
            communities
                .filter { it.name.lowercase().contains(normalizedQuery) || it.category.lowercase().contains(normalizedQuery) }
                .take(2)
                .forEach { add(it.name) }
        }.distinct().take(6)
    }

    val filteredDirectory = remember(
        normalizedQuery,
        searchTab,
        selectedCategory,
        profile.blockedAccountIds,
        profile.notInterestedIds,
        profile.interests,
        profile.contentPreferences,
        profile.discoveryCreatorPreference,
        profile.discoveryPriorityTags,
        profile.prioritizeCelebrities,
        profile.prioritizeNewCreators
    ) {
        val base = CelebrityCatalog.DIRECTORY.filter { p ->
            if (p.id in profile.blockedAccountIds || p.id in profile.notInterestedIds) return@filter false
            val matchesCat = CelebrityCatalog.matchesCategory(p, selectedCategory)
            val matchesRoleTab = when (searchTab) {
                "Celebrities" -> p.verifiedSimulated || p.simulatedFollowers >= 1_000_000L
                "Creators" -> p.simulatedFollowers < 5_000_000L
                else -> true
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                p.name.lowercase().contains(normalizedQuery) ||
                p.handle.lowercase().contains(normalizedQuery) ||
                p.niche.lowercase().contains(normalizedQuery) ||
                p.category.lowercase().contains(normalizedQuery) ||
                p.country.lowercase().contains(normalizedQuery) ||
                p.samplePostCaption.lowercase().contains(normalizedQuery)
            matchesCat && matchesRoleTab && matchesQuery
        }
        CelebrityCatalog.rankForDiscovery(
            personas = base,
            creatorPreference = profile.discoveryCreatorPreference,
            interests = profile.interests,
            contentPreferences = profile.contentPreferences,
            priorityTags = profile.discoveryPriorityTags,
            prioritizeCelebrities = profile.prioritizeCelebrities,
            prioritizeNewCreators = profile.prioritizeNewCreators
        )
    }

    val matchingPosts = remember(normalizedQuery, posts) {
        if (normalizedQuery.isEmpty()) posts.take(6)
        else posts.filter { post ->
            post.caption.lowercase().contains(normalizedQuery) ||
                post.hashtags.any { it.lowercase().contains(normalizedQuery) } ||
                post.location.lowercase().contains(normalizedQuery)
        }
    }

    val matchingReels = remember(
        normalizedQuery,
        posts,
        aiCharacters,
        profile.blockedAccountIds,
        profile.notInterestedIds
    ) {
        val ownReelsList = posts
            .filter { it.mediaType == "REEL" && it.id !in profile.notInterestedIds }
            .filter { reel ->
                normalizedQuery.isEmpty() ||
                    reel.caption.lowercase().contains(normalizedQuery) ||
                    reel.hashtags.any { it.lowercase().contains(normalizedQuery) } ||
                    reel.audioTrack.lowercase().contains(normalizedQuery) ||
                    profile.username.lowercase().contains(normalizedQuery)
            }
            .map { post ->
                ExploreReelItem(
                    id = post.id,
                    creatorHandle = post.authorHandle.ifBlank { profile.username },
                    caption = post.caption,
                    audioTrack = post.audioTrack.ifBlank { "Original Creator Audio" },
                    thumbnailMediaKey = post.mediaKey,
                    viewsCount = post.viewsCount,
                    isOwnCreatorReel = true
                )
            }
        val aiReelsList = com.example.engine.AiCreatorPublishingEngine.generateScheduledAiReels(
            personas = CelebrityCatalog.DIRECTORY,
            aiCharacters = aiCharacters,
            profile = profile,
            refreshSeed = 0,
            maxReels = 12
        ).filter { aiPost ->
            normalizedQuery.isEmpty() ||
                aiPost.caption.lowercase().contains(normalizedQuery) ||
                aiPost.hashtags.any { it.lowercase().contains(normalizedQuery) } ||
                aiPost.persona.handle.lowercase().contains(normalizedQuery) ||
                aiPost.persona.name.lowercase().contains(normalizedQuery)
        }.map { aiPost ->
            ExploreReelItem(
                id = aiPost.id,
                creatorHandle = aiPost.persona.handle,
                caption = aiPost.caption,
                audioTrack = "${aiPost.persona.niche} Original Sound",
                thumbnailMediaKey = aiPost.mediaKey,
                viewsCount = (aiPost.likesCount * 9L).coerceAtLeast(1_500L),
                isOwnCreatorReel = false
            )
        }
        val curatedList = ReelsCatalog.DISCOVERY_REELS.filter { reel ->
            reel.personaId !in profile.blockedAccountIds &&
                reel.id !in profile.notInterestedIds &&
                (normalizedQuery.isEmpty() ||
                    reel.caption.lowercase().contains(normalizedQuery) ||
                    reel.hashtags.any { it.lowercase().contains(normalizedQuery) } ||
                    reel.audioTrack.lowercase().contains(normalizedQuery) ||
                    reel.creatorHandle.lowercase().contains(normalizedQuery) ||
                    reel.creatorName.lowercase().contains(normalizedQuery))
        }.map { reel ->
            ExploreReelItem(
                id = reel.id,
                creatorHandle = reel.creatorHandle,
                caption = reel.caption,
                audioTrack = reel.audioTrack,
                thumbnailMediaKey = reel.thumbnailMediaKey,
                viewsCount = reel.baseViews,
                isOwnCreatorReel = false
            )
        }
        (ownReelsList + aiReelsList + curatedList).distinctBy { it.id }
    }

    val matchingCommunities = remember(globalBundle.communities, normalizedQuery) {
        if (normalizedQuery.isEmpty()) globalBundle.communities.take(6) else globalBundle.communities
    }

    val matchingHashtags = globalBundle.hashtags
    val activeLiveStreams = globalBundle.liveStreams

    val showAiWorld = searchTab in listOf("All", "AI World")
    val showPeople = searchTab in listOf("All", "People", "Creators", "Celebrities")
    val showPosts = searchTab in listOf("All", "Posts")
    val showReels = searchTab in listOf("All", "Reels")
    val showHashtags = searchTab in listOf("All", "Hashtags")
    val showTrending = searchTab in listOf("All", "Trending")
    val showCollaborators = searchTab in listOf("All", "Collaborators")
    val showCommunities = searchTab in listOf("All", "Communities")
    val showLive = searchTab in listOf("All", "Live")

    val matchingAiCharacters = globalBundle.aiCharacters

    fun submitQuery(text: String) {
        val clean = text.trim()
        query = clean
        if (clean.length >= 2) {
            onSaveRecentSearch(clean)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "explore_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            visiblePeopleLimit = 12
                        },
                        placeholder = { Text("Search creators, reels, #tags, clubs...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitQuery(query) }),
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester)
                            .testTag("explore_search_input")
                    )
                    Surface(
                        onClick = { showDiscoveryPrefsSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (profile.discoveryCreatorPreference != "ALL") BrandAmber else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("explore_discovery_prefs_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Discovery Preferences",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenCommunitiesHub,
                        shape = CircleShape,
                        color = BrandAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("explore_open_communities_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = "Communities Hub",
                                tint = BrandAmber,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Autocomplete Suggestions bar
                if (suggestions.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestions) { sug ->
                            Surface(
                                onClick = { submitQuery(sug.removePrefix("@")) },
                                shape = RoundedCornerShape(14.dp),
                                color = BrandAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                    Text(sug, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Persisted Recent Searches (with Clear History)
                if (query.isBlank() && profile.recentSearches.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            TextButton(
                                onClick = onClearRecentSearches,
                                modifier = Modifier.testTag("explore_clear_recent_searches")
                            ) {
                                Text("Clear History", style = MaterialTheme.typography.labelSmall, color = BrandCoral)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(profile.recentSearches.take(10)) { recent ->
                                Surface(
                                    onClick = { query = recent },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(recent, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showDiscoveryPrefsSheet) {
                    var genderPref by remember(profile.discoveryCreatorPreference) { mutableStateOf(profile.discoveryCreatorPreference) }
                    var boostCelebs by remember(profile.prioritizeCelebrities) { mutableStateOf(profile.prioritizeCelebrities) }
                    var boostNew by remember(profile.prioritizeNewCreators) { mutableStateOf(profile.prioritizeNewCreators) }
                    ModalBottomSheet(onDismissRequest = { showDiscoveryPrefsSheet = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Discovery Preferences", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Choose which creators to prioritize in Explore & For You. Preferences use voluntary creator metadata and boost rankings without hiding accounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Creator Discovery Preference", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("ALL" to "All Creators", "WOMEN" to "More Women", "MEN" to "More Men").forEach { (code, label) ->
                                    FilterChip(
                                        selected = genderPref == code,
                                        onClick = { genderPref = code },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("discovery_gender_${code.lowercase()}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Boost Celebrities & Icons", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = boostCelebs, onCheckedChange = { boostCelebs = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Boost Rising & New Creators", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = boostNew, onCheckedChange = { boostNew = it })
                            }
                            Button(
                                onClick = {
                                    onUpdateDiscoveryPreferences(
                                        genderPref,
                                        profile.discoveryPriorityTags,
                                        boostCelebs,
                                        boostNew
                                    )
                                    showDiscoveryPrefsSheet = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("discovery_prefs_save_btn")
                            ) {
                                Text("Save Preferences", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }

                // Global Search Category Tabs (9 tabs)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GLOBAL_SEARCH_TABS) { tab ->
                        FilterChip(
                            selected = searchTab == tab,
                            onClick = {
                                searchTab = tab
                                visiblePeopleLimit = 12
                            },
                            label = { Text(tab, fontWeight = if (searchTab == tab) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandAmber.copy(alpha = 0.22f),
                                selectedLabelColor = BrandAmber
                            ),
                            modifier = Modifier.testTag("search_tab_${tab.lowercase()}")
                        )
                    }
                }

                // Niche Filters when browsing People / Creators / Celebrities
                if (showPeople) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categoryFilters) { chip ->
                            FilterChip(
                                selected = selectedCategory == chip,
                                onClick = { selectedCategory = chip },
                                label = { Text(chip) },
                                modifier = Modifier.testTag("explore_filter_${chip.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
                if (isSearchingProfiles) {
                    LinearProgressIndicator(
                        color = BrandAmber,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchError != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BrandCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = searchError,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandCoral,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRetrySearch,
                                modifier = Modifier.testTag("explore_retry_search_btn")
                            ) {
                                Text("Retry", color = BrandCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Instagram-Style 3-Column Visual Explore Mosaic Grid (when browsing without typing a search query)
        if (normalizedQuery.isEmpty() && (searchTab == "All" || searchTab == "Posts" || searchTab == "Reels")) {
            item(key = "instagram_explore_mosaic_grid") {
                val mosaicPersonas = remember(filteredDirectory) { filteredDirectory.take(12) }
                if (mosaicPersonas.size >= 6) {
                    InstagramExploreMosaicSection(
                        personas = mosaicPersonas,
                        reels = matchingReels.take(4),
                        onOpenPersona = onOpenPersonaProfile,
                        onOpenReel = onOpenReel
                    )
                }
            }
        }

        // FameGram 7.1: Emerging Creators Discovery Row (Simulated)
        if (query.isBlank() && (searchTab == "All" || searchTab == "Creators")) {
            item(key = "emerging_creators_discovery_row") {
                val emergingCreators = remember(profile.category, profile.interests, profile.blockedAccountIds, profile.prioritizeNewCreators) {
                    com.example.engine.NewCreatorDiscoveryEngine.recommendEmergingCreators(profile, limit = 6)
                }
                if (emergingCreators.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Emerging Creators",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Simulated Discovery",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(emergingCreators, key = { it.id }) { rec ->
                                Surface(
                                    onClick = { onOpenPersonaProfile(rec.persona) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.35f)),
                                    modifier = Modifier.width(196.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CreatorAvatar(
                                                initials = rec.persona.name.take(2).uppercase(),
                                                colorHex = rec.persona.avatarColorHex,
                                                mediaKey = AvatarCatalog.avatarKeyForPersona(rec.persona.id, rec.persona.name, rec.persona.niche),
                                                size = 38.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = rec.persona.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "@${rec.persona.handle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${rec.stageBadge} • ${formatCompactCount(rec.persona.simulatedFollowers)} followers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandAmber,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = rec.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trending Topics Section
        if (showTrending && globalBundle.trendingTopics.isNotEmpty()) {
            item(key = "trending_topics_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Trending Topics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(globalBundle.trendingTopics, key = { it.id }) { topic ->
                            Surface(
                                onClick = { submitQuery(topic.hashtag) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.35f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = topic.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Heat ${topic.heatScore}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = topic.topic,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${topic.hashtag} • ${topic.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collaborators & Available Live Guests Section
        if (showCollaborators && globalBundle.collaborators.isNotEmpty()) {
            item(key = "collaborators_header") {
                Text(
                    text = "Collaborators & Open Guests (${globalBundle.collaborators.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            items(
                globalBundle.collaborators.take(if (searchTab == "Collaborators") 16 else 4),
                key = { it.id }
            ) { collab ->
                Surface(
                    onClick = { collab.persona?.let { onOpenPersonaProfile(it) } },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${collab.name} (@${collab.handle})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${collab.role} • ${collab.category} • Simulated",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BrandEmerald.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = collab.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Real Creators Global Search Results (`public_profiles`)
        if (showPeople && (realCreatorMatches.isNotEmpty() || isSearchingProfiles)) {
            item(key = "real_creators_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (normalizedQuery.isEmpty()) "Creators on FameGram" else "Creator Profiles (${realCreatorMatches.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isSearchingProfiles) {
                        Text("Searching...", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
                    }
                }
            }
            items(realCreatorMatches.take(visiblePeopleLimit), key = { "pub_${it.ownerUserId}_${it.profileId}" }) { rec ->
                val targetKey = "pub_${rec.ownerUserId}_${rec.profileId}"
                val isFollowingCreator = targetKey in profile.followingIds || rec.profileId in profile.followingIds
                val creatorInitials = rec.displayName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { rec.username.take(2).uppercase() }
                Surface(
                    onClick = { onOpenPublicProfile(rec) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CreatorAvatar(
                            initials = creatorInitials,
                            mediaKey = rec.avatarPreset.ifBlank { null },
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = rec.displayName.ifBlank { rec.username },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (rec.verifiedBadge) {
                                    VerifiedBadgeIcon(size = 15.dp)
                                }
                            }
                            Text(
                                text = "@${rec.username} • ${formatCompactCount(rec.followerCount)} followers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onToggleFollowPublicProfile(rec) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowingCreator) MaterialTheme.colorScheme.surface else BrandCoral
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isFollowingCreator) "Following" else "Follow",
                                color = if (isFollowingCreator) MaterialTheme.colorScheme.onSurface else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // AI World Characters Discovery Row (Stage 2)
        if (showAiWorld && matchingAiCharacters.isNotEmpty()) {
            item(key = "ai_world_characters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FameGram AI World",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        AiIdentityPill(label = "${matchingAiCharacters.size} AI Characters")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matchingAiCharacters, key = { it.characterId }) { character ->
                            val userState = userAiStates[character.characterId]
                            val isFollowing = userState?.followed == true
                            Surface(
                                onClick = { onOpenAiCharacterProfile(character) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(205.dp)
                                    .testTag("explore_ai_card_${character.characterId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CreatorAvatar(
                                            initials = character.initials,
                                            colorHex = character.avatarColorHex,
                                            mediaKey = if (character.avatarMediaKey.startsWith("avatar_")) {
                                                character.avatarMediaKey
                                            } else {
                                                AvatarCatalog.avatarKeyForPersona(
                                                    character.characterId,
                                                    character.displayName,
                                                    character.contentCategories.firstOrNull().orEmpty()
                                                )
                                            },
                                            size = 44.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = character.displayName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${character.username}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    AiIdentityPill(label = character.aiIdentityLabel)
                                    Text(
                                        text = character.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Button(
                                        onClick = { onToggleFollowAiCharacter(character) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else BrandMagenta
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow AI",
                                            color = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trending & Matching Hashtags
        if (showHashtags && matchingHashtags.isNotEmpty()) {
            item(key = "trending_hashtags") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (normalizedQuery.isEmpty()) "Trending Hashtags" else "Matching Hashtags (${matchingHashtags.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(matchingHashtags) { tag ->
                            Surface(
                                onClick = { submitQuery(tag.removePrefix("#")) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Tag, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                    Text(tag.removePrefix("#"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Live Streams discovery row
        if (showLive && activeLiveStreams.isNotEmpty()) {
            item(key = "active_live_streams") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Now (${activeLiveStreams.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeLiveStreams, key = { it.id }) { stream ->
                            Surface(
                                onClick = onOpenGoLive,
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, BrandLiveRed.copy(alpha = 0.55f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        LiveBadgePill(text = "LIVE")
                                        Text(
                                            "${stream.viewerCount + stream.simulatedViewerCount} watching",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandAmber
                                        )
                                    }
                                    Text(stream.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${stream.hostUsername} • ${stream.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else if (searchTab == "Live" && activeLiveStreams.isEmpty()) {
            item(key = "empty_live_search") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No matching live streams right now", fontWeight = FontWeight.Bold)
                        Button(onClick = onOpenGoLive) { Text("Start Your Own Live Stream") }
                    }
                }
            }
        }

        // Communities Search Results
        if (showCommunities && matchingCommunities.isNotEmpty()) {
            item(key = "matching_communities_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Communities (${matchingCommunities.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onOpenCommunitiesHub) { Text("See All", color = BrandAmber) }
                }
            }
            item(key = "matching_communities_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(matchingCommunities, key = { "explore_comm_${it.id}" }) { comm ->
                        Surface(
                            onClick = { onOpenCommunity(comm.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(210.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MediaArtwork(
                                    mediaKey = comm.coverPreset,
                                    contentDescription = comm.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Text(comm.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${comm.category} • ${formatCompactCount(comm.memberCount)} members",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reels Search Results
        if (showReels && (normalizedQuery.isNotEmpty() || searchTab == "Reels") && matchingReels.isNotEmpty()) {
            item(key = "matching_reels_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Creator & Discovery Reels (${matchingReels.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onOpenReel(matchingReels.firstOrNull()?.id) }) { Text("Watch Reels", color = BrandAmber) }
                }
            }
            items(matchingReels.take(12), key = { "search_reel_${it.id}" }) { reel ->
                Surface(
                    onClick = { onOpenReel(reel.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaArtwork(
                            mediaKey = reel.thumbnailMediaKey,
                            contentDescription = reel.caption,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${if (reel.isOwnCreatorReel) "YOUR REEL" else "@${reel.creatorHandle}"} • ${reel.audioTrack}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(reel.caption, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${formatCompactCount(reel.viewsCount)} views • Tap to play",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Reference-inspired Staggered Editorial Visual Collage
        if (query.isBlank() && searchTab == "All" && selectedCategory == "All") {
            item(key = "explore_editorial_collage") {
                val collagePersonas = remember(profile.blockedAccountIds, profile.notInterestedIds) {
                    CelebrityCatalog.DIRECTORY
                        .filter { it.id !in profile.blockedAccountIds && it.id !in profile.notInterestedIds }
                        .take(3)
                }
                if (collagePersonas.size >= 3) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Editorial Spotlight",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StaggeredEditorialCollage(
                            items = collagePersonas.map { it.samplePostMediaKey to "@${it.handle}" },
                            onItemClick = { idx -> collagePersonas.getOrNull(idx)?.let(onOpenPersonaProfile) }
                        )
                    }
                }
            }
        }

        // Search Results: Matching User Posts
        if (showPosts && (normalizedQuery.isNotEmpty() || searchTab == "Posts")) {
            item(key = "matching_posts_header") {
                Text("Posts (${matchingPosts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (matchingPosts.isEmpty()) {
                item(key = "empty_posts_search") {
                    Text(
                        "No posts matched \"$query\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(matchingPosts.take(10), key = { "search_post_${it.id}" }) { post ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaArtwork(
                                mediaKey = post.mediaKey,
                                contentDescription = post.caption,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "${post.mediaType} • ${post.hashtags.joinToString(" ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(post.caption, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // People / Creators / Celebrities Directory with pagination
        if (showPeople) {
            item(key = "directory_count") {
                Text(
                    text = "${if (searchTab == "All") "Creators & Celebrities" else searchTab} (${filteredDirectory.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredDirectory.isEmpty()) {
                item(key = "empty_directory_search") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No creators matched \"$query\"", fontWeight = FontWeight.Bold)
                            Text(
                                "Try another name, handle, niche, or switch search category tabs above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val visiblePeople = filteredDirectory.take(visiblePeopleLimit)
                items(visiblePeople, key = { it.id }) { persona ->
                    val isFollowing = persona.id in profile.followingIds
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPersonaProfile(persona) }
                            .testTag("directory_card_${persona.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(
                                initials = persona.initials,
                                colorHex = persona.avatarColorHex,
                                accentHex = persona.accentColorHex,
                                mediaKey = AvatarCatalog.avatarKeyForPersona(persona.id, persona.name, persona.niche),
                                size = 52.dp,
                                showStoryRing = true
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = persona.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (persona.verifiedSimulated) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadgeIcon(size = 15.dp)
                                    }
                                }
                                Text(
                                    text = "@${persona.handle} • ${formatCompactCount(persona.simulatedFollowers)} sim fans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${persona.role.label} • ${persona.niche}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandCoral
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isFollowing) {
                                    OutlinedButton(
                                        onClick = { onToggleFollowPersona(persona) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("follow_btn_${persona.id}")
                                    ) {
                                        Text("Following", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    Button(
                                        onClick = { onToggleFollowPersona(persona) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("follow_btn_${persona.id}")
                                    ) {
                                        Text("Follow", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                IconButton(
                                    onClick = { onMessagePersona(persona) },
                                    modifier = Modifier.testTag("dm_btn_${persona.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send fictional DM to ${persona.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredDirectory.size > visiblePeopleLimit) {
                    item(key = "load_more_people") {
                        OutlinedButton(
                            onClick = { visiblePeopleLimit += 12 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_load_more_btn")
                        ) {
                            Text("Load More Creators (${filteredDirectory.size - visiblePeopleLimit} remaining)")
                        }
                    }
                }
            }
        }
    }
}

private data class ExploreReelItem(
    val id: String,
    val creatorHandle: String,
    val caption: String,
    val audioTrack: String,
    val thumbnailMediaKey: String,
    val viewsCount: Long,
    val isOwnCreatorReel: Boolean
)

@Composable
private fun InstagramExploreMosaicSection(
    personas: List<DirectoryPersona>,
    reels: List<ExploreReelItem>,
    onOpenPersona: (DirectoryPersona) -> Unit,
    onOpenReel: (String?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_instagram_mosaic_grid"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Block 1: Instagram asymmetric 2x2 left + tall vertical Reel tile on right
        val leftFour = personas.take(4)
        val rightReel = reels.firstOrNull()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    leftFour.take(2).forEach { persona ->
                        ExploreSquareMediaTile(
                            persona = persona,
                            onClick = { onOpenPersona(persona) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    leftFour.drop(2).take(2).forEach { persona ->
                        ExploreSquareMediaTile(
                            persona = persona,
                            onClick = { onOpenPersona(persona) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            // Tall Reel feature tile on the right (matches 2 stacked squares + gap)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.495f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenReel(rightReel?.id) }
                    .testTag("explore_mosaic_reel_featured")
            ) {
                val reelMedia = rightReel?.thumbnailMediaKey?.takeIf { it.startsWith("avatar_") }
                    ?: AvatarCatalog.sceneKeyForNiche(rightReel?.id ?: "reel_feat", "Cinematography")
                MediaArtwork(
                    mediaKey = reelMedia,
                    contentDescription = rightReel?.caption ?: "Featured Reel",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.55f to Color.Transparent,
                                1f to Color(0xCC000000)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Reel",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "REEL",
                        color = BrandAmber,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = formatCompactCount(rightReel?.viewsCount ?: 84_200L) + " views",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Block 2: Crisp 3-column square row
        val nextSix = personas.drop(4).take(6)
        nextSix.chunked(3).forEach { rowItems ->
            if (rowItems.size == 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    rowItems.forEach { persona ->
                        ExploreSquareMediaTile(
                            persona = persona,
                            onClick = { onOpenPersona(persona) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreSquareMediaTile(
    persona: DirectoryPersona,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaKey = remember(persona.id, persona.samplePostMediaKey, persona.niche) {
        if (persona.samplePostMediaKey.startsWith("avatar_")) {
            persona.samplePostMediaKey
        } else {
            AvatarCatalog.sceneKeyForNiche(persona.id, persona.niche)
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        MediaArtwork(
            mediaKey = mediaKey,
            contentDescription = persona.samplePostCaption,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.58f to Color.Transparent,
                        1f to Color(0xBA000000)
                    )
                )
        )
        Text(
            text = "@${persona.handle}",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 6.dp, vertical = 5.dp)
        )
    }
}

