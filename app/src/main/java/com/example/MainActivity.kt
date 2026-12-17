package com.example

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.RoomArenaRepository
import com.example.model.ADMIN_APPROVAL_EMAIL
import com.example.model.LOCAL_PLAYER_ID
import com.example.model.SkillGame
import com.example.model.UiState
import com.example.model.WithdrawalRequest
import com.example.model.WithdrawalRequestStatus
import com.example.ui.contests.GameContestsScreen
import com.example.ui.freefire.FreeFireTabScreen
import com.example.ui.games.GamesTabScreen
import com.example.ui.games.MiniGamePlayOverlay
import com.example.ui.theme.ArenaMintTheme
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.wallet.ScanAndPayScreen
import com.example.ui.withdraw.PendingWithdrawalLockScreen
import com.example.ui.withdraw.WithdrawTabScreen
import com.example.viewmodel.ArenaMintViewModel
import kotlinx.coroutines.launch

enum class ArenaMainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    GAMES("games", "Games", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    FREE_FIRE("free_fire", "Free Fire", Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    WITHDRAW("withdraw", "Withdraw", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
}

sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class GameContests(val gameFilterId: String? = null) : OverlayRoute
    data object ScanAndPay : OverlayRoute
    data class MiniGame(val game: SkillGame) : OverlayRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArenaMintTheme {
                ArenaMintMainShell()
            }
        }
    }
}

