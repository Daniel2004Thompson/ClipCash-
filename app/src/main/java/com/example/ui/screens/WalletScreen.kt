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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionEntity
import com.example.model.RewardOption
import com.example.model.TransactionType
import com.example.ui.theme.BrightCyanBlue
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CoralRed
import com.example.ui.theme.InkNavy
import com.example.viewmodel.ClipCashUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LedgerFilter(val label: String) {
    ALL("All"),
    EARNED("Earned"),
    REDEEMED("Perks")
}

@Composable
fun WalletScreen(
    uiState: ClipCashUiState,
    onRedeemReward: (RewardOption, String, (String) -> Unit) -> Unit,
    onSyncWallet: () -> Unit,
    onChangeEmail: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedReward by remember { mutableStateOf<RewardOption?>(null) }
    var selectedTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var ledgerFilter by rememberSaveable { mutableStateOf(LedgerFilter.ALL) }

    val filteredTransactions = remember(uiState.transactions, ledgerFilter) {
        when (ledgerFilter) {
            LedgerFilter.ALL -> uiState.transactions
            LedgerFilter.EARNED -> uiState.transactions.filter { it.amountCoins >= 0 }
            LedgerFilter.REDEEMED -> uiState.transactions.filter { it.amountCoins < 0 }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. My Wallet Hero Banner Card (matches reference Wallet screenshot)
        item {
            MyWalletHeroCard(
                uiState = uiState,
                onClick = { showAccountSheet = true }
            )
        }

        // 2. Virtual Coin Shop Header
        item {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Virtual Coin Shop",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White
                )
                Text(
                    text = "Spend earned coins on in-app badges, arcade passes & collector perks.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = Color(0xFF9EB4DC)
                )
            }
        }

        // 3. Virtual Coin Shop Perk Cards
        items(uiState.rewards, key = { it.id }) { reward ->
            RewardCard(
                reward = reward,
                coinBalance = uiState.wallet.coinBalance,
                onRedeemClick = { selectedReward = reward }
            )
        }

        // 4. Activity Ledger Header + Segmented Pill Filters
        item {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Activity Ledger",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LedgerFilter.entries.forEach { filter ->
                        val isSelected = ledgerFilter == filter
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF0A8A55), Color(0xFF15C874))
                                                )
                                            )
                                            .border(1.5.dp, Color(0xFF24F38E), CircleShape)
                                    } else {
                                        Modifier
                                            .background(Color(0xFF071430))
                                            .border(1.dp, Color(0xFF1F396E), CircleShape)
                                    }
                                )
                                .clickable { ledgerFilter = filter }
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                                .testTag("ledger_filter_${filter.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else Color(0xFFB4C6E7),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 5. Activity Ledger Rows
        if (filteredTransactions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0D2047), Color(0xFF081533))
                            )
                        )
                        .border(1.dp, Color(0xFF1D3B75), RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "No activity in this filter yet. Watch clips or complete quests to earn!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF9EB4DC)
                    )
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    onClick = { selectedTransaction = tx }
                )
            }
        }

        // 6. Account & Cloud Sync Card (kept cleanly below ledger so above-the-fold matches Wallet UI)
        item {
            AccountSyncCard(
                uiState = uiState,
                onSyncWallet = onSyncWallet,
                onChangeEmail = onChangeEmail,
                onSignOut = onSignOut
            )
        }
    }

    selectedReward?.let { reward ->
        RedeemDialog(
            reward = reward,
            onDismiss = { selectedReward = null },
            onConfirm = { destination ->
                onRedeemReward(reward, destination) {
                    selectedReward = null
                }
            }
        )
    }

    selectedTransaction?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            onDismiss = { selectedTransaction = null }
        )
    }

    if (showAccountSheet) {
        AccountDetailsDialog(
            uiState = uiState,
            onSyncWallet = {
                onSyncWallet()
                showAccountSheet = false
            },
            onChangeEmail = {
                showAccountSheet = false
                onChangeEmail()
            },
            onSignOut = {
                showAccountSheet = false
                onSignOut()
            },
            onDismiss = { showAccountSheet = false }
        )
    }
}

