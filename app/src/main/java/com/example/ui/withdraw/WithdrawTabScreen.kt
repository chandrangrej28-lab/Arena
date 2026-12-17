package com.example.ui.withdraw

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ADMIN_APPROVAL_EMAIL
import com.example.model.TransactionCurrency
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WalletProvider
import com.example.model.WalletTransaction
import com.example.model.WithdrawSource
import com.example.model.WithdrawalRequest
import com.example.model.WithdrawalRequestStatus
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenDeep
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintContainerSoft

@Composable
fun WithdrawTabScreen(
    profileState: UiState<UserProfile?>,
    transactionsState: UiState<List<WalletTransaction>>,
    myRequestsState: UiState<List<WithdrawalRequest>>,
    isBusy: Boolean,
    onSubmitWithdrawal: (WithdrawSource, WalletProvider, String, String, () -> Unit) -> Unit,
    onOpenApprovalEmail: (WithdrawalRequest) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val winningPoints = profile?.winningPoints ?: 0.0
    val walletBalanceRs = profile?.walletBalanceRs ?: 0.0
    val txList = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val myRequests = (myRequestsState as? UiState.Success)?.data ?: emptyList()

    var userPickedSource by remember { mutableStateOf(false) }
    var selectedSource by remember {
        mutableStateOf(
            if (winningPoints < 25.0 && walletBalanceRs >= 25.0) {
                WithdrawSource.WALLET_BALANCE
            } else {
                WithdrawSource.WINNING_POINTS
            }
        )
    }
    var selectedProvider by remember { mutableStateOf(WalletProvider.ESEWA) }
    var walletIdInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }

    LaunchedEffect(winningPoints, walletBalanceRs) {
        if (!userPickedSource) {
            selectedSource = if (winningPoints < 25.0 && walletBalanceRs >= 25.0) {
                WithdrawSource.WALLET_BALANCE
            } else {
                WithdrawSource.WINNING_POINTS
            }
        }
    }

    LaunchedEffect(txList) {
        if (walletIdInput.isBlank()) {
            val lastAccount = txList.firstOrNull {
                it.typeEnum == TransactionType.WITHDRAWAL && !it.accountRef.isNullOrBlank()
            }?.accountRef
            if (!lastAccount.isNullOrBlank()) {
                walletIdInput = lastAccount
            }
        }
    }

    val availableBalance = if (selectedSource == WithdrawSource.WINNING_POINTS) {
        winningPoints
    } else {
        walletBalanceRs
    }
    val unitLabel = if (selectedSource == WithdrawSource.WINNING_POINTS) "Points" else "Rs"

    val parsedAmount = amountInput.trim().toDoubleOrNull() ?: 0.0
    val estimatedFee = ((parsedAmount * 0.05) * 100.0).toLong() / 100.0
    val netAmount = (parsedAmount - estimatedFee).coerceAtLeast(0.0)
    val belowMinimum = amountInput.isNotBlank() && parsedAmount < 25.0
    val exceedsBalance = parsedAmount > availableBalance
    val invalidWalletId = walletIdInput.isNotBlank() && walletIdInput.trim().length < 7

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // 1. Dark-green Winning & Wallet Balance Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(ForestGreenPrimary, ForestGreenDark, ForestGreenDeep)
                                )
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Winning Balance",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "${"%.2f".format(winningPoints)} Points",
                            style = MaterialTheme.typography.displaySmall,
                            color = EmeraldBright,
                            modifier = Modifier.testTag("winning_balance_text")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Admin email approval required ($ADMIN_APPROVAL_EMAIL).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "Wallet Balance",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = "Rs ${"%.2f".format(walletBalanceRs)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("withdraw_wallet_balance_text")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Withdrawal details form
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Withdrawal details",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Withdraw from",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WithdrawSource.entries.forEach { source ->
                                    FilterChip(
                                        selected = selectedSource == source,
                                        onClick = {
                                            userPickedSource = true
                                            selectedSource = source
                                        },
                                        label = {
                                            Text(
                                                text = source.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreenPrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("withdraw_source_${source.name}")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Select wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WalletProvider.entries.forEach { provider ->
                                    FilterChip(
                                        selected = selectedProvider == provider,
                                        onClick = { selectedProvider = provider },
                                        label = {
                                            Text(
                                                text = provider.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreenPrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("wallet_provider_${provider.name}")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = walletIdInput,
                            onValueChange = { walletIdInput = it.take(30) },
                            label = { Text("${selectedProvider.displayName} Wallet ID / Mobile number") },
                            placeholder = { Text("98XXXXXXXX") },
                            isError = invalidWalletId,
                            supportingText = if (invalidWalletId) {
                                {
                                    Text(
                                        text = "Enter at least 7 characters or a 10-digit mobile number",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_wallet_id_input")
                        )

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Withdrawal amount ($unitLabel)") },
                            placeholder = { Text("Minimum 25 $unitLabel") },
                            supportingText = {
                                val helper = when {
                                    belowMinimum -> "Minimum 25 points required"
                                    exceedsBalance -> "Exceeds available ${selectedSource.label.lowercase()} (${"%.2f".format(availableBalance)})"
                                    else -> "Minimum 25 points • Available: ${"%.2f".format(availableBalance)} $unitLabel"
                                }
                                Text(
                                    text = helper,
                                    color = if (belowMinimum || exceedsBalance) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            isError = belowMinimum || exceedsBalance,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_amount_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("25", "50", "100").forEach { preset ->
                                FilterChip(
                                    selected = amountInput == preset,
                                    onClick = { amountInput = preset },
                                    label = { Text(preset) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreenPrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            }
                            FilterChip(
                                selected = availableBalance >= 25.0 && parsedAmount == availableBalance,
                                onClick = {
                                    if (availableBalance > 0.0) {
                                        amountInput = "%.2f".format(availableBalance)
                                    }
                                },
                                enabled = availableBalance >= 25.0,
                                label = { Text("Max") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreenPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("withdraw_max_chip")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintContainerSoft,
                            border = BorderStroke(1.dp, MintContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Withdrawal charge & approval",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ForestGreenDeep
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Estimated fee (5%)", style = MaterialTheme.typography.bodySmall)
                                    Text("Rs ${"%.2f".format(estimatedFee)}", style = MaterialTheme.typography.labelLarge)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Net payout to ${selectedProvider.displayName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Rs ${"%.2f".format(netAmount)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ForestGreenPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Tapping Withdraw opens an email request to $ADMIN_APPROVAL_EMAIL and locks back navigation until approved.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestGreenDeep.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSubmitWithdrawal(selectedSource, selectedProvider, walletIdInput, amountInput) {
                                    amountInput = ""
                                }
                            },
                            enabled = !isBusy && parsedAmount >= 25.0 && !exceedsBalance && walletIdInput.trim().length >= 7,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_withdrawal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = "Withdraw & Send Approval Email",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            // Recent Withdrawal Approval Requests Status
            if (myRequests.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkEmailRead,
                            contentDescription = null,
                            tint = ForestGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Approval requests",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(myRequests.take(5), key = { "wr_${it.id}" }) { req ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${req.providerEnum.displayName} • ${req.accountRef}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Net Rs ${"%.2f".format(req.netAmount)} • ${req.statusEnum.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (req.statusEnum == WithdrawalRequestStatus.PENDING) {
                                OutlinedButton(
                                    onClick = { onOpenApprovalEmail(req) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Email")
                                }
                            } else {
                                val badgeColor = if (req.statusEnum == WithdrawalRequestStatus.APPROVED) {
                                    ForestGreenPrimary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                                Text(
                                    text = req.status,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }

            // 3. Transaction History Log
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = ForestGreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Recent wallet & payout activity",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (txList.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No transactions logged yet. Deposits, claims, contest entries, and withdrawals appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(txList.take(15), key = { it.id }) { tx ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                val details = if (tx.typeEnum == TransactionType.WITHDRAWAL && tx.fee > 0.0) {
                                    val netPayout = (tx.amount - tx.fee).coerceAtLeast(0.0)
                                    "${tx.typeEnum.label} (${tx.status}) • Net Rs ${"%.2f".format(netPayout)}"
                                } else {
                                    "${tx.typeEnum.label} • ${tx.status}"
                                }
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val prefix = if (tx.typeEnum.name in listOf("DEPOSIT", "CLAIM_POINTS", "CONTEST_WIN")) "+" else "-"
                            val unit = if (tx.currencyEnum == TransactionCurrency.RS) "Rs " else "Pts "
                            Text(
                                text = "$prefix$unit${"%.2f".format(tx.amount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (prefix == "+") ForestGreenPrimary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

/**
 * Full-screen lock shown once a withdrawal is submitted.
 * Hardware/system back navigation is blocked and there is NO back/close/cancel option
 * until admin chandrangrej28@gmail.com approves (or rejects) the withdrawal locally.
 */
@Composable
fun PendingWithdrawalLockScreen(
    request: WithdrawalRequest,
    isBusy: Boolean,
    onOpenEmailClick: () -> Unit,
    onApproveWithEmail: (String) -> Unit,
    onRejectWithEmail: (String) -> Unit
) {
    var adminEmailInput by remember { mutableStateOf("") }
    val isApproverMatch = adminEmailInput.trim().equals(ADMIN_APPROVAL_EMAIL, ignoreCase = true)

    BackHandler(enabled = true) {
        // Intentionally disabled: player cannot navigate back until chandrangrej28@gmail.com approves.
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ForestGreenDeep, ForestGreenDark, ForestGreenPrimary)
                )
            )
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked pending approval",
                        tint = EmeraldBright,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Text(
                text = "Waiting for Approval",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("pending_approval_title")
            )

            Text(
                text = "Your withdrawal email request has been sent to $ADMIN_APPROVAL_EMAIL.\nBack navigation is locked until $ADMIN_APPROVAL_EMAIL approves this payout.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Withdrawal Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = ForestGreenPrimary
                        )
                    }
                    HorizontalDivider()
                    SummaryLine("Approver Email", ADMIN_APPROVAL_EMAIL)
                    SummaryLine("Wallet", "${request.providerEnum.displayName} (${request.accountRef})")
                    SummaryLine("Source", request.sourceEnum.label)
                    SummaryLine("Requested", "${"%.2f".format(request.amount)} ${request.currency}")
                    SummaryLine("Fee (5%)", "Rs ${"%.2f".format(request.fee)}")
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Net Payout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rs ${"%.2f".format(request.netAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreenPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider()
                    Text(
                        text = "Admin Approval Verification",
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestGreenPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = adminEmailInput,
                        onValueChange = { adminEmailInput = it.take(64) },
                        label = { Text("Admin Email ($ADMIN_APPROVAL_EMAIL)") },
                        placeholder = { Text(ADMIN_APPROVAL_EMAIL) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_approver_email_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onRejectWithEmail(adminEmailInput) },
                            enabled = !isBusy && isApproverMatch,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lock_admin_reject_button")
                        ) {
                            Text("Reject & Refund")
                        }
                        Button(
                            onClick = { onApproveWithEmail(adminEmailInput) },
                            enabled = !isBusy && isApproverMatch,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lock_admin_approve_button")
                        ) {
                            Text("Approve Payout")
                        }
                    }
                }
            }

            Button(
                onClick = onOpenEmailClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBright,
                    contentColor = ForestGreenDeep
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("resend_approval_email_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Open Email to $ADMIN_APPROVAL_EMAIL",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium
        )
    }
}
