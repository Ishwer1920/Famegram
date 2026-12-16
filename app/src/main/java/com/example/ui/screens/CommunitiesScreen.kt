package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCount
import com.example.engine.AvatarCatalog
import com.example.engine.CelebrityCatalog
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CommunityLeagueEngine
import com.example.engine.LivingCommunityEngine
import com.example.engine.MediaLibraryCatalog
import com.example.model.Community
import com.example.model.CommunityChatMessage
import com.example.model.CommunityPost
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.navigation.CommunitiesHubPreservedState
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Resolves a varied, category-matched cover asset key so communities never repeat
 * the same generic placeholder cover across discovery cards and detail headers.
 */
internal fun resolveDistinctCommunityCoverKey(community: Community): String {
    val raw = community.coverPreset.trim()
    val isGenericDefault = raw.isBlank() ||
        raw == MediaLibraryCatalog.DEFAULT_PRESET_KEY ||
        raw.startsWith("preset_")
    if (!isGenericDefault && raw.startsWith("avatar_")) return raw

    val normalizedCat = community.category.trim().lowercase()
    val mappedCatalogCategory = when {
        normalizedCat.contains("fashion") || normalizedCat.contains("beauty") || normalizedCat.contains("lifestyle") || normalizedCat.contains("fitness") -> "Lifestyle Photography"
        normalizedCat.contains("travel") || normalizedCat.contains("nature") || normalizedCat.contains("outdoor") -> "Nature & Travel"
        normalizedCat.contains("photo") || normalizedCat.contains("street") || normalizedCat.contains("urban") || normalizedCat.contains("dance") -> "Urban Photography"
        normalizedCat.contains("gaming") || normalizedCat.contains("tech") || normalizedCat.contains("music") || normalizedCat.contains("art") || normalizedCat.contains("creator") -> "Creative Studio"
        normalizedCat.contains("food") || normalizedCat.contains("design") || normalizedCat.contains("business") || normalizedCat.contains("home") -> "Modern Interiors"
        normalizedCat.contains("film") || normalizedCat.contains("cinema") || normalizedCat.contains("vlog") -> "Cinematic Landscapes"
        else -> null
    }
    val exactPool = MediaLibraryCatalog.byCategory(community.category)
    val mappedPool = mappedCatalogCategory?.let { MediaLibraryCatalog.byCategory(it) }.orEmpty()
    val pool = when {
        exactPool.isNotEmpty() -> exactPool
        mappedPool.isNotEmpty() -> mappedPool
        else -> MediaLibraryCatalog.ASSETS
    }
    if (pool.isEmpty()) return AvatarCatalog.sceneKeyForNiche(community.id.ifBlank { community.name }, community.category)
    val seed = abs((community.id.ifBlank { community.name } + "|" + normalizedCat).hashCode())
    return pool[seed % pool.size].key
}

