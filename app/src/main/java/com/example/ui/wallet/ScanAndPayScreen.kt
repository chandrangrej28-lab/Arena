package com.example.ui.wallet

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.WalletProvider
import com.example.ui.theme.ForestGreenDeep
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintContainerSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanAndPayScreen(
    isBusy: Boolean,
    isVerifying: Boolean,
    verificationError: String?,
    onClearError: () -> Unit,
    onBackClick: () -> Unit,
    onProceedDeposit: (WalletProvider, String, String, Boolean, () -> Unit) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var amountText by remember { mutableStateOf("100") }
    var transactionRefText by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf(WalletProvider.ESEWA) }
    var useSandbox by remember { mutableStateOf(false) }
    var showTransactionIdStep by remember { mutableStateOf(false) }

    val handleNavigateBack: () -> Unit = {
        if (!isVerifying) {
            if (showTransactionIdStep) {
                showTransactionIdStep = false
                onClearError()
            } else {
                onBackClick()
            }
        }
    }

    BackHandler(enabled = !isVerifying) {
        handleNavigateBack()
    }

    DisposableEffect(Unit) {
        onDispose { onClearError() }
    }

    val refFieldLabel = when (selectedProvider) {
        WalletProvider.ESEWA -> "eSewa Transaction ID (UUID)"
        WalletProvider.KHALTI -> "Khalti Transaction ID (PIDX)"
        WalletProvider.MYPAY -> "MyPay Transaction ID"
    }
    val refPlaceholder = when (selectedProvider) {
        WalletProvider.ESEWA -> "Enter Transaction ID / transaction_uuid"
        WalletProvider.KHALTI -> "Enter Transaction ID / pidx"
        WalletProvider.MYPAY -> "Enter MerchantTransactionId"
    }

    val hasValidAmount = (amountText.toDoubleOrNull() ?: 0.0) >= 1.0
    val hasEnteredTxId = transactionRefText.trim().length >= 3
    val canShowFinalProceed = isVerifying || (hasValidAmount && hasEnteredTxId)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (showTransactionIdStep) "Enter Transaction ID" else "Scan and pay",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleNavigateBack,
                        enabled = !isVerifying,
                        modifier = Modifier.testTag("scan_pay_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            // Step 1 shows the first Proceed button; Step 2 hides Proceed until Transaction ID is entered.
            val showBottomBar = !showTransactionIdStep || canShowFinalProceed
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!showTransactionIdStep) {
                            Button(
                                onClick = {
                                    showTransactionIdStep = true
                                    onClearError()
                                },
                                enabled = !isBusy && !isVerifying,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("scan_pay_start_proceed_button")
                            ) {
                                Text("Proceed", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            AnimatedVisibility(
                                visible = canShowFinalProceed,
                                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                                exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
                            ) {
                                Button(
                                    onClick = {
                                        onProceedDeposit(
                                            selectedProvider,
                                            transactionRefText,
                                            amountText,
                                            useSandbox,
                                            onBackClick
                                        )
                                    },
                                    enabled = !isBusy && !isVerifying,
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .widthIn(max = 600.dp)
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("scan_pay_proceed_button")
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Verifying with ${selectedProvider.displayName}...",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    } else {
                                        Text("Proceed", style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = showTransactionIdStep,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "ScanPayStepTransition"
            ) { isTxStep ->
                if (!isTxStep) {
                    // STEP 1: QR Payment Screen + First "Proceed" button (no Transaction ID inputs shown yet)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MintContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "VIDEO GUIDE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ForestGreenPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "See how to add points",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ForestGreenDeep
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/"))
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Watch on TikTok", color = ForestGreenPrimary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Scan QR with ${selectedProvider.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WalletProvider.entries.forEach { provider ->
                                        FilterChip(
                                            selected = selectedProvider == provider,
                                            onClick = {
                                                if (selectedProvider != provider) {
                                                    selectedProvider = provider
                                                    transactionRefText = ""
                                                }
                                                onClearError()
                                            },
                                            enabled = !isVerifying,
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
                                                .testTag("scan_pay_qr_${provider.name}")
                                        )
                                    }
                                }

                                val (qrDrawable, qrAspectRatio) = when (selectedProvider) {
                                    WalletProvider.ESEWA -> R.drawable.esewa_my_qr to (648f / 1011f)
                                    WalletProvider.KHALTI -> R.drawable.khalti_my_qr to (640f / 930f)
                                    WalletProvider.MYPAY -> R.drawable.mypay_my_qr to (640f / 800f)
                                }

                                Image(
                                    painter = painterResource(id = qrDrawable),
                                    contentDescription = "${selectedProvider.displayName} QR payment code for Chand Rangrej 9708738847",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .widthIn(max = 260.dp)
                                        .heightIn(max = 320.dp)
                                        .aspectRatio(qrAspectRatio)
                                        .clip(RoundedCornerShape(18.dp))
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MintContainerSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = "${selectedProvider.displayName}: 9708738847",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ForestGreenDeep,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Chand Rangrej",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString("9708738847"))
                                                onCopiedMessage("${selectedProvider.displayName} ID copied!")
                                            },
                                            modifier = Modifier.testTag("copy_wallet_qr_id_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy ${selectedProvider.displayName} ID",
                                                tint = ForestGreenPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Complete your payment on this QR, then tap Proceed below to enter your Transaction ID.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // STEP 2: Enter Transaction ID & Amount (Final Proceed button only appears once Transaction ID is entered)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MintContainerSoft,
                            border = BorderStroke(1.dp, MintContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${selectedProvider.displayName} • 9708738847",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ForestGreenDeep,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Chand Rangrej",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        showTransactionIdStep = false
                                        onClearError()
                                    },
                                    enabled = !isVerifying,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("scan_pay_view_qr_button")
                                ) {
                                    Text("View QR")
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Verify ${selectedProvider.displayName} payment",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val apiModeLabel = when (selectedProvider) {
                                            WalletProvider.ESEWA -> if (useSandbox) "Sandbox: rc-epay.esewa.com.np" else "API: epay.esewa.com.np/api/epay/transaction/status/"
                                            WalletProvider.KHALTI -> if (useSandbox) "Sandbox: dev.khalti.com/api/v2/epayment/lookup/" else "API: khalti.com/api/v2/epayment/lookup/"
                                            WalletProvider.MYPAY -> if (useSandbox) "Sandbox: stagingapi1.mypay.com.np" else "API: smartcardapi.mypay.com.np/api/use-mypay-payments-status"
                                        }
                                        Text(
                                            text = apiModeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ForestGreenPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WalletProvider.entries.forEach { provider ->
                                        FilterChip(
                                            selected = selectedProvider == provider,
                                            onClick = {
                                                if (selectedProvider != provider) {
                                                    selectedProvider = provider
                                                    transactionRefText = ""
                                                }
                                                onClearError()
                                            },
                                            enabled = !isVerifying,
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
                                                .testTag("scan_pay_verify_provider_${provider.name}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = {
                                        amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                                        onClearError()
                                    },
                                    enabled = !isVerifying,
                                    label = { Text("Paid Amount (Rs)") },
                                    prefix = { Text("Rs ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scan_pay_amount_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("50", "100", "250", "500").forEach { preset ->
                                        FilterChip(
                                            selected = amountText == preset,
                                            onClick = {
                                                amountText = preset
                                                onClearError()
                                            },
                                            enabled = !isVerifying,
                                            label = { Text("Rs $preset") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ForestGreenPrimary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = transactionRefText,
                                    onValueChange = {
                                        transactionRefText = it.take(80)
                                        onClearError()
                                    },
                                    enabled = !isVerifying,
                                    label = { Text(refFieldLabel) },
                                    placeholder = { Text(refPlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scan_pay_tx_ref_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sandbox / Test Server",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = "Enable only for UAT / staging gateway keys",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = useSandbox,
                                        onCheckedChange = {
                                            useSandbox = it
                                            onClearError()
                                        },
                                        enabled = !isVerifying,
                                        colors = SwitchDefaults.colors(checkedTrackColor = ForestGreenPrimary),
                                        modifier = Modifier.testTag("scan_pay_sandbox_switch")
                                    )
                                }

                                if (!verificationError.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scan_pay_error_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = "Verification error",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = verificationError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MintContainerSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (canShowFinalProceed) {
                                            "One point equals Rs 1. Balance updates only after ${selectedProvider.displayName} server confirms this transaction."
                                        } else {
                                            "Enter your paid amount and Transaction ID above. Proceed will appear once a valid Transaction ID is entered."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ForestGreenDeep,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