@Composable
fun ArenaMintMainShell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: ArenaMintViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ArenaMintViewModel(
                    repository = RoomArenaRepository(context.applicationContext)
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val openContestsState by viewModel.openContestsState.collectAsStateWithLifecycle()
    val myContestsState by viewModel.myContestsState.collectAsStateWithLifecycle()
    val openRoomsState by viewModel.openRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val myWithdrawalRequestsState by viewModel.myWithdrawalRequestsState.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isVerifyingDeposit by viewModel.isVerifyingDeposit.collectAsStateWithLifecycle()
    val depositVerificationError by viewModel.depositVerificationError.collectAsStateWithLifecycle()

    val myRequests = (myWithdrawalRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingWithdrawal = myRequests.firstOrNull { it.statusEnum == WithdrawalRequestStatus.PENDING }
    val showPendingLock = pendingWithdrawal != null

    var selectedTab by remember { mutableStateOf(ArenaMainTab.GAMES) }
    var overlayRoute by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (overlayRoute == OverlayRoute.None && !showPendingLock) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        ArenaMainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreenPrimary,
                                    selectedTextColor = ForestGreenPrimary,
                                    indicatorColor = MintContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("bottom_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "MainTabTransition"
                ) { tab ->
                    when (tab) {
                        ArenaMainTab.GAMES -> GamesTabScreen(
                            profileState = profileState,
                            notifications = notifications,
                            isBusy = isBusy,
                            onAddBalanceClick = { overlayRoute = OverlayRoute.ScanAndPay },
                            onWithdrawClick = { selectedTab = ArenaMainTab.WITHDRAW },
                            onClaimThreePointsClick = { viewModel.claimThreePoints() },
                            onOpenContestsClick = { gameFilterId ->
                                overlayRoute = OverlayRoute.GameContests(gameFilterId)
                            },
                            onMarkNotificationsRead = { viewModel.markNotificationsRead() },
                            onPlayGameClick = { game ->
                                overlayRoute = OverlayRoute.MiniGame(game)
                            }
                        )

                        ArenaMainTab.FREE_FIRE -> FreeFireTabScreen(
                            currentUserId = LOCAL_PLAYER_ID,
                            profileState = profileState,
                            openRoomsState = openRoomsState,
                            myRoomsState = myRoomsState,
                            isBusy = isBusy,
                            onSaveUid = { uidText, onSaved ->
                                viewModel.saveFreeFireUid(uidText, onSaved)
                            },
                            onCreateRoom = { cat, mode, format, entryType, entryPts, maxPlayers, onCreated ->
                                viewModel.createFreeFireRoom(
                                    category = cat,
                                    modeTitle = mode,
                                    formatLabel = format,
                                    entryType = entryType,
                                    entryPointsText = entryPts,
                                    maxPlayers = maxPlayers,
                                    onCreated = onCreated
                                )
                            },
                            onJoinRoom = { room -> viewModel.joinFreeFireRoom(room) }
                        )

                        ArenaMainTab.WITHDRAW -> WithdrawTabScreen(
                            profileState = profileState,
                            transactionsState = transactionsState,
                            myRequestsState = myWithdrawalRequestsState,
                            isBusy = isBusy,
                            onSubmitWithdrawal = { source, provider, accountRef, amount, clearAmount ->
                                viewModel.submitWithdrawal(source, provider, accountRef, amount) { createdReq ->
                                    clearAmount()
                                    openWithdrawalApprovalEmail(context, createdReq) { errMsg ->
                                        scope.launch { snackbarHostState.showSnackbar(errMsg) }
                                    }
                                }
                            },
                            onOpenApprovalEmail = { req ->
                                openWithdrawalApprovalEmail(context, req) { errMsg ->
                                    scope.launch { snackbarHostState.showSnackbar(errMsg) }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Full-screen secondary routes with BackHandler support
        when (val overlay = overlayRoute) {
            OverlayRoute.None -> Unit

            is OverlayRoute.GameContests -> GameContestsScreen(
                currentUserId = LOCAL_PLAYER_ID,
                initialGameFilterId = overlay.gameFilterId,
                connectionStatus = connectionStatus,
                openContestsState = openContestsState,
                myContestsState = myContestsState,
                isBusy = isBusy,
                onBackClick = { overlayRoute = OverlayRoute.None },
                onCreateContest = { game, entryType, fee, players, note, onCreated ->
                    viewModel.createContest(game, entryType, fee, players, note, onCreated)
                },
                onJoinContest = { contest -> viewModel.joinContest(contest) },
                onSettleContest = { contest -> viewModel.settleContestWin(contest) }
            )

            OverlayRoute.ScanAndPay -> ScanAndPayScreen(
                isBusy = isBusy,
                isVerifying = isVerifyingDeposit,
                verificationError = depositVerificationError,
                onClearError = { viewModel.clearDepositVerificationError() },
                onBackClick = { overlayRoute = OverlayRoute.None },
                onProceedDeposit = { provider, txRef, amount, useSandbox, onSuccess ->
                    viewModel.verifyAndDepositBalance(provider, txRef, amount, useSandbox, onSuccess)
                },
                onCopiedMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )

            is OverlayRoute.MiniGame -> MiniGamePlayOverlay(
                game = overlay.game,
                onClose = { overlayRoute = OverlayRoute.None },
                onWinReward = { gameTitle, reward ->
                    viewModel.recordMiniGameVictory(gameTitle, reward)
                }
            )
        }

        // Full-screen lock until chandrangrej28@gmail.com approves pending withdrawal
        if (showPendingLock && pendingWithdrawal != null) {
            PendingWithdrawalLockScreen(
                request = pendingWithdrawal,
                isBusy = isBusy,
                onOpenEmailClick = {
                    openWithdrawalApprovalEmail(context, pendingWithdrawal) { errMsg ->
                        scope.launch { snackbarHostState.showSnackbar(errMsg) }
                    }
                },
                onApproveWithEmail = { email ->
                    viewModel.approveWithdrawal(pendingWithdrawal, email)
                },
                onRejectWithEmail = { email ->
                    viewModel.rejectWithdrawal(pendingWithdrawal, email)
                }
            )
        }
    }
}

private fun openWithdrawalApprovalEmail(
    context: Context,
    request: WithdrawalRequest,
    onError: (String) -> Unit
) {
    val subject = "ArenaMint Withdrawal Approval - ${request.userName} (Rs ${"%.2f".format(request.netAmount)})"
    val body = buildString {
        appendLine("Hello Admin ($ADMIN_APPROVAL_EMAIL),")
        appendLine()
        appendLine("Please approve the following ArenaMint withdrawal request:")
        appendLine("Request ID: ${request.id}")
        appendLine("Player Name: ${request.userName}")
        appendLine("Source: ${request.sourceEnum.label}")
        appendLine("Wallet: ${request.providerEnum.displayName}")
        appendLine("Wallet ID / Mobile: ${request.accountRef}")
        appendLine("Amount: ${"%.2f".format(request.amount)} ${request.currency}")
        appendLine("Fee (5%): Rs ${"%.2f".format(request.fee)}")
        appendLine("Net Payout: Rs ${"%.2f".format(request.netAmount)}")
        appendLine("Status: ${request.status}")
    }
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$ADMIN_APPROVAL_EMAIL")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(ADMIN_APPROVAL_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Send approval email to $ADMIN_APPROVAL_EMAIL"))
    } catch (_: ActivityNotFoundException) {
        onError("No email app found. Request saved for $ADMIN_APPROVAL_EMAIL approval.")
    }
}
