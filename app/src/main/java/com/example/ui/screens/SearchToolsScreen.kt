package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.ToolCatalog
import com.example.domain.model.QuickoraUiState
import com.example.domain.model.ToolCategoryId
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickoraTopBar
import com.example.ui.components.ToolListCard

private val suggestedKeywords = listOf(
    "PDF", "GST", "EMI", "Compress", "QR", "OCR", "Passport", "JSON", "Password", "Translate", "Summarize"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchToolsScreen(
    uiState: QuickoraUiState,
    onQueryChange: (String) -> Unit,
    onCategoryFilterChange: (ToolCategoryId?) -> Unit,
    onToolClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onBack: () -> Unit,
) {
    val results = remember(uiState.searchQuery, uiState.selectedSearchCategory) {
        ToolCatalog.searchTools(
            query = uiState.searchQuery,
            categoryFilter = uiState.selectedSearchCategory,
        )
    }

    Scaffold(
        topBar = {
            QuickoraTopBar(
                title = stringResource(R.string.cd_search),
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("search_screen"),
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("search_input"),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("search_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedSearchCategory == null,
                        onClick = { onCategoryFilterChange(null) },
                        label = { Text(stringResource(R.string.search_filter_all)) },
                    )
                }
                items(ToolCatalog.categories, key = { it.id.routeKey }) { cat ->
                    FilterChip(
                        selected = uiState.selectedSearchCategory == cat.id,
                        onClick = {
                            onCategoryFilterChange(
                                if (uiState.selectedSearchCategory == cat.id) null else cat.id
                            )
                        },
                        label = { Text(cat.shortTitle) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (uiState.searchQuery.isBlank() && uiState.selectedSearchCategory == null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Popular searches",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                suggestedKeywords.forEach { keyword ->
                                    AssistChip(
                                        onClick = { onQueryChange(keyword) },
                                        label = { Text(keyword) },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                item {
                    Text(
                        text = if (results.size == 1) "1 tool found" else "${results.size} tools found",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (results.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.SearchOff,
                            title = stringResource(R.string.search_empty_title),
                            body = stringResource(R.string.search_empty_body),
                            actionLabel = "Reset search",
                            onActionClick = {
                                onQueryChange("")
                                onCategoryFilterChange(null)
                            },
                        )
                    }
                } else {
                    items(results, key = { it.id }) { tool ->
                        ToolListCard(
                            tool = tool,
                            isFavorite = tool.id in uiState.favoriteToolIds,
                            onClick = { onToolClick(tool.id) },
                            onToggleFavorite = { onToggleFavorite(tool.id) },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
