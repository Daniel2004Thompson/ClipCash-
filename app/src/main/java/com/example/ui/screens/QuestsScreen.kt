package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.QuestItem
import com.example.model.QuestMetric
import com.example.ui.components.CoinBadge
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.InkNavy
import com.example.viewmodel.ClipCashUiState
import com.example.viewmodel.QuestProgressUi

private enum class QuestCategoryTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    SPECIAL("Special")
}

@Composable
fun QuestsScreen(
    uiState: ClipCashUiState,
    onClaimQuest: (QuestItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = uiState.quests.count { it.isClaimed }
    val readyCount = uiState.quests.count { it.isReadyToClaim }
    var selectedTab by rememberSaveable { mutableStateOf(QuestCategoryTab.DAILY) }

    val displayedQuests = remember(uiState.quests, selectedTab) {
        when (selectedTab) {
            QuestCategoryTab.DAILY -> uiState.quests
            QuestCategoryTab.WEEKLY -> uiState.quests.filter {
                it.quest.metric == QuestMetric.GAMES_PLAYED ||
                    (it.quest.metric == QuestMetric.CLIPS_WATCHED && it.quest.targetValue > 1) ||
                    it.quest.metric == QuestMetric.TOTAL_COINS_EARNED
            }
            QuestCategoryTab.SPECIAL -> uiState.quests.filter {
                it.quest.metric == QuestMetric.TOTAL_COINS_EARNED ||
                    it.quest.rewardCoins >= 120
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BonusQuestsBanner(
                completedCount = completedCount,
                totalCount = uiState.quests.size,
                readyCount = readyCount,
                onClick = {
                    val tabs = QuestCategoryTab.entries
                    selectedTab = tabs[(selectedTab.ordinal + 1) % tabs.size]
                }
            )
        }

        item {
            QuestSegmentedTabs(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }

        items(displayedQuests, key = { it.quest.id }) { item ->
            QuestCard(
                item = item,
                onClaim = { onClaimQuest(item.quest) }
            )
        }
    }
}

@Composable
private fun BonusQuestsBanner(
    completedCount: Int,
    totalCount: Int,
    readyCount: Int,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val bannerRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_bonus_quests_banner)
            .size(1080, 360)
            .crossfade(150)
            .build()
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            1.2.dp,
            Brush.horizontalGradient(
                listOf(
                    Color(0xFF39FFAD).copy(alpha = 0.45f),
                    Color(0xFF56B4FF).copy(alpha = 0.55f)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("bonus_quests_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = bannerRequest,
                contentDescription = "Bonus Quests Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            0.70f to Color(0xFF0077FF).copy(alpha = 0.24f),
                            1.0f to Color(0xFF0047E6).copy(alpha = 0.48f)
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.weight(0.36f))

                Row(
                    modifier = Modifier.weight(0.64f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Bonus Quests",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$completedCount of $totalCount claimed · $readyCount ready now",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Switch quest category",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestSegmentedTabs(
    selectedTab: QuestCategoryTab,
    onSelectTab: (QuestCategoryTab) -> Unit
) {
    val tabs = QuestCategoryTab.entries
    Surface(
        shape = CircleShape,
        color = Color(0xFF07132B),
        border = BorderStroke(1.dp, Color(0xFF1D3566)),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .testTag("quests_segmented_tabs")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = tab == selectedTab
                val nextSelected = index < tabs.lastIndex && tabs[index + 1] == selectedTab

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF0A8553), Color(0xFF15C874))
                                        )
                                    )
                                    .border(1.5.dp, Color(0xFF24F38E), CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("quests_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else Color(0xFFBACAE8),
                        maxLines = 1
                    )
                }

                if (index < tabs.lastIndex && !isSelected && !nextSelected) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(18.dp)
                            .background(Color(0xFF1F3666))
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestCard(
    item: QuestProgressUi,
    onClaim: () -> Unit
) {
    val quest = item.quest
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2047), Color(0xFF081533))
                )
            )
            .border(1.dp, Color(0xFF1E3B75), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                QuestIconTile(questId = quest.id)

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = quest.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF3A290D),
                            border = BorderStroke(1.dp, Color(0xFF705018))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CoinBadge(sizeDp = 20)
                                Text(
                                    text = "+${quest.rewardCoins}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFFFDE73),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = quest.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = Color(0xFFB3C5E8),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF13264D))
                    ) {
                        val fraction = item.progressFraction.coerceIn(0f, 1f)
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00C95A), Color(0xFF2EFF94))
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "${item.currentValue}/${quest.targetValue}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFC2D2F0)
                    )
                }

                when {
                    item.isClaimed -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF084B39), Color(0xFF0B6950))
                                    )
                                )
                                .border(1.dp, Color(0xFF17C983), CircleShape)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Claimed",
                                tint = Color(0xFF1EFF94),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Claimed",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    item.isReadyToClaim -> {
                        Button(
                            onClick = onClaim,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CashEmerald,
                                contentColor = InkNavy
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("claim_quest_${quest.id}")
                        ) {
                            Text("Claim", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0C1C3D))
                                .border(1.dp, Color(0xFF213C73), CircleShape)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "In Progress",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFFD5E1FA),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestIconTile(questId: String) {
    val gradientColors = when (questId) {
        "quest_first_checkin" -> listOf(Color(0xFF3982FF), Color(0xFF5D2EFF))
        "quest_watch_1" -> listOf(Color(0xFF2497FF), Color(0xFF1D4DFF))
        "quest_play_1" -> listOf(Color(0xFF26E3FF), Color(0xFF2868FF))
        "quest_watch_3" -> listOf(Color(0xFFFF64B6), Color(0xFFB400E6))
        else -> listOf(Color(0xFFFFDF36), Color(0xFFFF9100))
    }

    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (questId) {
            "quest_first_checkin", "quest_watch_1" -> {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = gradientColors.last(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            "quest_play_1" -> {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            "quest_watch_3" -> {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            else -> {
                // Overlapping twin gold coins with a star emblem matching Gold Collector.
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val backCenter = Offset(size.width * 0.62f, size.height * 0.44f)
                        val frontCenter = Offset(size.width * 0.42f, size.height * 0.54f)
                        val r = size.minDimension * 0.30f

                        drawCircle(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFEC75), Color(0xFFFFA800))),
                            radius = r,
                            center = backCenter
                        )
                        drawCircle(
                            color = Color(0xFFFFF8BD),
                            radius = r,
                            center = backCenter,
                            style = Stroke(width = 2.dp.toPx())
                        )

                        drawCircle(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF08A), Color(0xFFFF9E00))),
                            radius = r * 1.06f,
                            center = frontCenter
                        )
                        drawCircle(
                            color = Color(0xFFFFFBE0),
                            radius = r * 1.06f,
                            center = frontCenter,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(end = 6.dp, top = 3.dp)
                            .size(15.dp)
                    )
                }
            }
        }
    }
}