@Composable
private fun MyWalletHeroCard(
    uiState: ClipCashUiState,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0B9E68),
                        Color(0xFF0B7B9C),
                        Color(0xFF0C4BA8)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFF39FFAD).copy(alpha = 0.50f),
                        Color(0xFF5FA8FF).copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("my_wallet_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Glowing circular wallet emblem
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2BFF9E).copy(alpha = 0.22f))
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF17EB88), Color(0xFF00B865))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = "My Wallet",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Wallet",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your earnings at a glance",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp
                        ),
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Wallet account details",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Frosted stats bar with 4 metrics separated by vertical dividers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF062538).copy(alpha = 0.36f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                    .padding(vertical = 10.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WalletStatItem(
                    label = "Lifetime",
                    value = "${uiState.wallet.totalEarnedCoins}",
                    modifier = Modifier.weight(1.18f),
                    iconContent = { StackedCoinsIcon() }
                )

                HeroStatDivider()

                WalletStatItem(
                    label = "Clips",
                    value = "${uiState.wallet.clipsWatchedCount}",
                    modifier = Modifier.weight(0.92f),
                    iconContent = {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF288CFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )

                HeroStatDivider()

                WalletStatItem(
                    label = "Games",
                    value = "${uiState.wallet.gamesPlayedCount}",
                    modifier = Modifier.weight(0.95f),
                    iconContent = {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF6B53FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                )

                HeroStatDivider()

                WalletStatItem(
                    label = "Streak",
                    value = "${uiState.wallet.streakDays}d",
                    modifier = Modifier.weight(0.92f),
                    iconContent = {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFF8B28),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun HeroStatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(Color.White.copy(alpha = 0.20f))
    )
}

@Composable
private fun WalletStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        iconContent()
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp
                ),
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp
                ),
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StackedCoinsIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val diskW = w * 0.78f
        val diskH = h * 0.24f
        val left = (w - diskW) / 2f

        listOf(0.64f, 0.42f, 0.20f).forEachIndexed { idx, yFrac ->
            val top = h * yFrac
            drawOval(
                color = if (idx == 2) Color(0xFF42FF9D) else Color(0xFF14CC74),
                topLeft = Offset(left, top),
                size = Size(diskW, diskH)
            )
            drawOval(
                color = Color(0xFF0A663C),
                topLeft = Offset(left, top),
                size = Size(diskW, diskH),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun RewardCard(
    reward: RewardOption,
    coinBalance: Int,
    onRedeemClick: () -> Unit
) {
    val canRedeem = coinBalance >= reward.coinCost
    val progress = (coinBalance.toFloat() / reward.coinCost.toFloat()).coerceIn(0f, 1f)
    val isPurpleStyle = reward.id == "perk_arcade_pass" || reward.id == "perk_legend_crown"

    val cardBg = if (isPurpleStyle) {
        Brush.horizontalGradient(listOf(Color(0xFF1A1C55), Color(0xFF0E1740)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF0B2757), Color(0xFF091A3F)))
    }

    val cardBorder = if (isPurpleStyle) {
        Brush.horizontalGradient(
            listOf(Color(0xFF7B4DFF).copy(alpha = 0.65f), Color(0xFF3E359E).copy(alpha = 0.70f))
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xFF1FD4FF).copy(alpha = 0.60f), Color(0xFF2858B8).copy(alpha = 0.70f))
        )
    }

    val tileGradient = when (reward.id) {
        "perk_gold_badge" -> listOf(Color(0xFF2592FF), Color(0xFF1948FF))
        "perk_arcade_pass" -> listOf(Color(0xFF8C4DFF), Color(0xFF561FD9))
        "perk_streak_shield" -> listOf(Color(0xFF19D3A3), Color(0xFF0E7696))
        else -> listOf(Color(0xFFFFB52E), Color(0xFFE56700))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.1.dp, cardBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(tileGradient))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when (reward.id) {
                        "perk_gold_badge" -> Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFFFD84D),
                            modifier = Modifier.size(32.dp)
                        )
                        "perk_arcade_pass" -> Icon(
                            imageVector = Icons.Filled.ConfirmationNumber,
                            contentDescription = null,
                            tint = Color(0xFFFFD84D),
                            modifier = Modifier
                                .size(30.dp)
                                .rotate(-16f)
                        )
                        "perk_streak_shield" -> Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFFFFD84D),
                            modifier = Modifier.size(28.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${reward.brand} • ${reward.coinCost} Coins",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp
                        ),
                        color = Color(0xFFA0B6DE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Button(
                    onClick = onRedeemClick,
                    enabled = canRedeem,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF14E584),
                        contentColor = InkNavy,
                        disabledContainerColor = Color(0xFF0E2046),
                        disabledContentColor = Color(0xFF9FB6E0)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("redeem_${reward.id}")
                ) {
                    if (canRedeem) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = InkNavy,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Unlock",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFF9EB4DC),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (!canRedeem) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = CashEmerald,
                    trackColor = Color(0xFF13264D),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val isPositive = tx.amountCoins >= 0
    val icon = when (tx.type) {
        TransactionType.VIDEO.name -> Icons.Filled.PlayArrow
        TransactionType.GAME.name -> Icons.Filled.SportsEsports
        TransactionType.BONUS.name -> Icons.Filled.LocalFireDepartment
        TransactionType.QUEST.name -> Icons.Filled.Stars
        else -> Icons.Filled.Redeem
    }
    val timeText = remember(tx.createdAt) {
        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(tx.createdAt))
    }

    val accentColor = if (isPositive) Color(0xFF1EFF8C) else CoralRed
    val badgeBg = if (isPositive) Color(0xFF093B36) else Color(0xFF3A1828)
    val badgeBorder = if (isPositive) Color(0xFF19C97E).copy(alpha = 0.55f) else CoralRed.copy(alpha = 0.55f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2047), Color(0xFF081533))
                )
            )
            .border(1.dp, Color(0xFF1D3B75), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${tx.subtitle} · $timeText",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp
                    ),
                    color = Color(0xFF8AA4D6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = if (isPositive) "+${tx.amountCoins}" else "${tx.amountCoins}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )

            Spacer(Modifier.width(6.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF9EB4DC),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AccountSyncCard(
    uiState: ClipCashUiState,
    onSyncWallet: () -> Unit,
    onChangeEmail: () -> Unit,
    onSignOut: () -> Unit
) {
    val session = uiState.auth.session
    val displayTitle = when {
        session != null && session.fullName.isNotBlank() && session.username.isNotBlank() ->
            "${session.fullName} (@${session.username})"
        session != null && session.fullName.isNotBlank() -> session.fullName
        session != null && session.username.isNotBlank() -> "@${session.username}"
        session != null && session.email.isNotBlank() -> session.email
        else -> "ClipCash Member"
    }
    val accountDetails = buildList {
        if (session != null) {
            if (session.nationality.isNotBlank()) add(session.nationality)
            if (session.phoneNumber.isNotBlank()) add(session.phoneNumber)
            if (session.email.isNotBlank() && session.email != displayTitle) add(session.email)
        }
    }.joinToString(" · ")
    val syncLabel = when {
        !uiState.isOnline -> "Network connection is bad — check internet to sync"
        uiState.dbSyncNotice != null -> uiState.dbSyncNotice
        !session?.email.isNullOrBlank() -> "Wallet synced for ${session?.email}"
        else -> "Synced with ClipCash Cloud"
    }
    val syncColor = if (!uiState.isOnline || uiState.dbSyncNotice != null) CoralRed else CashEmerald

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2047), Color(0xFF081533))
                )
            )
            .border(1.dp, Color(0xFF1D3B75), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (accountDetails.isNotBlank()) {
                        Text(
                            text = accountDetails,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9EB4DC),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = syncLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = syncColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onSyncWallet,
                    modifier = Modifier.testTag("sync_wallet_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Sync ClipCash wallet",
                        tint = BrightCyanBlue
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onChangeEmail,
                    modifier = Modifier.testTag("change_email_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = BrightCyanBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Change Email", fontWeight = FontWeight.SemiBold, color = BrightCyanBlue)
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold, color = CoralRed)
                }
            }
        }
    }
}

