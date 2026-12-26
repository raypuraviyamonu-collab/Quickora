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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ToolCatalog
import com.example.domain.model.QuickoraUiState
import com.example.domain.model.ToolCategoryId
import com.example.ui.components.QuickoraTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.ToolListCard

@Composable
fun CategoryDetailScreen(
    categoryId: ToolCategoryId,
    uiState: QuickoraUiState,
    onBack: () -> Unit,
    onToolClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val category = ToolCatalog.getCategory(categoryId)
    val tools = ToolCatalog.getToolsForCategory(categoryId)

    Scaffold(
        topBar = {
            QuickoraTopBar(
                title = category.title,
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("category_detail_${categoryId.routeKey}"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = category.accentColor.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, category.accentColor.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(category.accentColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = category.accentColor,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val readyCount = com.example.ui.navigation.ToolRouter.readyCountForCategory(categoryId)
                                StatusPill(
                                    text = "${tools.size} tools",
                                    containerColor = category.accentColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                )
                                StatusPill(
                                    text = if (readyCount > 0) "$readyCount ready offline" else "Setup required",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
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

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
