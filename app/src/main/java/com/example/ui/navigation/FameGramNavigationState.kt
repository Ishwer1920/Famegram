package com.example.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Preserved UI state models so back-navigation from Community Detail, Conversation,
 * Profile Detail, or sub-screens restores exact tabs, queries, filters, and scroll offsets.
 */
data class HomeFeedPreservedState(
    val selectedSegment: Int = 0,
    val firstVisibleIndex: Int = 0,
    val firstVisibleOffset: Int = 0
)

data class ExplorePreservedState(
    val query: String = "",
    val searchTab: String = "All",
    val selectedCategory: String = "All",
    val visiblePeopleLimit: Int = 12,
    val firstVisibleIndex: Int = 0,
    val firstVisibleOffset: Int = 0
)

data class CommunitiesHubPreservedState(
    val searchInput: String = "",
    val selectedFilter: String = "FOR_YOU",
    val selectedCategory: String = "All",
    val firstVisibleIndex: Int = 0,
    val firstVisibleOffset: Int = 0
)

data class DmInboxPreservedState(
    val roleFilter: String = "All",
    val searchQuery: String = "",
    val firstVisibleIndex: Int = 0,
    val firstVisibleOffset: Int = 0
)

@Stable
class PreservedNavigationStates {
    var homeFeed: HomeFeedPreservedState by mutableStateOf(HomeFeedPreservedState())
    var explore: ExplorePreservedState by mutableStateOf(ExplorePreservedState())
    var communitiesHub: CommunitiesHubPreservedState by mutableStateOf(CommunitiesHubPreservedState())
    var dmInbox: DmInboxPreservedState by mutableStateOf(DmInboxPreservedState())
}
