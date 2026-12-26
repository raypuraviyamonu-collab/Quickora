package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.ToolCatalog
import com.example.domain.model.QuickoraUiState
import com.example.domain.model.ToolCategoryId
import com.example.ui.components.QuickoraTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.ToolListCard

@Composable
fun AllToolsScreen(
    uiState: QuickoraUiState,
    onToolClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSearchClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<ToolCategoryId?>(null) }

    val visibleCategories = remember(selectedCategory) {
        if (selectedCategory == null) {
            ToolCatalog.categories
        } else {
            ToolCatalog.categories.filter { it.id == selectedCategory }
        }
    }
    val totalReady = remember { com.example.ui.navigation.ToolRouter.totalReadyCount() }

    Scaffold(
        topBar = {
            QuickoraTopBar(
                title = stringResource(R.string.nav_all_tools),
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.testTag("all_tools_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("all_tools_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "$totalReady ready offline • ${ToolCatalog.allTools.size} total across ${ToolCatalog.categories.size} suites",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.search_filter_all)) },
                        modifier = Modifier.testTag("filter_chip_all"),
                    )
                }
                items(ToolCatalog.categories, key = { it.id.routeKey }) { category ->
                    FilterChip(
                        selected = selectedCategory == category.id,
                        onClick = {
                            selectedCategory = if (selectedCategory == category.id) null else category.id
                        },
                        label = { Text(category.shortTitle) },
                        modifier = Modifier.testTag("filter_chip_${category.id.routeKey}"),
                    )
                }
            }
        }

        visibleCategories.forEach { category ->
            val tools = ToolCatalog.getToolsForCategory(category.id)
            val readyInCat = com.example.ui.navigation.ToolRouter.readyCountForCategory(category.id)
            item(key = "header_${category.id.routeKey}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        text = if (readyInCat > 0) "$readyInCat/${tools.size} ready" else "${tools.size} • Setup",
                        containerColor = category.accentColor.copy(alpha = 0.14f),
                        contentColor = category.accentColor,
                    )
                }
            }
            items(tools, key = { it.id }) { tool ->
                ToolListCard(
                    tool = tool,
                    isFavorite = tool.id in uiState.favoriteToolIds,
                    onClick = { onToolClick(tool.id) },
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
