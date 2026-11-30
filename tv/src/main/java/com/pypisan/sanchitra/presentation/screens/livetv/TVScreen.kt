package com.pypisan.sanchitra.presentation.screens.livetv

//Entry Point for TV TAB

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pypisan.sanchitra.data.entities.Channel
import com.pypisan.sanchitra.presentation.common.EmptyStateView
import com.pypisan.sanchitra.presentation.common.Loading
import com.pypisan.sanchitra.presentation.screens.common.CommonErrorScreen
import com.pypisan.sanchitra.presentation.screens.dashboard.rememberChildPadding
import com.pypisan.sanchitra.utils.AnalyticsTracker


@Composable
fun TVScreen(
    goToTVPlayer: (id: Int) -> Unit,
    onScroll: (isTopBarVisible: Boolean) -> Unit,
    isTopBarVisible: Boolean,
    tvScreenViewModel: TVScreenViewModel = hiltViewModel(),
) {
    val uiState by tvScreenViewModel.uiState.collectAsStateWithLifecycle()

    when (val s = uiState) {
        is TVScreenUiState.Loading -> {
            Loading(modifier = Modifier.fillMaxSize())
        }

        is TVScreenUiState.Error -> {
            CommonErrorScreen(message = s.message)
        }

        is TVScreenUiState.Ready -> {
            TVCatalog(
                channelCategories = s.categories,
                carouselList = s.carousel,
                goToTVPlayer = goToTVPlayer,
                onScroll = onScroll,
                isTopBarVisible = isTopBarVisible,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun TVCatalog(
    channelCategories: Map<String, List<Channel>>,
    carouselList: List<Channel>,
    goToTVPlayer: (id: Int) -> Unit,
    onScroll: (isTopBarVisible: Boolean) -> Unit,
    isTopBarVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val childPadding = rememberChildPadding()
    val lazyListState = rememberLazyListState()

    val categoryList = remember(channelCategories) {
        channelCategories.entries.toList()
    }

    val shouldShowTopBar by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0
        }
    }

    var focusedSection by rememberSaveable { mutableStateOf("") }
    var lastFocusedChannelId by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(shouldShowTopBar) {
        onScroll(shouldShowTopBar)
    }

    LaunchedEffect("TVScreen") {
        AnalyticsTracker.logScreenView("TVScreen")
    }

    LaunchedEffect(isTopBarVisible) {
        if (isTopBarVisible) {
            lazyListState.animateScrollToItem(0)
        }
    }

    val isAllEmpty = carouselList.isEmpty() && categoryList.isEmpty()

    if (isAllEmpty) {
        EmptyStateView(
            modifier = modifier,
            isFocusable = false, // Set to false until you want D-pad focus enabled
            onAddClick = {
                // Navigate to Settings page
            })
    } else {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = childPadding.top, bottom = 104.dp
            ),
            modifier = modifier
                .focusGroup()
                .focusRestorer(),
        ) {

            item(key = "carousel") {
                TVScreenChannelList(
                    channelList = carouselList, goToTVPlayer = goToTVPlayer, onChannelFocused = {
                        focusedSection = "carousel"
                        lastFocusedChannelId = it
                    })
            }

            items(
                items = categoryList, key = { it.key }) { entry ->
                TVRow(
                    title = entry.key,
                    channels = entry.value,
                    modifier = Modifier.padding(top = childPadding.top),
                    goToTVPlayer = goToTVPlayer,
                    onChannelFocused = {
                        focusedSection = entry.key
                        lastFocusedChannelId = it
                    })
            }
        }
    }
}