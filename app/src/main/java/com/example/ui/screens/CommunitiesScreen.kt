package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.MediaLibraryCatalog
import com.example.model.Community
import com.example.model.CommunityPost
import com.example.model.PlayerProfile
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.FameAmber
import com.example.ui.theme.FameEmerald
import com.example.ui.theme.FameGold
import com.example.ui.theme.FameRose

/**
 * Phase 9: Complete Communities Discovery Hub & Creator Community Builder.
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
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("FOR_YOU") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val categories = remember(communities) {
        listOf("All") + communities.map { it.category }.distinct().sorted()
    }

    val followedHandles = remember(profile.followingIds) {
        CelebrityCatalog.DIRECTORY
            .filter { it.id in profile.followingIds }
            .map { it.handle }
            .toSet()
    }
    val rankedAll = remember(communities, profile, followedHandles, searchQuery) {
        CommunityDiscoveryEngine.rankCommunities(
            communities = communities,
            profile = profile,
            followedHandles = followedHandles,
            searchQuery = searchQuery
        )
    }
    val joinedCount = remember(communities, profile) {
        communities.count { CommunityDiscoveryEngine.isProfileMember(it, profile) }
    }
    val filtered = remember(rankedAll, selectedFilter, selectedCategory, profile) {
        rankedAll.filter { item ->
            val c = item.community
            val matchesCat = selectedCategory == "All" || c.category.equals(selectedCategory, ignoreCase = true)
            val isJoined = CommunityDiscoveryEngine.isProfileMember(c, profile)
            val matchesTab = when (selectedFilter) {
                "JOINED" -> isJoined
                "TRENDING" -> c.memberCount >= 500L || c.isTrending
                else -> true
            }
            matchesCat && matchesTab
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Communities", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("communities_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = FameAmber,
                contentColor = Color.Black,
                modifier = Modifier.testTag("create_community_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Community")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search creator clubs, topics, cities...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("communities_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        "FOR_YOU" to "Recommended",
                        "TRENDING" to "Trending",
                        "JOINED" to "Joined ($joinedCount)"
                    )
                    items(tabs) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FameAmber.copy(alpha = 0.2f),
                                selectedLabelColor = FameAmber
                            )
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = FameAmber, modifier = Modifier.size(36.dp))
                            Text("No communities matched your filter", fontWeight = FontWeight.Bold)
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black)
                            ) {
                                Text("Create Your Own Community")
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.community.id }) { ranked ->
                    val community = ranked.community
                    val isJoined = CommunityDiscoveryEngine.isProfileMember(community, profile)
                    CommunityCard(
                        community = community,
                        isJoined = isJoined,
                        onOpen = { onOpenCommunity(community.id) },
                        onToggleJoin = { onToggleJoin(community) }
                    )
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
private fun CommunityCard(
    community: Community,
    isJoined: Boolean,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("community_card_${community.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                MediaArtwork(mediaKey = community.coverPreset, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.Black.copy(alpha = 0.65f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (community.isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                if (community.isPrivate) "Private" else "Public",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = FameAmber) {
                        Text(
                            community.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        community.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        "${formatCompactCount(community.memberCount)} members • Hosted by ${community.ownerName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    community.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                if (isJoined) {
                    OutlinedButton(
                        onClick = onToggleJoin,
                        modifier = Modifier.testTag("community_join_btn_${community.id}")
                    ) {
                        Text("Joined")
                    }
                } else {
                    Button(
                        onClick = onToggleJoin,
                        colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black),
                        modifier = Modifier.testTag("community_join_btn_${community.id}")
                    ) {
                        Text("Join", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Full Community Detail Screen: Feed, Polls, Announcements, Events, Likes, Comments,
 * Roles (Owner/Admin/Moderator/Member), Moderation Report/Hide, and transparent AI Member disclosure.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDetailScreen(
    community: Community,
    posts: List<CommunityPost>,
    profile: PlayerProfile,
    onBack: () -> Unit,
    onToggleJoin: () -> Unit,
    onPublishPost: (
        postType: String,
        text: String,
        mediaKey: String,
        pollQuestion: String,
        pollOptions: List<String>,
        eventTitle: String,
        eventDateLabel: String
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
    onLaunchCommunityAd: (Community, com.example.model.PromotionPlan) -> Unit = { _, _ -> }
) {
    val isOwner = community.ownerUserId == profile.userId
    val isJoined = community.id in profile.joinedCommunityIds || profile.userId in community.memberIds
    val isModerator = isOwner ||
        profile.userId in community.adminIds ||
        profile.userId in community.moderatorIds

    var selectedTab by remember { mutableIntStateOf(0) }
    var showComposer by remember { mutableStateOf(false) }
    var showPromoteSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var commentTargetPostId by remember { mutableStateOf<String?>(null) }
    var commentInput by remember { mutableStateOf("") }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val communityShareUrl = "https://famegram.evokinstudios.app/community/${community.id}"
    val isBioLinked = profile.bioCommunityId == community.id

    val displayedPosts = remember(posts, selectedTab) {
        val visible = posts.filterNot { it.isHidden }
        when (selectedTab) {
            1 -> visible.filter { it.postType in listOf("POLL", "EVENT", "ANNOUNCEMENT") }
            else -> visible
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(community.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${formatCompactCount(community.memberCount)} members • ${community.category}",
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
                    if (isOwner) {
                        TextButton(onClick = { showPromoteSheet = true }, modifier = Modifier.testTag("community_promote_btn")) {
                            Text("Promote", color = FameGold, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = onToggleJoin, modifier = Modifier.testTag("community_detail_join_btn")) {
                        Text(
                            if (isJoined) "Joined" else "Join",
                            color = if (isJoined) FameEmerald else FameAmber,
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
                    onClick = { showComposer = true },
                    containerColor = FameAmber,
                    contentColor = Color.Black,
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
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = FameAmber
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Feed") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Polls & Events") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Rules & Roles") })
            }

            if (selectedTab == 2) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("About ${community.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(community.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Visibility: ${if (community.isPrivate) "Private (Invite/Approval)" else "Public"} • AI-Assisted Community Discussion Enabled (clearly labeled)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FameAmber
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = FameAmber)
                                    Text("Community Roles & Moderation", fontWeight = FontWeight.Bold)
                                }
                                Text("• Owner: ${community.ownerName}", style = MaterialTheme.typography.bodySmall)
                                Text("• Admins: ${community.adminIds.size.coerceAtLeast(1)} active", style = MaterialTheme.typography.bodySmall)
                                Text("• Moderators: ${community.moderatorIds.size} active", style = MaterialTheme.typography.bodySmall)
                                Text("• Your Role: ${when {
                                    community.ownerUserId == profile.userId -> "Owner"
                                    profile.userId in community.adminIds -> "Admin"
                                    profile.userId in community.moderatorIds -> "Moderator"
                                    isJoined -> "Member"
                                    else -> "Visitor (Join to participate)"
                                }}", style = MaterialTheme.typography.labelMedium, color = FameEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Community Rules", fontWeight = FontWeight.Bold)
                                community.rulesList.forEachIndexed { idx, rule ->
                                    Text("${idx + 1}. $rule", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Promote, Bio Link & Share", fontWeight = FontWeight.Bold)
                                Text(
                                    text = communityShareUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FameAmber
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(communityShareUrl))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Copy Link")
                                    }
                                    Button(
                                        onClick = { onSetBioCommunity(if (isBioLinked) null else community) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isBioLinked) FameEmerald else FameAmber
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (isBioLinked) "In Bio ✓" else "Add to Bio",
                                            color = Color.Black,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onShareCommunity(community, "STORY") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Story") }
                                    OutlinedButton(
                                        onClick = { onShareCommunity(community, "POST") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Post") }
                                    OutlinedButton(
                                        onClick = { onShareCommunity(community, "REEL") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reel") }
                                    OutlinedButton(
                                        onClick = onOpenPromotions,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Ads") }
                                }
                                if (community.ownerUserId == profile.userId) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { showEditDialog = true },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Edit Info") }
                                        OutlinedButton(
                                            onClick = { showDeleteConfirm = true },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Delete", color = FameRose) }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isJoined) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = FameAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Join ${community.name} to post, vote in polls, and RSVP to events.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = onToggleJoin,
                                        colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black)
                                    ) { Text("Join") }
                                }
                            }
                        }
                    }
                    items(displayedPosts, key = { it.id }) { post ->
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
        }
    }

    if (showComposer) {
        CommunityPostComposerDialog(
            onDismiss = { showComposer = false },
            onPublish = { type, text, media, pollQ, pollOpts, evTitle, evDate ->
                onPublishPost(type, text, media, pollQ, pollOpts, evTitle, evDate)
                showComposer = false
            }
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
            dismissButton = {
                TextButton(onClick = { commentTargetPostId = null }) { Text("Cancel") }
            }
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
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Community Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editRules,
                        onValueChange = { editRules = it },
                        label = { Text("Rules (one per line)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPromoteSheet) {
        var selectedPlan by remember { mutableStateOf(com.example.model.PromotionPlan.SMALL) }
        ModalBottomSheet(onDismissRequest = { showPromoteSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Promote ${community.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Choose how you want to grow members with an interactive JOIN COMMUNITY button:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        showPromoteSheet = false
                        onShareCommunity(community, "STORY")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("1. Promote via Story (Interactive CTA)") }
                Button(
                    onClick = {
                        showPromoteSheet = false
                        onShareCommunity(community, "POST")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("2. Promote via Feed Post (CTA Card)") }
                Button(
                    onClick = {
                        showPromoteSheet = false
                        onShareCommunity(community, "REEL")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("3. Promote via Reel (Discovery CTA)") }
                HorizontalDivider()
                Text("4. Run FameGram Ad Campaign", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.model.PromotionPlan.entries.forEach { plan ->
                        FilterChip(
                            selected = selectedPlan == plan,
                            onClick = { selectedPlan = plan },
                            label = { Text("${plan.title} (${plan.defaultCoinCost}c)") }
                        )
                    }
                }
                Button(
                    onClick = {
                        showPromoteSheet = false
                        onLaunchCommunityAd(community, selectedPlan)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FameAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Launch Ad (${selectedPlan.defaultCoinCost} Coins • ${selectedPlan.durationHours}h)",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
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
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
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
    val hasVoted = currentUserId in post.votedUserIds
    val totalVotes = post.pollVotes.sum().coerceAtLeast(1L)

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
                    MediaArtwork(
                        mediaKey = post.authorAvatar,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(post.authorName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            if (post.isAiSimulated) {
                                Surface(shape = RoundedCornerShape(6.dp), color = FameAmber.copy(alpha = 0.18f)) {
                                    Text(
                                        "AI Member",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FameAmber,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            "@${post.authorHandle} • ${post.postType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { onReportOrHide(isModerator) }) {
                    Icon(
                        Icons.Default.Flag,
                        contentDescription = if (isModerator) "Hide post" else "Report post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (post.postType == "ANNOUNCEMENT") {
                Surface(shape = RoundedCornerShape(10.dp), color = FameAmber.copy(alpha = 0.16f)) {
                    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = FameAmber, modifier = Modifier.size(16.dp))
                        Text("Pinned Community Announcement", style = MaterialTheme.typography.labelSmall, color = FameAmber, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (post.postType == "EVENT" && post.eventTitle.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = FameGold.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = FameGold)
                        Column {
                            Text(post.eventTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(post.eventDateLabel.ifBlank { "Upcoming Community Event" }, style = MaterialTheme.typography.labelSmall, color = FameGold)
                        }
                    }
                }
            }

            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyMedium)
            }

            if (post.mediaKey.isNotBlank()) {
                MediaArtwork(
                    mediaKey = post.mediaKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            if (post.postType == "POLL" && post.pollOptions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (post.pollQuestion.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Poll, contentDescription = null, tint = FameAmber, modifier = Modifier.size(16.dp))
                            Text(post.pollQuestion, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    post.pollOptions.forEachIndexed { idx, opt ->
                        val votes = post.pollVotes.getOrElse(idx) { 0L }
                        val pct = ((votes.toFloat() / totalVotes.toFloat()) * 100f).toInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !hasVoted) { onVotePoll(idx) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("$pct% ($votes)", style = MaterialTheme.typography.labelSmall, color = FameAmber)
                                }
                                LinearProgressIndicator(
                                    progress = { (votes.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = FameAmber
                                )
                            }
                        }
                    }
                }
            }

            if (post.comments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    post.comments.take(3).forEach { entry ->
                        val displayComment = if ("|" in entry) {
                            val parts = entry.split("|", limit = 2)
                            "@${parts.getOrNull(0).orEmpty()}: ${parts.getOrNull(1).orEmpty()}"
                        } else {
                            entry
                        }
                        Text(
                            displayComment,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    modifier = Modifier.clickable(onClick = onToggleLike)
                ) {
                    Icon(
                        if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) FameRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("${post.likesCount}", style = MaterialTheme.typography.labelMedium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onOpenComment)
                ) {
                    Icon(
                        Icons.Default.ModeComment,
                        contentDescription = "Reply",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("${post.commentsCount}", style = MaterialTheme.typography.labelMedium)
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
    var category by remember { mutableStateOf("Photography") }
    var coverPreset by remember { mutableStateOf("preset_nature_sunset") }
    var isPrivate by remember { mutableStateOf(false) }
    var rulesText by remember { mutableStateOf("Be respectful to all creators\nNo spam or off-topic self-promo") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Community", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Community Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MediaLibraryCatalog.CATEGORIES.take(8)) { cat ->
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isPrivate) "Private Community" else "Public Community", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { rulesText = it },
                    label = { Text("Community Rules (one per line)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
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
                enabled = name.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black)
            ) { Text("Create", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CommunityPostComposerDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String, List<String>, String, String) -> Unit
) {
    var postType by remember { mutableStateOf("POST") }
    var text by remember { mutableStateOf("") }
    var selectedMedia by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOption1 by remember { mutableStateOf("") }
    var pollOption2 by remember { mutableStateOf("") }
    var eventTitle by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("This Weekend • 7:00 PM") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post to Community", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("POST", "POLL", "ANNOUNCEMENT", "EVENT")) { type ->
                        FilterChip(
                            selected = postType == type,
                            onClick = { postType = type },
                            label = { Text(type) }
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Message") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (postType == "POST") {
                    Text("Optional Cover Artwork", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MediaLibraryCatalog.ASSETS.take(8)) { asset ->
                            val picked = selectedMedia == asset.key
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(if (picked) 2.dp else 0.dp, FameAmber, RoundedCornerShape(10.dp))
                                    .clickable { selectedMedia = if (picked) "" else asset.key }
                            ) {
                                MediaArtwork(mediaKey = asset.key, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
                if (postType == "POLL") {
                    OutlinedTextField(value = pollQuestion, onValueChange = { pollQuestion = it }, label = { Text("Poll Question") }, singleLine = true)
                    OutlinedTextField(value = pollOption1, onValueChange = { pollOption1 = it }, label = { Text("Option 1") }, singleLine = true)
                    OutlinedTextField(value = pollOption2, onValueChange = { pollOption2 = it }, label = { Text("Option 2") }, singleLine = true)
                }
                if (postType == "EVENT") {
                    OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Event Title") }, singleLine = true)
                    OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Date & Time") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(pollOption1.trim(), pollOption2.trim()).filter { it.isNotEmpty() }
                    onPublish(postType, text, selectedMedia, pollQuestion, opts, eventTitle, eventDate)
                },
                enabled = text.isNotBlank() || pollQuestion.isNotBlank() || eventTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = FameAmber, contentColor = Color.Black)
            ) { Text("Publish", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