@Composable
private fun AccountDetailsDialog(
    uiState: ClipCashUiState,
    onSyncWallet: () -> Unit,
    onChangeEmail: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val session = uiState.auth.session
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ClipCash Wallet & Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Available Balance: ${uiState.wallet.coinBalance} Coins",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CashEmerald
                )
                if (!session?.email.isNullOrBlank()) {
                    Text(
                        text = "Signed in as ${session?.email}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    text = "Virtual coins are for in-app arcade and collector perks with no real-money value.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onSyncWallet) {
                Text("Sync Now")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onChangeEmail) {
                    Text("Change Email")
                }
                TextButton(onClick = onSignOut) {
                    Text("Sign Out", color = CoralRed)
                }
            }
        }
    )
}

@Composable
private fun TransactionDetailDialog(
    tx: TransactionEntity,
    onDismiss: () -> Unit
) {
    val timeText = remember(tx.createdAt) {
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(tx.createdAt))
    }
    val isPositive = tx.amountCoins >= 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tx.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isPositive) "+${tx.amountCoins} Coins" else "${tx.amountCoins} Coins",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isPositive) CashEmerald else CoralRed
                )
                Text(text = tx.subtitle, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun RedeemDialog(
    reward: RewardOption,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unlock ${reward.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = reward.description,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Virtual coins are for in-app entertainment and have no real-money value. Unlocking deducts ${reward.coinCost} coins from your balance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional ledger note") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_destination_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                modifier = Modifier.testTag("confirm_redeem_button")
            ) {
                Text("Unlock (${reward.coinCost})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