/**
 * Community 2.0 Discovery Hub:
 * - Debounced search bar + Create Community CTA
 * - 5 Filter Pills (For You, Trending, Rankings, My Communities, Categories)
 * - Curated Sections (Featured, Trending Now, Fastest Growing, Global League Preview,
 *   Recommended for You, My Communities, Recently Joined, Discover by Category, Challenges)
 * - Distinct cards with cover, verified badge, total members, 24h growth, tier & Join/Joined/Requested CTA
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunitiesHubScreen(
    profile: PlayerProfile,
    communities: List<Community>,
    onBack: () -> Unit,
    onOpenCommunity: (String) -> Unit,
    onToggleJoin: (Community) -> Unit,
    onCreateCommunity: (
        name: String,
        description: String,
        category: String,
        coverPreset: String,
        isPrivate: Boolean,
        rules: List<String>
    ) -> Unit,
    preservedState: CommunitiesHubPreservedState = CommunitiesHubPreservedState(),
    onPreservedStateChanged: (CommunitiesHubPreservedState) -> Unit = {}
) {
    var searchInput by remember { mutableStateOf(preservedState.searchInput) }
    var debouncedQuery by remember { mutableStateOf(preservedState.searchInput.trim()) }
    var selectedFilter by remember { mutableStateOf(preservedState.selectedFilter) }
    var selectedCategory by remember { mutableStateOf(preservedState.selectedCategory) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = preservedState.firstVisibleIndex,
        initialFirstVisibleItemScrollOffset = preservedState.firstVisibleOffset
    )

    LaunchedEffect(
        searchInput,
        selectedFilter,
        selectedCategory,
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset
    ) {
        onPreservedStateChanged(
            CommunitiesHubPreservedState(
                searchInput = searchInput,
                selectedFilter = selectedFilter,
                selectedCategory = selectedCategory,
                firstVisibleIndex = listState.firstVisibleItemIndex,
                firstVisibleOffset = listState.firstVisibleItemScrollOffset
            )
        )
    }

    LaunchedEffect(searchInput) {
        delay(220L)
        debouncedQuery = searchInput.trim()
    }

    val categories = remember(communities) {
        listOf("All") + communities.map { it.category }.distinct().sorted()
    }
    val followedHandles = remember(profile.followingIds) {
        CelebrityCatalog.DIRECTORY
            .filter { it.id in profile.followingIds }
            .map { it.handle }
            .toSet()
    }
    val rankedAll = remember(communities, profile, followedHandles, debouncedQuery) {
        CommunityDiscoveryEngine.rankCommunities(
            communities = communities,
            profile = profile,
            followedHandles = followedHandles,
            searchQuery = debouncedQuery
        )
    }
    val league24h = remember(communities, profile.userId, profile.activeProfileId, profile.joinedCommunityIds) {
        CommunityLeagueEngine.buildLeaderboard(
            communities = communities,
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            mode = CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING,
            playerUserId = profile.userId,
            playerProfileId = profile.activeProfileId,
            joinedCommunityIds = profile.joinedCommunityIds.toSet(),
            topLimit = 25
        )
    }
    val rankById = remember(league24h) {
        league24h.topEntries.associate { it.community.id to it.rank }
    }

    val myOwned = remember(rankedAll) { rankedAll.filter { it.isOwner } }
    val myJoined = remember(rankedAll) { rankedAll.filter { it.isJoined && !it.isOwner } }
    val featured = remember(rankedAll) {
        rankedAll.filter { it.community.isTrending || it.community.verifiedCommunity }.take(6)
    }
    val fastestGrowing = remember(rankedAll) {
        rankedAll.sortedByDescending { it.growth24h }.take(6)
    }
    val recommended = remember(rankedAll) {
        rankedAll.filter { !it.isOwner && !it.isJoined }
    }

    val categoryFiltered = remember(rankedAll, selectedCategory) {
        if (selectedCategory == "All") rankedAll
        else rankedAll.filter { it.community.category.equals(selectedCategory, ignoreCase = true) }
    }
    val mostActiveList = remember(rankedAll) {
        rankedAll.sortedByDescending {
            maxOf(it.community.dailyActiveSimulatedCount, it.community.onlineSimulatedCount * 6L, it.community.activePollVotesCount)
        }
    }
    val risingList = remember(rankedAll) {
        rankedAll.sortedByDescending {
            LivingCommunityEngine.computeNormalizedWarScore(it.community, LivingCommunityEngine.CompetitionCategory.FASTEST_GROWTH)
        }
    }
    val categoryCounts = remember(rankedAll, categories) {
        categories.drop(1).associateWith { cat ->
            rankedAll.count { it.community.category.equals(cat, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Communities", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${communities.size} active creator clubs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("communities_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_community_top_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_community_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Community")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("communities_hub_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search Bar
            item(key = "hub_search") {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = { Text("Search communities, niches, hosts...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search communities") },
                    trailingIcon = {
                        if (searchInput.isNotEmpty()) {
                            IconButton(onClick = { searchInput = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("communities_search_input")
                )
            }

            // Super Community 3.0 Discovery Filter Pills
            item(key = "hub_filter_pills") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        "FOR_YOU" to "For You",
                        "TRENDING" to "Trending",
                        "MOST_ACTIVE" to "Most Active",
                        "RISING" to "Rising",
                        "RANKINGS" to "Rankings",
                        "WARS" to "Wars & XP",
                        "MY" to "My Communities (${myOwned.size + myJoined.size})",
                        "CATEGORIES" to "Categories"
                    )
                    items(tabs, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label, fontWeight = if (selectedFilter == key) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("hub_filter_$key")
                        )
                    }
                }
            }

            // Mode 1: Global Community League Rankings
            if (selectedFilter == "RANKINGS") {
                item(key = "hub_rankings_full") {
                    GlobalCommunityLeaguePanel(
                        communities = communities,
                        profile = profile,
                        onOpenCommunity = onOpenCommunity
                    )
                }
            } else if (selectedFilter == "WARS") {
                item(key = "hub_wars_full") {
                    CommunityWarsAndLevelsPanel(
                        communities = communities,
                        profile = profile,
                        onOpenCommunity = onOpenCommunity
                    )
                }
            } else if (debouncedQuery.isNotBlank()) {
                // Direct search results
                if (rankedAll.isEmpty()) {
                    item(key = "hub_search_empty") {
                        HubEmptyCard(
                            title = "No communities matched \"$debouncedQuery\"",
                            subtitle = "Start a brand-new club for this topic and lead the leaderboard.",
                            onCreateClick = { showCreateDialog = true }
                        )
                    }
                } else {
                    items(rankedAll, key = { "search_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
            } else when (selectedFilter) {
                "TRENDING" -> {
                    item(key = "trending_header") {
                        Text("Trending & Fastest Growing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    items(fastestGrowing + rankedAll.filterNot { it in fastestGrowing }, key = { "tr_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
                "MOST_ACTIVE" -> {
                    item(key = "most_active_header") {
                        Text("Most Active Communities Right Now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    items(mostActiveList, key = { "act_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
                "RISING" -> {
                    item(key = "rising_header") {
                        Text("Rising Communities • Size-Normalized", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    items(risingList, key = { "ris_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
                "MY" -> {
                    if (myOwned.isEmpty() && myJoined.isEmpty()) {
                        item(key = "my_empty") {
                            HubEmptyCard(
                                title = "You haven't joined or created a community yet",
                                subtitle = "Create your own creator community or join one to unlock polls, missions, and rankings.",
                                onCreateClick = { showCreateDialog = true }
                            )
                        }
                    } else {
                        if (myOwned.isNotEmpty()) {
                            item(key = "my_owned_hdr") {
                                Text("Created by @${profile.username} (${myOwned.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = FameAmber)
                            }
                            items(myOwned, key = { "owned_${it.community.id}" }) { ranked ->
                                CommunityHubCard(
                                    ranked = ranked,
                                    profile = profile,
                                    rank = rankById[ranked.community.id],
                                    onOpen = { onOpenCommunity(ranked.community.id) },
                                    onToggleJoin = { onToggleJoin(ranked.community) }
                                )
                            }
                        }
                        if (myJoined.isNotEmpty()) {
                            item(key = "my_joined_hdr") {
                                Text("Recently Joined (${myJoined.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = FameEmerald)
                            }
                            items(myJoined, key = { "joined_${it.community.id}" }) { ranked ->
                                CommunityHubCard(
                                    ranked = ranked,
                                    profile = profile,
                                    rank = rankById[ranked.community.id],
                                    onOpen = { onOpenCommunity(ranked.community.id) },
                                    onToggleJoin = { onToggleJoin(ranked.community) }
                                )
                            }
                        }
                    }
                }
                "CATEGORIES" -> {
                    item(key = "cat_bento_grid") {
                        val gridCategories = categories.drop(1)
                        val rows = remember(gridCategories) { gridCategories.chunked(2) }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowPair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPair.forEach { cat ->
                                        val isSelected = selectedCategory == cat
                                        val clubCount = categoryCounts[cat] ?: 0
                                        Surface(
                                            onClick = { selectedCategory = if (isSelected) "All" else cat },
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color(0xFF14151D),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(98.dp)
                                                .testTag("cat_bento_$cat")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp)
                                            ) {
                                                Column(modifier = Modifier.align(Alignment.TopStart)) {
                                                    Text(
                                                        text = cat,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = "$clubCount active clubs",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFFA8ACBE)
                                                    )
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.White.copy(alpha = if (isSelected) 0.24f else 0.10f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .size(28.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "↗",
                                                            color = Color.White,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (rowPair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    item(key = "cat_pills") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories, key = { "hub_cat_$it" }) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                    items(categoryFiltered, key = { "cat_item_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
                else -> {
                    // FOR_YOU: Curated 9-Section Editorial Hub
                    // 1. Featured Communities Carousel
                    if (featured.isNotEmpty()) {
                        item(key = "sec_featured_hdr") {
                            HubSectionHeader(title = "Featured Communities", actionLabel = "Rankings") {
                                selectedFilter = "RANKINGS"
                            }
                        }
                        item(key = "sec_featured_row") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(featured, key = { "feat_${it.community.id}" }) { ranked ->
                                    FeaturedCommunityCarouselCard(
                                        ranked = ranked,
                                        rank = rankById[ranked.community.id],
                                        onOpen = { onOpenCommunity(ranked.community.id) }
                                    )
                                }
                            }
                        }
                    }

                    // 2. Global Community League Preview Banner
                    item(key = "sec_league_preview") {
                        Surface(
                            onClick = { selectedFilter = "RANKINGS" },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hub_league_preview_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FameGold)
                                        Text("Community League • Fastest Growing (24h)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("View All ›", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                league24h.topEntries.take(3).forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenCommunity(entry.community.id) }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${entry.rank} ${entry.community.name}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (entry.periodStats.hasSufficientHistory) "+${formatCompactCount(entry.periodStats.netNewMembers)} (24h)" else formatCompactCount(entry.community.reconciledMemberCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FameEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. My Communities
                    if (myOwned.isNotEmpty()) {
                        item(key = "sec_my_hdr") {
                            HubSectionHeader(title = "My Communities (${myOwned.size})", actionLabel = "Create") {
                                showCreateDialog = true
                            }
                        }
                        items(myOwned, key = { "hub_my_${it.community.id}" }) { ranked ->
                            CommunityHubCard(
                                ranked = ranked,
                                profile = profile,
                                rank = rankById[ranked.community.id],
                                onOpen = { onOpenCommunity(ranked.community.id) },
                                onToggleJoin = { onToggleJoin(ranked.community) }
                            )
                        }
                    }

                    // 4. Recently Joined
                    if (myJoined.isNotEmpty()) {
                        item(key = "sec_joined_hdr") {
                            HubSectionHeader(title = "Recently Joined", actionLabel = "See All") {
                                selectedFilter = "MY"
                            }
                        }
                        items(myJoined.take(3), key = { "hub_rj_${it.community.id}" }) { ranked ->
                            CommunityHubCard(
                                ranked = ranked,
                                profile = profile,
                                rank = rankById[ranked.community.id],
                                onOpen = { onOpenCommunity(ranked.community.id) },
                                onToggleJoin = { onToggleJoin(ranked.community) }
                            )
                        }
                    }

                    // 5. Discover by Category Quick Strip
                    item(key = "sec_cat_strip") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubSectionHeader(title = "Discover by Category", actionLabel = "Browse") {
                                selectedFilter = "CATEGORIES"
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categories.drop(1), key = { "disc_cat_$it" }) { cat ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedCategory = cat
                                            selectedFilter = "CATEGORIES"
                                        },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }

                    // 6. Recommended for You
                    item(key = "sec_rec_hdr") {
                        HubSectionHeader(title = "Recommended for You", actionLabel = "Trending") {
                            selectedFilter = "TRENDING"
                        }
                    }
                    items(recommended, key = { "hub_rec_${it.community.id}" }) { ranked ->
                        CommunityHubCard(
                            ranked = ranked,
                            profile = profile,
                            rank = rankById[ranked.community.id],
                            onOpen = { onOpenCommunity(ranked.community.id) },
                            onToggleJoin = { onToggleJoin(ranked.community) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCommunityDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, cat, cover, isPriv, rules ->
                onCreateCommunity(name, desc, cat, cover, isPriv, rules)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun HubSectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        TextButton(onClick = onAction) {
            Text(actionLabel, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HubEmptyCard(title: String, subtitle: String, onCreateClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onCreateClick) {
                Text("Create Your Community", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FeaturedCommunityCarouselCard(
    ranked: CommunityDiscoveryEngine.RankedCommunity,
    rank: Int?,
    onOpen: () -> Unit
) {
    val community = ranked.community
    val resolvedCoverKey = remember(community.id, community.coverPreset, community.category) {
        resolveDistinctCommunityCoverKey(community)
    }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(264.dp)
            .height(166.dp)
            .testTag("featured_comm_${community.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaArtwork(mediaKey = resolvedCoverKey, contentDescription = community.name, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x4408090F),
                            0.45f to Color(0x6608090F),
                            1f to Color(0xEE08090F)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (rank != null) {
                    Surface(shape = RoundedCornerShape(50), color = FameGold) {
                        Text(
                            "#$rank",
                            color = Color.Black,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        community.category,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        community.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (community.verifiedCommunity) {
                        Icon(Icons.Default.Verified, contentDescription = "Verified", tint = FameAmber, modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    "${formatCompactCount(community.reconciledMemberCount)} members" +
                        if (ranked.growth24h > 0L) " • +${formatCompactCount(ranked.growth24h)} (24h)" else "",
                    color = Color(0xFFD6D8E6),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun CommunityHubCard(
    ranked: CommunityDiscoveryEngine.RankedCommunity,
    profile: PlayerProfile,
    rank: Int?,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    val community = ranked.community
    val isJoined = CommunityDiscoveryEngine.isProfileMember(community, profile)
    val isPending = !isJoined && CommunityDiscoveryEngine.isProfilePendingApproval(community, profile)
    val resolvedCoverKey = remember(community.id, community.coverPreset, community.category) {
        resolveDistinctCommunityCoverKey(community)
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_card_${community.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                MediaArtwork(mediaKey = resolvedCoverKey, contentDescription = community.name, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x3D08090F),
                                0.48f to Color(0x6608090F),
                                1f to Color(0xEB08090F)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (rank != null) {
                            Surface(shape = RoundedCornerShape(50), color = FameGold) {
                                Text(
                                    "#$rank",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Text(
                                community.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.56f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                if (community.isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                if (community.isPrivate) "Private" else "Public",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            community.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (community.verifiedCommunity) {
                            Icon(Icons.Default.Verified, contentDescription = "Verified", tint = FameAmber, modifier = Modifier.size(16.dp))
                        }
                    }
                    val activeSim = maxOf(
                        community.dailyActiveSimulatedCount,
                        (community.effectiveSimulatedMemberCount * 0.14).toLong()
                    )
                    Text(
                        "${formatCompactCount(community.reconciledMemberCount)} members" +
                            (if (activeSim > 0L) " • ${formatCompactCount(activeSim)} active" else "") +
                            " • Health ${community.healthScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDCE0EE)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ranked.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        community.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                when {
                    isJoined -> OutlinedButton(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("community_join_btn_${community.id}")
                    ) { Text("Joined", fontWeight = FontWeight.Bold) }
                    isPending -> OutlinedButton(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("community_join_btn_${community.id}")
                    ) { Text("Requested", fontWeight = FontWeight.Bold) }
                    else -> Button(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("community_join_btn_${community.id}")
                    ) { Text(if (community.isPrivate) "Request" else "Join", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

/**
 * Community Detail 2.0:
 * - Rich Hero Cover + Reconciled Members + Growth + Global Rank + League Tier + Join/Requested/Share
 * - Owner Quick Actions (Promote, Bio Link, Post, Poll, Analytics, Edit)
 * - 6 Tabs: Home, Posts, Polls, Members (incl. Private Join Request Approval Queue), Rankings, About (incl. Analytics Dashboard)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDetailScreen(
    community: Community,
    posts: List<CommunityPost>,
    profile: PlayerProfile,
    allCommunities: List<Community> = emptyList(),
    promotions: List<PromotionCampaign> = emptyList(),
    onBack: () -> Unit,
    onToggleJoin: () -> Unit,
    onPublishPost: (
        postType: String,
        text: String,
        mediaKey: String,
        pollQuestion: String,
        pollOptions: List<String>,
        eventTitle: String,
        eventDateLabel: String,
        pollDurationHours: Long
    ) -> Unit,
    onToggleLike: (postId: String, currentlyLiked: Boolean) -> Unit,
    onAddComment: (postId: String, commentText: String) -> Unit,
    onVotePoll: (post: CommunityPost, optionIndex: Int) -> Unit,
    onReportOrHidePost: (postId: String, hideForModeration: Boolean) -> Unit,
    onSetBioCommunity: (Community?) -> Unit = {},
    onShareCommunity: (Community, String) -> Unit = { _, _ -> },
    onUpdateCommunity: (String, String, String, String, Boolean) -> Unit = { _, _, _, _, _ -> },
    onDeleteCommunity: (String) -> Unit = {},
    onOpenPromotions: () -> Unit = {},
    onLaunchCommunityAd: (Community, PromotionPlan) -> Unit = { _, _ -> },
    onRespondJoinRequest: (requesterKey: String, approve: Boolean) -> Unit = { _, _ -> },
    onClaimReward: (rewardId: String, isMission: Boolean, title: String, coinReward: Long, repReward: Long) -> Unit = { _, _, _, _, _ -> },
    onOpenCommunity: (String) -> Unit = {},
    chatMessages: List<CommunityChatMessage> = emptyList(),
    selectedChannel: String = "General",
    onSelectChannel: (String) -> Unit = {},
    onSendChatMessage: (channel: String, text: String, replyToHandle: String, replyToSnippet: String) -> Unit = { _, _, _, _ -> },
    onReactChat: (messageId: String, emoji: String) -> Unit = { _, _ -> },
    onTogglePinChat: (messageId: String, pinned: Boolean) -> Unit = { _, _ -> },
    onUpdateChannels: (List<String>) -> Unit = {},
    onClaimEventReward: (eventPostId: String, eventTitle: String) -> Unit = { _, _ -> },
    onPublishPost50: (
        postType: String,
        text: String,
        mediaKey: String,
        pollQuestion: String,
        pollOptions: List<String>,
        eventTitle: String,
        eventDateLabel: String,
        pollDurationHours: Long,
        channelName: String,
        eventType: String,
        eventDurationMinutes: Long,
        eventRewardCoins: Long,
        eventRules: String,
        allowMultipleChoice: Boolean
    ) -> Unit = { type, text, media, pollQ, pollOpts, evTitle, evDate, pollHrs, _, _, _, _, _, _ ->
        onPublishPost(type, text, media, pollQ, pollOpts, evTitle, evDate, pollHrs)
    }
) {
    val isOwner = CommunityDiscoveryEngine.isProfileOwner(community, profile) ||
        (community.ownerUserId == profile.userId && !community.isSimulatedSeed)
    val isJoined = CommunityDiscoveryEngine.isProfileMember(community, profile)
    val isPending = !isJoined && CommunityDiscoveryEngine.isProfilePendingApproval(community, profile)
    val isModerator = isOwner || profile.userId in community.adminIds || profile.userId in community.moderatorIds
    val isBioLinked = profile.bioCommunityId == community.id

    var selectedTab by remember { mutableIntStateOf(0) }
    var showComposer by remember { mutableStateOf(false) }
    var composerInitialType by remember { mutableStateOf("POST") }
    var showPromoteSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var commentTargetPostId by remember { mutableStateOf<String?>(null) }
    var commentInput by remember { mutableStateOf("") }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val communityShareUrl = "https://famegram.evokinstudios.app/community/${community.id}"

    val communityPool = remember(allCommunities, community) {
        if (allCommunities.any { it.id == community.id }) allCommunities else allCommunities + community
    }
    val globalBoard = remember(communityPool) {
        CommunityLeagueEngine.buildLeaderboard(
            communities = communityPool,
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            mode = CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING,
            topLimit = 500
        )
    }
    val catBoard = remember(communityPool, community.category) {
        CommunityLeagueEngine.buildLeaderboard(
            communities = communityPool,
            period = CommunityLeagueEngine.LeaderboardPeriod.HOURS_24,
            mode = CommunityLeagueEngine.LeaderboardMode.FASTEST_GROWING,
            categoryFilter = community.category,
            topLimit = 500
        )
    }
    val globalRank = remember(globalBoard, community.id) {
        globalBoard.topEntries.firstOrNull { it.community.id == community.id }?.rank ?: 0
    }
    val categoryRank = remember(catBoard, community.id) {
        catBoard.topEntries.firstOrNull { it.community.id == community.id }?.rank ?: 0
    }
    val growth24h = remember(community) {
        CommunityLeagueEngine.computePeriodGrowth(community, CommunityLeagueEngine.LeaderboardPeriod.HOURS_24)
    }
    val tier = remember(community.reconciledMemberCount) {
        CommunityLeagueEngine.LeagueTier.forMemberCount(community.reconciledMemberCount)
    }
    val communityCampaigns = remember(promotions, community.id) {
        promotions.filter { it.targetCommunityId == community.id }.sortedByDescending { it.startedAtEpochMs }
    }
    val visiblePosts = remember(posts) { posts.filterNot { it.isHidden } }
    val pollPosts = remember(visiblePosts) { visiblePosts.filter { it.postType == "POLL" } }
    val eventPosts = remember(visiblePosts) { visiblePosts.filter { it.postType == "EVENT" } }
    val feedPosts = remember(visiblePosts) { visiblePosts.filter { it.postType != "POLL" } }

    val tabTitles = listOf(
        "Overview",
        "Feed",
        "Chat (${chatMessages.size})",
        "Polls (${pollPosts.size})",
        "Events (${eventPosts.size})",
        "Members",
        "League",
        "Insights"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(community.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (community.verifiedCommunity) {
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            "${formatCompactCount(community.reconciledMemberCount)} members • ${tier.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("community_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onToggleJoin, modifier = Modifier.testTag("community_detail_join_btn")) {
                        Text(
                            when {
                                isJoined -> "Joined"
                                isPending -> "Requested"
                                community.isPrivate -> "Request"
                                else -> "Join"
                            },
                            color = if (isJoined) FameEmerald else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            if (isOwner) {
                FloatingActionButton(
                    onClick = {
                        composerInitialType = when (selectedTab) {
                            3 -> "POLL"
                            4 -> "EVENT"
                            else -> "POST"
                        }
                        showComposer = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("community_new_post_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Community Post")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Hero Header + Owner Actions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                val detailCoverKey = remember(community.id, community.coverPreset, community.category) {
                    resolveDistinctCommunityCoverKey(community)
                }
                MediaArtwork(mediaKey = detailCoverKey, contentDescription = community.name, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.85f))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(tier.badgeColorHex)) {
                            Text("${tier.label} Tier", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                        if (globalRank > 0) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f)) {
                                Text("Global #$globalRank", color = FameGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f)) {
                            Text(if (community.isPrivate) "Private" else "Public", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                    }
                    Text(
                        "${formatCompactCount(community.reconciledMemberCount)} members" +
                            (if (growth24h.hasSufficientHistory && growth24h.netNewMembers > 0L) " • +${formatCompactCount(growth24h.netNewMembers)} in 24h" else "") +
                            " • Hosted by @${community.ownerName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                IconButton(
                    onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(communityShareUrl)) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Copy Community Link", tint = Color.White)
                }
            }

            // Owner Quick Actions Strip
            if (isOwner) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("owner_quick_actions_row")
                ) {
                    item {
                        OwnerQuickPill(
                            label = "Promote",
                            icon = Icons.Default.Campaign,
                            highlight = true,
                            modifier = Modifier.testTag("community_promote_btn")
                        ) { showPromoteSheet = true }
                    }
                    item {
                        OwnerQuickPill(if (isBioLinked) "In Bio ✓" else "Add to Bio", Icons.Default.Link, highlight = isBioLinked) {
                            onSetBioCommunity(if (isBioLinked) null else community)
                        }
                    }
                    item {
                        OwnerQuickPill("New Poll", Icons.Default.Poll) {
                            composerInitialType = "POLL"
                            showComposer = true
                        }
                    }
                    item {
                        OwnerQuickPill("New Event", Icons.Default.Event) {
                            composerInitialType = "EVENT"
                            showComposer = true
                        }
                    }
                    item {
                        OwnerQuickPill("Insights", Icons.Default.AutoGraph) { selectedTab = 7 }
                    }
                    item {
                        OwnerQuickPill("Edit", Icons.Default.Edit) { showEditDialog = true }
                    }
                }
            }

            // 6 Tabs: Home, Posts, Polls, Members, Rankings, About
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 12.dp
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("community_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    // TAB 0: OVERVIEW (Super Community 3.0)
                    0 -> {
                        if (!isJoined) {
                            item(key = "home_join_banner") {
                                JoinPromptBanner(community = community, isPending = isPending, onToggleJoin = onToggleJoin)
                            }
                        }
                        item(key = "overview_30_card") {
                            CommunityOverview30Card(
                                community = community,
                                posts = visiblePosts,
                                chatCount = chatMessages.size,
                                globalRank = globalRank
                            )
                        }
                        if (community.pinnedAnnouncement.isNotBlank()) {
                            item(key = "home_pinned") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = FameAmber.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, FameAmber.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Campaign, contentDescription = null, tint = FameAmber)
                                        Column {
                                            Text("Pinned Announcement", style = MaterialTheme.typography.labelSmall, color = FameAmber, fontWeight = FontWeight.Bold)
                                            Text(community.pinnedAnnouncement, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                        if (communityCampaigns.any { it.status == "ACTIVE" }) {
                            item(key = "home_active_promo") {
                                LiveCampaignStatusCard(communityCampaigns.first { it.status == "ACTIVE" })
                            }
                        }
                        if (community.isPrivate && !isJoined && !isOwner) {
                            item(key = "home_private_gate") {
                                PrivateCommunityNoticeCard()
                            }
                        } else {
                            items(visiblePosts.take(6), key = { "home_post_${it.id}" }) { post ->
                                CommunityPostCard(
                                    post = post,
                                    currentUserId = profile.userId,
                                    isModerator = isModerator,
                                    onToggleLike = { onToggleLike(post.id, profile.userId in post.likedByUserIds) },
                                    onOpenComment = { commentTargetPostId = post.id },
                                    onVotePoll = { idx -> onVotePoll(post, idx) },
                                    onReportOrHide = { hide -> onReportOrHidePost(post.id, hide) }
                                )
                            }
                        }
                    }

                    // TAB 1: FEED
                    1 -> {
                        if (community.isPrivate && !isJoined && !isOwner) {
                            item(key = "posts_private_gate") { PrivateCommunityNoticeCard() }
                        } else if (feedPosts.isEmpty()) {
                            item(key = "posts_empty") {
                                Text("No discussions yet. ${if (isOwner) "Tap + to share your first community update!" else ""}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(feedPosts, key = { "feed_post_${it.id}" }) { post ->
                                CommunityPostCard(
                                    post = post,
                                    currentUserId = profile.userId,
                                    isModerator = isModerator,
                                    onToggleLike = { onToggleLike(post.id, profile.userId in post.likedByUserIds) },
                                    onOpenComment = { commentTargetPostId = post.id },
                                    onVotePoll = { idx -> onVotePoll(post, idx) },
                                    onReportOrHide = { hide -> onReportOrHidePost(post.id, hide) }
                                )
                            }
                        }
                    }

                    // TAB 2: CHAT & TOPIC CHANNELS
                    2 -> {
                        if (community.isPrivate && !isJoined && !isOwner) {
                            item(key = "chat_private_gate") { PrivateCommunityNoticeCard() }
                        } else {
                            item(key = "chat_channels_panel") {
                                CommunityChatAndChannelsSection(
                                    community = community,
                                    chatMessages = chatMessages,
                                    selectedChannel = selectedChannel,
                                    isOwner = isOwner,
                                    isJoined = isJoined,
                                    onSelectChannel = onSelectChannel,
                                    onSendMessage = onSendChatMessage,
                                    onReactMessage = onReactChat,
                                    onTogglePinMessage = onTogglePinChat,
                                    onUpdateChannels = onUpdateChannels
                                )
                            }
                        }
                    }

                    // TAB 3: POLLS
                    3 -> {
                        if (isOwner) {
                            item(key = "polls_create_cta") {
                                Button(
                                    onClick = {
                                        composerInitialType = "POLL"
                                        showComposer = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_poll_cta_btn")
                                ) {
                                    Icon(Icons.Default.Poll, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create Community Poll (2–6 Options)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (community.isPrivate && !isJoined && !isOwner) {
                            item(key = "polls_private_gate") { PrivateCommunityNoticeCard() }
                        } else if (pollPosts.isEmpty()) {
                            item(key = "polls_empty") {
                                Text("No polls yet in ${community.name}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(pollPosts, key = { "poll_${it.id}" }) { post ->
                                CommunityPostCard(
                                    post = post,
                                    currentUserId = profile.userId,
                                    isModerator = isModerator,
                                    onToggleLike = { onToggleLike(post.id, profile.userId in post.likedByUserIds) },
                                    onOpenComment = { commentTargetPostId = post.id },
                                    onVotePoll = { idx -> onVotePoll(post, idx) },
                                    onReportOrHide = { hide -> onReportOrHidePost(post.id, hide) }
                                )
                            }
                        }
                    }

                    // TAB 4: EVENTS
                    4 -> {
                        if (community.isPrivate && !isJoined && !isOwner) {
                            item(key = "events_private_gate") { PrivateCommunityNoticeCard() }
                        } else {
                            item(key = "events_panel") {
                                CommunityEventsSection(
                                    community = community,
                                    eventPosts = eventPosts,
                                    isOwner = isOwner,
                                    onCreateEvent = {
                                        composerInitialType = "EVENT"
                                        showComposer = true
                                    },
                                    onClaimEventReward = onClaimEventReward
                                )
                            }
                        }
                    }

                    // TAB 5: MEMBERS & LIVING AUDIENCE COHORTS
                    5 -> {
                        item(key = "members_summary") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Member Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("• Total Members: ${formatCompactCount(community.reconciledMemberCount)}", fontWeight = FontWeight.Bold)
                                    Text("• Real Creators: ${formatCompactCount(community.effectiveRealMemberCount)}", style = MaterialTheme.typography.bodySmall)
                                    Text("• Simulated Audience: ${formatCompactCount(community.effectiveSimulatedMemberCount)}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "• Your Role: ${when {
                                            isOwner -> "Owner"
                                            profile.userId in community.adminIds -> "Admin"
                                            profile.userId in community.moderatorIds -> "Moderator"
                                            isJoined -> "Member"
                                            isPending -> "Pending Approval"
                                            else -> "Visitor"
                                        }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FameEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        item(key = "members_cohorts_card") {
                            CommunityAudienceCohortsCard(community = community, posts = visiblePosts)
                        }
                        if (isOwner && community.pendingJoinRequestUids.isNotEmpty()) {
                            item(key = "pending_requests_hdr") {
                                Text(
                                    "Pending Private Join Requests (${community.pendingJoinRequestUids.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = FameAmber
                                )
                            }
                            items(community.pendingJoinRequestUids, key = { "req_$it" }) { reqKey ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = reqKey.substringBefore("__").take(20),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = { onRespondJoinRequest(reqKey, true) },
                                                modifier = Modifier.testTag("approve_req_$reqKey")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Approve", tint = FameEmerald)
                                            }
                                            IconButton(
                                                onClick = { onRespondJoinRequest(reqKey, false) },
                                                modifier = Modifier.testTag("decline_req_$reqKey")
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Decline", tint = FameRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 6: LEAGUE & COMMUNITY WARS
                    6 -> {
                        item(key = "detail_challenges") {
                            CommunityChallengesPanel(
                                community = community,
                                posts = visiblePosts,
                                campaigns = communityCampaigns,
                                globalRank = globalRank,
                                categoryRank = categoryRank,
                                isOwner = isOwner,
                                onClaimReward = onClaimReward
                            )
                        }
                        item(key = "detail_league_compare") {
                            GlobalCommunityLeaguePanel(
                                communities = communityPool,
                                profile = profile,
                                onOpenCommunity = onOpenCommunity,
                                initialCategory = community.category,
                                showSearchAndCategory = false,
                                maxRows = 15
                            )
                        }
                    }

                    // TAB 7: INSIGHTS, RULES & OWNER MANAGEMENT
                    else -> {
                        item(key = "detail_analytics") {
                            CommunityAnalyticsDashboard(
                                community = community,
                                posts = visiblePosts,
                                campaigns = communityCampaigns,
                                globalRank = globalRank
                            )
                        }
                        item(key = "about_desc") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("About ${community.name}", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                                    Text(community.description, style = MaterialTheme.typography.bodyMedium)
                                    Text("Rules", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    community.rulesList.forEachIndexed { idx, rule ->
                                        Text("${idx + 1}. $rule", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        item(key = "about_share_manage") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Bio Link, Share & Management", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(communityShareUrl)) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Copy Link") }
                                        Button(
                                            onClick = { onSetBioCommunity(if (isBioLinked) null else community) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isBioLinked) "Remove Bio" else "Add to Bio") }
                                    }
                                    if (isOwner) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { showEditDialog = true }, modifier = Modifier.weight(1f)) {
                                                Text("Edit Info")
                                            }
                                            OutlinedButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.weight(1f)) {
                                                Text("Delete", color = FameRose)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        CommunityPostComposerDialog(
            initialType = composerInitialType,
            availableChannels = community.effectiveChannels,
            onDismiss = { showComposer = false },
            onPublish = { type, text, media, pollQ, pollOpts, evTitle, evDate, pollHours, channelName, evType, evDurMin, evCoins, evRules, multiChoice ->
                onPublishPost50(type, text, media, pollQ, pollOpts, evTitle, evDate, pollHours, channelName, evType, evDurMin, evCoins, evRules, multiChoice)
                showComposer = false
            }
        )
    }

    if (showPromoteSheet) {
        CommunityPromotionDashboardSheet(
            community = community,
            profile = profile,
            campaigns = promotions,
            onDismiss = { showPromoteSheet = false },
            onShareCommunity = onShareCommunity,
            onLaunchCommunityAd = onLaunchCommunityAd
        )
    }

    if (commentTargetPostId != null) {
        val targetId = commentTargetPostId!!
        AlertDialog(
            onDismissRequest = { commentTargetPostId = null },
            title = { Text("Add Community Reply") },
            text = {
                OutlinedTextField(
                    value = commentInput,
                    onValueChange = { commentInput = it },
                    placeholder = { Text("Share constructive feedback...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            onAddComment(targetId, commentInput)
                            commentInput = ""
                            commentTargetPostId = null
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reply")
                }
            },
            dismissButton = { TextButton(onClick = { commentTargetPostId = null }) { Text("Cancel") } }
        )
    }

    if (showEditDialog) {
        var editName by remember(community.id) { mutableStateOf(community.name) }
        var editDesc by remember(community.id) { mutableStateOf(community.description) }
        var editRules by remember(community.id) { mutableStateOf(community.rulesList.joinToString("\n")) }
        var editPriv by remember(community.id) { mutableStateOf(community.isPrivate) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Community", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Community Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editRules, onValueChange = { editRules = it }, label = { Text("Rules (one per line)") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Private Community")
                        Switch(checked = editPriv, onCheckedChange = { editPriv = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.trim().length >= 3) {
                        onUpdateCommunity(community.id, editName, editDesc, editRules, editPriv)
                        showEditDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Community?", fontWeight = FontWeight.Bold) },
            text = { Text("This permanently removes \"${community.name}\" and its posts. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCommunity(community.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FameRose)
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun OwnerQuickPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun JoinPromptBanner(community: Community, isPending: Boolean, onToggleJoin: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isPending) "Your request to join ${community.name} is awaiting owner approval."
                else "Join ${community.name} to vote in polls, reply to posts, and track community events.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = onToggleJoin) {
                Text(if (isPending) "Cancel" else if (community.isPrivate) "Request" else "Join")
            }
        }
    }
}

@Composable
private fun PrivateCommunityNoticeCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text("Private Community Content", fontWeight = FontWeight.Bold)
                Text(
                    "Request membership above. Once approved by the owner, posts and polls unlock automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    currentUserId: String,
    isModerator: Boolean,
    onToggleLike: () -> Unit,
    onOpenComment: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onReportOrHide: (Boolean) -> Unit
) {
    val isLiked = currentUserId in post.likedByUserIds
    val hasVoted = currentUserId in post.votedUserIds || currentUserId in post.userVoteChoices
    val chosenIdx = post.userVoteChoices[currentUserId]
    val isClosed = post.isPollClosed()
    val effectiveVotes = post.effectivePollVotes()
    val totalVotes = effectiveVotes.sum().coerceAtLeast(1L)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MediaArtwork(mediaKey = post.authorAvatar, contentDescription = post.authorName, modifier = Modifier.size(36.dp).clip(CircleShape))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(post.authorName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            if (post.isAiSimulated) {
                                Surface(shape = RoundedCornerShape(6.dp), color = FameAmber.copy(alpha = 0.18f)) {
                                    Text("AI", style = MaterialTheme.typography.labelSmall, color = FameAmber, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                            }
                        }
                        Text(
                            "@${post.authorHandle} • #${post.channelName.ifBlank { "General" }} • ${post.postType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { onReportOrHide(isModerator) }) {
                    Icon(Icons.Default.Flag, contentDescription = if (isModerator) "Hide post" else "Report post", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            if (post.postType == "EVENT" && post.eventTitle.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = FameGold.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = FameGold)
                        Column {
                            Text(post.eventTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${post.eventDateLabel.ifBlank { "Community Event" }} • ${formatCompactCount(post.eventParticipantCount.coerceAtLeast(1L))} joined (Sim)",
                                style = MaterialTheme.typography.labelSmall,
                                color = FameGold
                            )
                        }
                    }
                }
            }

            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyMedium)
            }

            if (post.mediaKey.isNotBlank()) {
                MediaArtwork(mediaKey = post.mediaKey, contentDescription = post.text, modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp)))
            }

            if (post.postType == "POLL" && post.pollOptions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(post.pollQuestion.ifBlank { "Community Poll" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (isClosed) {
                            Surface(shape = RoundedCornerShape(6.dp), color = FameRose.copy(alpha = 0.2f)) {
                                Text("Closed", style = MaterialTheme.typography.labelSmall, color = FameRose, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        } else if (hasVoted && !post.allowMultipleChoice) {
                            Surface(shape = RoundedCornerShape(6.dp), color = FameEmerald.copy(alpha = 0.2f)) {
                                Text("Voted ✓", style = MaterialTheme.typography.labelSmall, color = FameEmerald, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        } else if (post.allowMultipleChoice) {
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                Text("Multi-choice", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    post.pollOptions.forEachIndexed { idx, opt ->
                        val votes = effectiveVotes.getOrElse(idx) { 0L }
                        val fraction = if (effectiveVotes.sum() > 0L) (votes.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f) else 0f
                        val pct = (fraction * 100f).toInt()
                        val multiKey = "${currentUserId}_$idx"
                        val isChosen = if (post.allowMultipleChoice) multiKey in post.votedUserIds else chosenIdx == idx
                        val canTapOption = !isClosed && (if (post.allowMultipleChoice) !isChosen else !hasVoted)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = if (isChosen) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canTapOption) { onVotePoll(idx) }
                                .testTag("poll_option_${post.id}_$idx")
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isChosen) "✓ $opt" else opt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("$pct% (${formatCompactCount(votes)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                com.example.ui.motion.AnimatedPollResultBar(
                                    fraction = fraction,
                                    isSelected = isChosen
                                )
                            }
                        }
                    }
                    Text(
                        text = "${formatCompactCount(effectiveVotes.sum())} total votes" +
                            (if (post.pollDurationHours > 0L && !isClosed) " • ${post.pollDurationHours}h poll" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (post.reactionCounts.isNotEmpty()) {
                val topReactions = post.reactionCounts.entries.filter { it.value > 0L }.sortedByDescending { it.value }.take(4)
                if (topReactions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        topReactions.forEach { (key, count) ->
                            val emoji = when (key.uppercase()) {
                                "FIRE" -> "🔥"
                                "CLAP" -> "👏"
                                "LAUGH" -> "😂"
                                "IDEA" -> "💡"
                                else -> "❤️"
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "$emoji ${formatCompactCount(count)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (post.comments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    post.comments.take(4).forEach { entry ->
                        val displayComment = if ("|" in entry) {
                            val parts = entry.split("|", limit = 2)
                            "@${parts.getOrNull(0).orEmpty()}: ${parts.getOrNull(1).orEmpty()}"
                        } else entry
                        Text(displayComment, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onToggleLike).padding(vertical = 4.dp)
                ) {
                    Icon(if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Like", tint = if (isLiked) FameRose else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(formatCompactCount(post.effectiveLikesCount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onOpenComment).padding(vertical = 4.dp)
                ) {
                    Icon(Icons.Default.ModeComment, contentDescription = "Reply", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(formatCompactCount(post.effectiveTotalCommentsCount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                if (post.sharesCount > 0L) {
                    Text(
                        text = "${formatCompactCount(post.sharesCount)} shares",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (post.reachCount > 0L) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${formatCompactCount(post.reachCount)} reach",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateCommunityDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, Boolean, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Gaming") }
    var coverPreset by remember { mutableStateOf("preset_gaming") }
    var isPrivate by remember { mutableStateOf(false) }
    var rulesText by remember { mutableStateOf("Be respectful to all creators\nNo spam or off-topic self-promo") }

    val categoriesList = listOf("Gaming", "Movies", "Music", "Technology", "Fashion", "Fitness", "Entertainment", "Sports", "Memes", "Lifestyle", "Photography", "Business")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Community", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Community Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categoriesList, key = { it }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                coverPreset = MediaLibraryCatalog.byCategory(cat).firstOrNull()?.key ?: coverPreset
                            },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isPrivate) "Private Community (Approval)" else "Public Community", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { Text("Community Rules (one per line)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 3) {
                        onCreate(
                            name.trim(),
                            description.trim().ifBlank { "Creator club for $category enthusiasts." },
                            category,
                            coverPreset,
                            isPrivate,
                            rulesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    }
                },
                enabled = name.trim().length >= 3
            ) { Text("Create", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CommunityPostComposerDialog(
    initialType: String = "POST",
    availableChannels: List<String> = Community.DEFAULT_COMMUNITY_CHANNELS,
    onDismiss: () -> Unit,
    onPublish: (
        postType: String,
        text: String,
        mediaKey: String,
        pollQuestion: String,
        pollOptions: List<String>,
        eventTitle: String,
        eventDateLabel: String,
        pollDurationHours: Long,
        channelName: String,
        eventType: String,
        eventDurationMinutes: Long,
        eventRewardCoins: Long,
        eventRules: String,
        allowMultipleChoice: Boolean
    ) -> Unit
) {
    var postType by remember { mutableStateOf(initialType) }
    var selectedChannel by remember { mutableStateOf(availableChannels.firstOrNull() ?: "General") }
    var text by remember { mutableStateOf("") }
    var selectedMedia by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    val pollOptions = remember { mutableStateListOf("", "") }
    var pollDurationHours by remember { mutableLongStateOf(24L) }
    var allowMultipleChoice by remember { mutableStateOf(false) }
    var eventTitle by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("Live Now • 60 mins") }
    var eventType by remember { mutableStateOf("Q_AND_A") }
    var eventDurationMin by remember { mutableLongStateOf(60L) }
    var eventRewardCoins by remember { mutableLongStateOf(120L) }
    var eventRules by remember { mutableStateOf("Be constructive and share your best take!") }

    val eventTypes = listOf(
        "Q_AND_A" to "Q&A Session",
        "CHALLENGE" to "Challenge",
        "POLL_BATTLE" to "Poll Battle",
        "TOURNAMENT" to "Tournament",
        "AMA" to "Creator AMA",
        "LIVE_STREAM" to "Live Stream",
        "CONTEST" to "Contest",
        "WEEKEND_SPECIAL" to "Weekend Special"
    )

    val validOptions = pollOptions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val canPublish = when (postType) {
        "POLL" -> pollQuestion.trim().length >= 3 && validOptions.size >= 2
        "EVENT" -> eventTitle.trim().length >= 3 || text.trim().length >= 3
        else -> text.isNotBlank() || selectedMedia.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create in Community", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("POST", "POLL", "ANNOUNCEMENT", "EVENT"), key = { it }) { type ->
                        FilterChip(selected = postType == type, onClick = { postType = type }, label = { Text(type) })
                    }
                }
                Text("Topic Channel", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableChannels, key = { "ch_$it" }) { ch ->
                        FilterChip(selected = selectedChannel == ch, onClick = { selectedChannel = ch }, label = { Text("#$ch") })
                    }
                }
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text(if (postType == "POLL") "Context (optional)" else "Message") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                if (postType == "POST") {
                    Text("Optional Cover Artwork", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MediaLibraryCatalog.ASSETS.take(8), key = { it.key }) { asset ->
                            val picked = selectedMedia == asset.key
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(if (picked) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                    .clickable { selectedMedia = if (picked) "" else asset.key }
                            ) {
                                MediaArtwork(mediaKey = asset.key, contentDescription = asset.key, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
                if (postType == "POLL") {
                    OutlinedTextField(value = pollQuestion, onValueChange = { pollQuestion = it }, label = { Text("Poll Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    pollOptions.forEachIndexed { idx, value ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { pollOptions[idx] = it },
                                label = { Text("Option ${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (pollOptions.size > 2) {
                                IconButton(onClick = { pollOptions.removeAt(idx) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove option")
                                }
                            }
                        }
                    }
                    if (pollOptions.size < 6) {
                        TextButton(onClick = { pollOptions.add("") }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Option (${pollOptions.size}/6)")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow Multiple Choices", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowMultipleChoice, onCheckedChange = { allowMultipleChoice = it })
                    }
                    Text("Closing Time", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0L to "No Limit", 6L to "6h", 24L to "24h", 72L to "3d", 168L to "7d").forEach { (hrs, lbl) ->
                            item(key = "dur_$hrs") {
                                FilterChip(
                                    selected = pollDurationHours == hrs,
                                    onClick = { pollDurationHours = hrs },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
                if (postType == "EVENT") {
                    OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Event Type", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(eventTypes, key = { it.first }) { (id, lbl) ->
                            FilterChip(selected = eventType == id, onClick = { eventType = id }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Schedule Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Duration & Completion Reward", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30L to "30m • 80c", 60L to "60m • 120c", 120L to "2h • 180c", 240L to "4h • 250c").forEach { (mins, lbl) ->
                            item(key = "evdur_$mins") {
                                FilterChip(
                                    selected = eventDurationMin == mins,
                                    onClick = {
                                        eventDurationMin = mins
                                        eventRewardCoins = when (mins) {
                                            30L -> 80L
                                            60L -> 120L
                                            120L -> 180L
                                            else -> 250L
                                        }
                                    },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = eventRules, onValueChange = { eventRules = it }, label = { Text("Event Rules") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        postType,
                        text,
                        selectedMedia,
                        pollQuestion,
                        validOptions,
                        eventTitle,
                        eventDate,
                        pollDurationHours,
                        selectedChannel,
                        eventType,
                        eventDurationMin,
                        eventRewardCoins,
                        eventRules,
                        allowMultipleChoice
                    )
                },
                enabled = canPublish
            ) { Text("Publish", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
