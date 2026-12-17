package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArenaService
import com.example.data.GatewayPaymentVerificationService
import com.example.data.PaymentVerifier
import com.example.model.ADMIN_APPROVAL_EMAIL
import com.example.model.AppNotification
import com.example.model.EntryType
import com.example.model.FreeFireRoom
import com.example.model.RoomCategory
import com.example.model.SkillContest
import com.example.model.SkillGame
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WalletProvider
import com.example.model.WalletTransaction
import com.example.model.WithdrawSource
import com.example.model.WithdrawalRequest
import com.example.model.WithdrawalRequestStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ConnectionStatus {
    CONNECTING,
    READY
}

class ArenaMintViewModel(
    private val repository: ArenaService,
    private val paymentVerifier: PaymentVerifier = GatewayPaymentVerificationService()
) : ViewModel() {

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.READY)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isVerifyingDeposit = MutableStateFlow(false)
    val isVerifyingDeposit: StateFlow<Boolean> = _isVerifyingDeposit.asStateFlow()

    private val _depositVerificationError = MutableStateFlow<String?>(null)
    val depositVerificationError: StateFlow<String?> = _depositVerificationError.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            UiState.Success(profile)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load local wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> = repository.observeTransactions()
        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load transactions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val openContestsState: StateFlow<UiState<List<SkillContest>>> = repository.observeOpenContests()
        .map<List<SkillContest>, UiState<List<SkillContest>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load contests"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val myContestsState: StateFlow<UiState<List<SkillContest>>> = repository.observeMyContests()
        .map<List<SkillContest>, UiState<List<SkillContest>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load your contests"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val openRoomsState: StateFlow<UiState<List<FreeFireRoom>>> = repository.observeOpenFreeFireRooms()
        .map<List<FreeFireRoom>, UiState<List<FreeFireRoom>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load Free Fire rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val myRoomsState: StateFlow<UiState<List<FreeFireRoom>>> = repository.observeMyFreeFireRooms()
        .map<List<FreeFireRoom>, UiState<List<FreeFireRoom>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.localizedMessage ?: "Unable to load joined rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val myWithdrawalRequestsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawalRequests()
            .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.localizedMessage ?: "Unable to load withdrawal requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val previousRequestStatuses = mutableMapOf<String, WithdrawalRequestStatus>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile("ArenaPlayer")
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not initialize local wallet.")
                }
        }
        viewModelScope.launch {
            myWithdrawalRequestsState.collect { state ->
                val list = (state as? UiState.Success)?.data ?: return@collect
                list.forEach { req ->
                    val prev = previousRequestStatuses[req.id]
                    if (prev == WithdrawalRequestStatus.PENDING && req.statusEnum != WithdrawalRequestStatus.PENDING) {
                        if (req.statusEnum == WithdrawalRequestStatus.APPROVED) {
                            _events.tryEmit("Withdrawal approved by $ADMIN_APPROVAL_EMAIL!")
                            pushNotification(
                                "Withdrawal Approved",
                                "Rs ${"%.2f".format(req.netAmount)} to ${req.providerEnum.displayName} (${req.accountRef}) approved."
                            )
                        } else if (req.statusEnum == WithdrawalRequestStatus.REJECTED) {
                            _events.tryEmit("Withdrawal rejected and balance refunded.")
                            pushNotification(
                                "Withdrawal Rejected & Refunded",
                                "${"%.2f".format(req.amount)} refunded back to your wallet."
                            )
                        }
                    }
                    previousRequestStatuses[req.id] = req.statusEnum
                }
            }
        }
    }

    fun markNotificationsRead() {
        _notifications.value = _notifications.value.map { it.copy(isUnread = false) }
    }

    private fun pushNotification(title: String, body: String) {
        val next = AppNotification(
            id = "n_${System.currentTimeMillis()}",
            title = title,
            body = body,
            timestampLabel = "Just now",
            isUnread = true
        )
        _notifications.value = listOf(next) + _notifications.value.take(15)
    }

    fun claimThreePoints() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimThreeFreePoints()
                .onSuccess {
                    _events.tryEmit("+3 daily Free Points credited! Next claim in 24 hours.")
                    pushNotification("Daily 3 Free Points Claimed", "Your Free Points balance increased by +3. Next claim in 24 hours.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to claim points.")
                }
            _isBusy.value = false
        }
    }

    fun clearDepositVerificationError() {
        _depositVerificationError.value = null
    }

    fun verifyAndDepositBalance(
        provider: WalletProvider,
        transactionRef: String,
        amountText: String,
        useSandbox: Boolean,
        onSuccess: () -> Unit
    ) {
        if (_isVerifyingDeposit.value) return
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount < 1.0) {
            val msg = "Enter a valid Rupee amount (Rs 1 or more)."
            _depositVerificationError.value = msg
            _events.tryEmit(msg)
            return
        }
        val cleanedRef = transactionRef.trim()
        if (cleanedRef.length < 3) {
            val msg = "Enter the ${provider.displayName} transaction reference to verify."
            _depositVerificationError.value = msg
            _events.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            _isVerifyingDeposit.value = true
            _depositVerificationError.value = null

            val verifyResult = paymentVerifier.verifyPayment(
                provider = provider,
                transactionRef = cleanedRef,
                expectedAmountRs = amount,
                useSandbox = useSandbox
            )

            verifyResult.fold(
                onSuccess = { verified ->
                    repository.depositVerifiedBalanceRs(verified)
                        .onSuccess {
                            _events.tryEmit(
                                "Verified with ${provider.displayName}! Rs ${"%.2f".format(verified.confirmedAmountRs)} credited."
                            )
                            pushNotification(
                                "${provider.displayName} Deposit Verified",
                                "Confirmed Rs ${"%.2f".format(verified.confirmedAmountRs)} (Ref: ${verified.gatewayReferenceId})."
                            )
                            onSuccess()
                        }
                        .onFailure { err ->
                            val msg = err.localizedMessage ?: "Could not save verified deposit."
                            _depositVerificationError.value = msg
                            _events.tryEmit(msg)
                        }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "${provider.displayName} verification failed."
                    _depositVerificationError.value = msg
                    _events.tryEmit(msg)
                }
            )
            _isVerifyingDeposit.value = false
        }
    }

    fun saveFreeFireUid(uidInput: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateFreeFireUid(uidInput)
                .onSuccess {
                    _events.tryEmit("Free Fire UID saved: ${uidInput.trim()}")
                    onSaved()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Invalid Free Fire UID.")
                }
            _isBusy.value = false
        }
    }

    fun createContest(
        game: SkillGame,
        entryType: EntryType,
        entryFeeText: String,
        maxPlayers: Int,
        inviteNote: String,
        onCreated: () -> Unit
    ) {
        val fee = entryFeeText.trim().toDoubleOrNull()
        if (fee == null || fee <= 0.0) {
            _events.tryEmit("Enter a valid positive entry amount.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.createContest(game, entryType, fee, maxPlayers, inviteNote)
                .onSuccess { code ->
                    _events.tryEmit("Contest created! Invite code: $code")
                    pushNotification("${game.title} Contest Live", "Share code $code to invite opponents.")
                    onCreated()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not create contest.")
                }
            _isBusy.value = false
        }
    }

    fun joinContest(contest: SkillContest) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinContest(contest)
                .onSuccess {
                    _events.tryEmit("Joined ${contest.gameTitle} contest!")
                    pushNotification("Contest Joined", "You entered ${contest.gameTitle} (Code: ${contest.inviteCode}).")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not join contest.")
                }
            _isBusy.value = false
        }
    }

    fun settleContestWin(contest: SkillContest) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.settleJoinedContestWin(contest)
                .onSuccess { reward ->
                    _events.tryEmit("Match settled! +${"%.2f".format(reward)} Winning Points credited.")
                    pushNotification("Winning Points Earned", "+${"%.2f".format(reward)} pts from ${contest.gameTitle}.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not settle contest.")
                }
            _isBusy.value = false
        }
    }

    fun createFreeFireRoom(
        category: RoomCategory,
        modeTitle: String,
        formatLabel: String,
        entryType: EntryType,
        entryPointsText: String,
        maxPlayers: Int,
        onCreated: () -> Unit
    ) {
        val entryPts = entryPointsText.trim().toDoubleOrNull()
        if (entryPts == null || entryPts <= 0.0) {
            _events.tryEmit("Enter valid entry points.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.createFreeFireRoom(category, modeTitle, formatLabel, entryType, entryPts, maxPlayers)
                .onSuccess { code ->
                    _events.tryEmit("Free Fire room created! Room code: $code")
                    pushNotification("Free Fire Room Open", "$modeTitle room ($code) is now open.")
                    onCreated()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not create room.")
                }
            _isBusy.value = false
        }
    }

    fun joinFreeFireRoom(room: FreeFireRoom) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinFreeFireRoom(room)
                .onSuccess {
                    _events.tryEmit("Joined ${room.modeTitle} (Room: ${room.roomCode})!")
                    pushNotification("Free Fire Slot Confirmed", "${room.modeTitle} room code: ${room.roomCode}.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not join room.")
                }
            _isBusy.value = false
        }
    }

    fun recordMiniGameVictory(gameTitle: String, rewardPoints: Double = 15.0) {
        viewModelScope.launch {
            repository.recordMiniGameWin(gameTitle, rewardPoints)
                .onSuccess {
                    _events.tryEmit("Great win in $gameTitle! +${"%.0f".format(rewardPoints)} Winning Points earned.")
                    pushNotification("Skill Bonus Credited", "+${"%.0f".format(rewardPoints)} Winning Points from $gameTitle.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to record bonus.")
                }
        }
    }

    fun submitWithdrawal(
        source: WithdrawSource,
        provider: WalletProvider,
        accountRef: String,
        amountText: String,
        onRequestCreated: (WithdrawalRequest) -> Unit
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount < 25.0) {
            _events.tryEmit("Minimum withdrawal is 25.")
            return
        }
        val fee = ((amount * 0.05) * 100.0).toLong() / 100.0
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitWithdrawal(source, provider, accountRef, amount, fee)
                .onSuccess { request ->
                    _events.tryEmit("Withdrawal sent to $ADMIN_APPROVAL_EMAIL for approval.")
                    pushNotification(
                        "Approval Email Ready",
                        "Confirm sending email to $ADMIN_APPROVAL_EMAIL. Back navigation is locked until approved."
                    )
                    onRequestCreated(request)
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Withdrawal failed.")
                }
            _isBusy.value = false
        }
    }

    fun approveWithdrawal(request: WithdrawalRequest, approverEmail: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.decideWithdrawalRequest(request, approve = true, approverEmail = approverEmail)
                .onSuccess {
                    _events.tryEmit("Approved Rs ${"%.2f".format(request.netAmount)} payout.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to approve withdrawal.")
                }
            _isBusy.value = false
        }
    }

    fun rejectWithdrawal(request: WithdrawalRequest, approverEmail: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.decideWithdrawalRequest(request, approve = false, approverEmail = approverEmail)
                .onSuccess {
                    _events.tryEmit("Rejected withdrawal and refunded balance.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to reject withdrawal.")
                }
            _isBusy.value = false
        }
    }
}
