package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.model.ADMIN_APPROVAL_EMAIL
import com.example.model.ContestStatus
import com.example.model.EntryType
import com.example.model.FreeFireRoom
import com.example.model.LOCAL_PLAYER_ID
import com.example.model.RoomCategory
import com.example.model.RoomStatus
import com.example.model.SkillContest
import com.example.model.SkillGame
import com.example.model.TransactionCurrency
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.model.WalletProvider
import com.example.model.WalletTransaction
import com.example.model.WithdrawSource
import com.example.model.WithdrawalRequest
import com.example.model.WithdrawalRequestStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class BusinessValidationException(message: String) : Exception(message)

interface ArenaService {
    fun observeUserProfile(): Flow<UserProfile?>
    fun observeTransactions(): Flow<List<WalletTransaction>>
    fun observeOpenContests(): Flow<List<SkillContest>>
    fun observeMyContests(): Flow<List<SkillContest>>
    fun observeOpenFreeFireRooms(): Flow<List<FreeFireRoom>>
    fun observeMyFreeFireRooms(): Flow<List<FreeFireRoom>>
    fun observeMyWithdrawalRequests(): Flow<List<WithdrawalRequest>>

    suspend fun ensureUserProfile(displayName: String = "ArenaPlayer"): Result<Unit>
    suspend fun claimThreeFreePoints(): Result<Unit>
    suspend fun depositVerifiedBalanceRs(verifiedPayment: VerifiedPaymentResult): Result<Unit>
    suspend fun updateFreeFireUid(uidInput: String): Result<Unit>
    suspend fun createContest(
        game: SkillGame,
        entryType: EntryType,
        entryFee: Double,
        maxPlayers: Int,
        inviteNote: String
    ): Result<String>
    suspend fun joinContest(contest: SkillContest): Result<Unit>
    suspend fun settleJoinedContestWin(contest: SkillContest): Result<Double>
    suspend fun createFreeFireRoom(
        category: RoomCategory,
        modeTitle: String,
        formatLabel: String,
        entryType: EntryType,
        entryPoints: Double,
        maxPlayers: Int
    ): Result<String>
    suspend fun joinFreeFireRoom(room: FreeFireRoom): Result<Unit>
    suspend fun recordMiniGameWin(gameTitle: String, rewardPoints: Double): Result<Unit>
    suspend fun submitWithdrawal(
        source: WithdrawSource,
        provider: WalletProvider,
        accountRef: String,
        amountPoints: Double,
        feePoints: Double
    ): Result<WithdrawalRequest>
    suspend fun decideWithdrawalRequest(
        request: WithdrawalRequest,
        approve: Boolean,
        approverEmail: String
    ): Result<Unit>
}

class RoomArenaRepository(
    private val db: ArenaDatabase
) : ArenaService {

    constructor(context: Context) : this(ArenaDatabase.getInstance(context))

    private val dao: ArenaDao get() = db.arenaDao()
    private val uid: String = LOCAL_PLAYER_ID

    override fun observeUserProfile(): Flow<UserProfile?> =
        dao.observeUserProfile(uid).map { it?.toModel() }

    override fun observeTransactions(): Flow<List<WalletTransaction>> =
        dao.observeTransactions(uid).map { list -> list.map { it.toModel() } }

    override fun observeOpenContests(): Flow<List<SkillContest>> =
        dao.observeOpenContests().map { list -> list.map { it.toModel() } }

    override fun observeMyContests(): Flow<List<SkillContest>> =
        dao.observeAllContests().map { list ->
            list.map { it.toModel() }.filter { uid in it.participantIds }
        }

    override fun observeOpenFreeFireRooms(): Flow<List<FreeFireRoom>> =
        dao.observeOpenFreeFireRooms().map { list -> list.map { it.toModel() } }

    override fun observeMyFreeFireRooms(): Flow<List<FreeFireRoom>> =
        dao.observeAllFreeFireRooms().map { list ->
            list.map { it.toModel() }.filter { uid in it.participantIds }
        }

    override fun observeMyWithdrawalRequests(): Flow<List<WithdrawalRequest>> =
        dao.observeMyWithdrawalRequests(uid).map { list -> list.map { it.toModel() } }

    private suspend fun getOrCreateProfile(): UserProfileEntity {
        val existing = dao.getUserProfile(uid)
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val created = UserProfileEntity(
            userId = uid,
            displayName = "ArenaPlayer",
            freeFireUid = "",
            walletBalanceRs = 0.0,
            freePoints = 0L,
            winningPoints = 0.0,
            lastClaimEpochMs = 0L,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        dao.upsertUserProfile(created)
        return created
    }

    override suspend fun ensureUserProfile(displayName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            db.withTransaction {
                if (dao.getUserProfile(uid) == null) {
                    val now = System.currentTimeMillis()
                    dao.upsertUserProfile(
                        UserProfileEntity(
                            userId = uid,
                            displayName = displayName.trim().ifBlank { "ArenaPlayer" }.take(60),
                            createdAtEpochMs = now,
                            updatedAtEpochMs = now
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun claimThreeFreePoints(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val nowMs = System.currentTimeMillis()
            db.withTransaction {
                val profile = getOrCreateProfile()
                val cooldownMs = 24L * 60L * 60L * 1000L
                val elapsedMs = (nowMs - profile.lastClaimEpochMs).coerceAtLeast(0L)
                if (profile.lastClaimEpochMs > 0L && elapsedMs < cooldownMs) {
                    val remainingSec = ((cooldownMs - elapsedMs + 999L) / 1000L).coerceAtLeast(1L)
                    val hours = remainingSec / 3600L
                    val mins = (remainingSec % 3600L) / 60L
                    val secs = remainingSec % 60L
                    val waitLabel = when {
                        hours > 0L -> "${hours}h ${mins}m"
                        mins > 0L -> "${mins}m ${secs}s"
                        else -> "${secs}s"
                    }
                    throw BusinessValidationException("Daily claim already used. Next claim available in $waitLabel.")
                }

                dao.upsertUserProfile(
                    profile.copy(
                        freePoints = profile.freePoints + 3L,
                        lastClaimEpochMs = nowMs,
                        updatedAtEpochMs = nowMs
                    )
                )
                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CLAIM_POINTS.name,
                        title = "Daily 3 Free Points",
                        amount = 3.0,
                        currency = TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = nowMs
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun depositVerifiedBalanceRs(verifiedPayment: VerifiedPaymentResult): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val amountRs = verifiedPayment.confirmedAmountRs
                require(amountRs >= 1.0 && amountRs <= 100_000.0) { "Enter an amount between Rs 1 and Rs 100,000." }
                val sanitizedRef = verifiedPayment.transactionRef
                    .trim()
                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    .take(80)
                require(sanitizedRef.isNotBlank()) { "Invalid transaction reference." }
                val txDocId = "dep_${verifiedPayment.provider.name.lowercase()}_$sanitizedRef".take(110)

                db.withTransaction {
                    val profile = getOrCreateProfile()
                    if (dao.getTransactionById(txDocId) != null) {
                        throw BusinessValidationException(
                            "This ${verifiedPayment.provider.displayName} transaction (${verifiedPayment.transactionRef}) has already been credited."
                        )
                    }
                    val now = System.currentTimeMillis()
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs + amountRs,
                            updatedAtEpochMs = now
                        )
                    )
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            id = txDocId,
                            userId = uid,
                            type = TransactionType.DEPOSIT.name,
                            title = "${verifiedPayment.provider.displayName} Verified Deposit (${verifiedPayment.gatewayReferenceId.take(24)})",
                            amount = amountRs,
                            currency = TransactionCurrency.RS.name,
                            provider = verifiedPayment.provider.name,
                            accountRef = verifiedPayment.gatewayReferenceId.take(40),
                            fee = 0.0,
                            status = "COMPLETED",
                            createdAtEpochMs = now
                        )
                    )
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BusinessValidationException) {
                Result.failure(e)
            } catch (e: IllegalArgumentException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun updateFreeFireUid(uidInput: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleaned = uidInput.trim()
            require(cleaned.length in 5..24 && cleaned.all { it.isDigit() }) {
                "Free Fire UID must be 5 to 24 digits."
            }
            db.withTransaction {
                val profile = getOrCreateProfile()
                dao.upsertUserProfile(
                    profile.copy(
                        freeFireUid = cleaned,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createContest(
        game: SkillGame,
        entryType: EntryType,
        entryFee: Double,
        maxPlayers: Int,
        inviteNote: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            require(maxPlayers in 2..8) { "Player count must be between 2 and 8." }
            require(entryFee > 0.0 && entryFee <= 10_000.0) { "Entry fee must be greater than 0." }
            val inviteCode = "AM-${UUID.randomUUID().toString().take(4).uppercase()}"
            val prizeMultiplier = if (entryType == EntryType.PAID) 0.90 else 1.0
            val topPrize = ((entryFee * maxPlayers * prizeMultiplier) * 100.0).toLong() / 100.0
            val noteSuffix = inviteNote.trim().take(60)
            val ruleSummary = if (noteSuffix.isNotEmpty()) "${game.howToWin} ($noteSuffix)" else game.howToWin

            db.withTransaction {
                val profile = getOrCreateProfile()
                val now = System.currentTimeMillis()
                if (entryType == EntryType.PAID) {
                    if (profile.walletBalanceRs < entryFee) {
                        throw BusinessValidationException(
                            "Insufficient balance (Rs ${"%.2f".format(profile.walletBalanceRs)}). Add balance first."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs - entryFee,
                            updatedAtEpochMs = now
                        )
                    )
                } else {
                    val ptsCost = entryFee.toLong()
                    if (profile.freePoints < ptsCost) {
                        throw BusinessValidationException(
                            "Insufficient Free Points (${profile.freePoints} pts). Claim 3 points first."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            freePoints = profile.freePoints - ptsCost,
                            updatedAtEpochMs = now
                        )
                    )
                }

                dao.insertContest(
                    SkillContestEntity(
                        id = "cnt_${UUID.randomUUID()}",
                        creatorId = uid,
                        creatorName = profile.displayName,
                        gameId = game.id,
                        gameTitle = game.title,
                        entryType = entryType.name,
                        entryFee = entryFee,
                        topPrize = topPrize,
                        howToWin = ruleSummary.take(200),
                        maxPlayers = maxPlayers,
                        currentPlayers = 1,
                        participantIdsCsv = uid,
                        inviteCode = inviteCode,
                        status = ContestStatus.OPEN.name,
                        endsAtEpochMs = now + 10 * 60_000L,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                )

                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CONTEST_ENTRY.name,
                        title = "Created ${game.title} Contest",
                        amount = entryFee,
                        currency = if (entryType == EntryType.PAID) TransactionCurrency.RS.name else TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = now
                    )
                )
            }
            Result.success(inviteCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun joinContest(contest: SkillContest): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(contest.id.isNotBlank()) { "Contest ID missing." }
            db.withTransaction {
                val cEntity = dao.getContest(contest.id)
                    ?: throw BusinessValidationException("Contest not found.")
                val profile = getOrCreateProfile()
                val existingParticipants = cEntity.participantIdsCsv.split(",").filter { it.isNotBlank() }

                if (cEntity.status != ContestStatus.OPEN.name || cEntity.currentPlayers >= cEntity.maxPlayers) {
                    throw BusinessValidationException("This contest is already full.")
                }
                if (uid in existingParticipants) {
                    throw BusinessValidationException("You already joined this contest.")
                }

                val now = System.currentTimeMillis()
                val entryType = EntryType.fromRaw(cEntity.entryType)
                if (entryType == EntryType.PAID) {
                    if (profile.walletBalanceRs < cEntity.entryFee) {
                        throw BusinessValidationException(
                            "Need Rs ${"%.2f".format(cEntity.entryFee)} to join. Please add balance."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs - cEntity.entryFee,
                            updatedAtEpochMs = now
                        )
                    )
                } else {
                    val ptsCost = cEntity.entryFee.toLong().coerceAtLeast(1L)
                    if (profile.freePoints < ptsCost) {
                        throw BusinessValidationException(
                            "Need $ptsCost Free Points to join. Claim 3 points on Games tab."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            freePoints = profile.freePoints - ptsCost,
                            updatedAtEpochMs = now
                        )
                    )
                }

                val nextPlayers = cEntity.currentPlayers + 1
                val nextStatus = if (nextPlayers >= cEntity.maxPlayers) ContestStatus.IN_PROGRESS.name else ContestStatus.OPEN.name
                dao.updateContest(
                    cEntity.copy(
                        participantIdsCsv = (existingParticipants + uid).joinToString(","),
                        currentPlayers = nextPlayers,
                        status = nextStatus,
                        updatedAtEpochMs = now
                    )
                )

                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CONTEST_ENTRY.name,
                        title = "Joined ${contest.gameTitle}",
                        amount = cEntity.entryFee,
                        currency = if (entryType == EntryType.PAID) TransactionCurrency.RS.name else TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun settleJoinedContestWin(contest: SkillContest): Result<Double> = withContext(Dispatchers.IO) {
        try {
            val reward = contest.topPrize.coerceAtLeast(2.0)
            db.withTransaction {
                val cEntity = dao.getContest(contest.id)
                    ?: throw BusinessValidationException("Contest not found.")
                if (cEntity.status == ContestStatus.COMPLETED.name) {
                    throw BusinessValidationException("Contest already settled.")
                }
                val profile = getOrCreateProfile()
                val now = System.currentTimeMillis()
                dao.updateContest(
                    cEntity.copy(
                        status = ContestStatus.COMPLETED.name,
                        updatedAtEpochMs = now
                    )
                )
                dao.upsertUserProfile(
                    profile.copy(
                        winningPoints = profile.winningPoints + reward,
                        updatedAtEpochMs = now
                    )
                )
                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CONTEST_WIN.name,
                        title = "${contest.gameTitle} Victory Prize",
                        amount = reward,
                        currency = TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = now
                    )
                )
            }
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createFreeFireRoom(
        category: RoomCategory,
        modeTitle: String,
        formatLabel: String,
        entryType: EntryType,
        entryPoints: Double,
        maxPlayers: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            require(modeTitle.isNotBlank() && modeTitle.length <= 60) { "Enter a valid match mode." }
            require(maxPlayers in 2..12) { "Slots must be between 2 and 12." }
            require(entryPoints > 0.0 && entryPoints <= 10_000.0) { "Entry points must be positive." }
            val roomCode = "FF-${UUID.randomUUID().toString().take(4).uppercase()}"
            val prizePoints = if (entryType == EntryType.PAID) {
                ((entryPoints * maxPlayers * 0.95) * 100.0).toLong() / 100.0
            } else {
                entryPoints * maxPlayers
            }

            db.withTransaction {
                val profile = getOrCreateProfile()
                if (profile.freeFireUid.isBlank()) {
                    throw BusinessValidationException("Save your Free Fire UID before hosting a custom match.")
                }
                val now = System.currentTimeMillis()
                if (entryType == EntryType.PAID) {
                    if (profile.walletBalanceRs < entryPoints) {
                        throw BusinessValidationException("Insufficient Rs balance (1 Rs = 1 Point). Add balance first.")
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs - entryPoints,
                            updatedAtEpochMs = now
                        )
                    )
                } else {
                    val costPts = entryPoints.toLong().coerceAtLeast(1L)
                    if (profile.freePoints < costPts) {
                        throw BusinessValidationException(
                            "Insufficient Free Points (${profile.freePoints} pts). Claim 3 points first."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            freePoints = profile.freePoints - costPts,
                            updatedAtEpochMs = now
                        )
                    )
                }

                val handle = "@" + profile.displayName.replace(" ", "").take(18).ifBlank { "Player" }
                dao.insertFreeFireRoom(
                    FreeFireRoomEntity(
                        id = "ff_${UUID.randomUUID()}",
                        creatorId = uid,
                        creatorHandle = handle,
                        roomCategory = category.name,
                        modeTitle = modeTitle.trim().take(60),
                        formatLabel = formatLabel.trim().take(80),
                        entryType = entryType.name,
                        entryPoints = entryPoints,
                        prizePoints = prizePoints,
                        maxPlayers = maxPlayers,
                        currentPlayers = 1,
                        participantIdsCsv = uid,
                        status = RoomStatus.OPEN.name,
                        roomCode = roomCode,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                )

                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CONTEST_ENTRY.name,
                        title = "Hosted Free Fire $modeTitle",
                        amount = entryPoints,
                        currency = TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = now
                    )
                )
            }
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun joinFreeFireRoom(room: FreeFireRoom): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(room.id.isNotBlank()) { "Room ID missing." }
            db.withTransaction {
                val rEntity = dao.getFreeFireRoom(room.id)
                    ?: throw BusinessValidationException("Room not found.")
                val profile = getOrCreateProfile()
                if (profile.freeFireUid.isBlank()) {
                    throw BusinessValidationException("Please save your Free Fire UID above before joining a room.")
                }
                val existingParticipants = rEntity.participantIdsCsv.split(",").filter { it.isNotBlank() }
                if (rEntity.status != RoomStatus.OPEN.name || rEntity.currentPlayers >= rEntity.maxPlayers) {
                    throw BusinessValidationException("This Free Fire room is already full.")
                }
                if (uid in existingParticipants) {
                    throw BusinessValidationException("You have already joined this room.")
                }

                val now = System.currentTimeMillis()
                val entryType = EntryType.fromRaw(rEntity.entryType)
                if (entryType == EntryType.PAID) {
                    if (profile.walletBalanceRs < rEntity.entryPoints) {
                        throw BusinessValidationException(
                            "Need ${"%.2f".format(rEntity.entryPoints)} Rs/Pts. Add balance via Scan & Pay."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs - rEntity.entryPoints,
                            updatedAtEpochMs = now
                        )
                    )
                } else {
                    val ptsCost = rEntity.entryPoints.toLong().coerceAtLeast(1L)
                    if (profile.freePoints < ptsCost) {
                        throw BusinessValidationException(
                            "Need $ptsCost Free Points to join. Claim 3 points on Games tab."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            freePoints = profile.freePoints - ptsCost,
                            updatedAtEpochMs = now
                        )
                    )
                }

                val nextPlayers = rEntity.currentPlayers + 1
                val nextStatus = if (nextPlayers >= rEntity.maxPlayers) RoomStatus.FULL.name else RoomStatus.OPEN.name
                dao.updateFreeFireRoom(
                    rEntity.copy(
                        participantIdsCsv = (existingParticipants + uid).joinToString(","),
                        currentPlayers = nextPlayers,
                        status = nextStatus,
                        updatedAtEpochMs = now
                    )
                )

                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.CONTEST_ENTRY.name,
                        title = "Joined Free Fire ${room.modeTitle}",
                        amount = rEntity.entryPoints,
                        currency = TransactionCurrency.POINTS.name,
                        fee = 0.0,
                        status = "COMPLETED",
                        createdAtEpochMs = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordMiniGameWin(gameTitle: String, rewardPoints: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                db.withTransaction {
                    val profile = getOrCreateProfile()
                    val now = System.currentTimeMillis()
                    dao.upsertUserProfile(
                        profile.copy(
                            winningPoints = profile.winningPoints + rewardPoints,
                            updatedAtEpochMs = now
                        )
                    )
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            id = "tx_${UUID.randomUUID()}",
                            userId = uid,
                            type = TransactionType.CONTEST_WIN.name,
                            title = "$gameTitle Skill Bonus",
                            amount = rewardPoints,
                            currency = TransactionCurrency.POINTS.name,
                            fee = 0.0,
                            status = "COMPLETED",
                            createdAtEpochMs = now
                        )
                    )
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun submitWithdrawal(
        source: WithdrawSource,
        provider: WalletProvider,
        accountRef: String,
        amountPoints: Double,
        feePoints: Double
    ): Result<WithdrawalRequest> = withContext(Dispatchers.IO) {
        try {
            val cleanedAccount = accountRef.trim()
            require(cleanedAccount.length in 7..40) {
                "Enter a valid ${provider.displayName} Wallet ID or 10-digit mobile number."
            }
            require(amountPoints >= 25.0) { "Minimum withdrawal is 25." }
            val netAmount = ((amountPoints - feePoints).coerceAtLeast(0.0) * 100.0).toLong() / 100.0
            val currencyName = if (source == WithdrawSource.WINNING_POINTS) {
                TransactionCurrency.POINTS.name
            } else {
                TransactionCurrency.RS.name
            }

            val created = db.withTransaction {
                val profile = getOrCreateProfile()
                val now = System.currentTimeMillis()
                if (source == WithdrawSource.WINNING_POINTS) {
                    if (profile.winningPoints < amountPoints) {
                        throw BusinessValidationException(
                            "Insufficient winning points (${"%.2f".format(profile.winningPoints)} pts available)."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            winningPoints = profile.winningPoints - amountPoints,
                            updatedAtEpochMs = now
                        )
                    )
                } else {
                    if (profile.walletBalanceRs < amountPoints) {
                        throw BusinessValidationException(
                            "Insufficient wallet balance (Rs ${"%.2f".format(profile.walletBalanceRs)} available)."
                        )
                    }
                    dao.upsertUserProfile(
                        profile.copy(
                            walletBalanceRs = profile.walletBalanceRs - amountPoints,
                            updatedAtEpochMs = now
                        )
                    )
                }

                val reqEntity = WithdrawalRequestEntity(
                    id = "wr_${UUID.randomUUID()}",
                    userId = uid,
                    userEmail = "",
                    userName = profile.displayName,
                    adminEmail = ADMIN_APPROVAL_EMAIL,
                    source = source.name,
                    provider = provider.name,
                    accountRef = cleanedAccount,
                    amount = amountPoints,
                    fee = feePoints,
                    netAmount = netAmount,
                    currency = currencyName,
                    status = WithdrawalRequestStatus.PENDING.name,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                )
                dao.insertWithdrawalRequest(reqEntity)

                val txTitle = if (source == WithdrawSource.WINNING_POINTS) {
                    "${provider.displayName} Payout Request ($cleanedAccount)"
                } else {
                    "${provider.displayName} Balance Request ($cleanedAccount)"
                }
                dao.insertTransaction(
                    WalletTransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        userId = uid,
                        type = TransactionType.WITHDRAWAL.name,
                        title = txTitle,
                        amount = amountPoints,
                        currency = currencyName,
                        provider = provider.name,
                        accountRef = cleanedAccount,
                        fee = feePoints,
                        status = "PENDING",
                        createdAtEpochMs = now
                    )
                )
                reqEntity.toModel()
            }
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun decideWithdrawalRequest(
        request: WithdrawalRequest,
        approve: Boolean,
        approverEmail: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!approverEmail.trim().equals(ADMIN_APPROVAL_EMAIL, ignoreCase = true)) {
                throw BusinessValidationException("Only $ADMIN_APPROVAL_EMAIL can approve or reject withdrawals.")
            }
            db.withTransaction {
                val entity = dao.getWithdrawalRequest(request.id)
                    ?: throw BusinessValidationException("Withdrawal request not found.")
                if (entity.status != WithdrawalRequestStatus.PENDING.name) {
                    throw BusinessValidationException("This withdrawal request was already processed.")
                }
                val now = System.currentTimeMillis()
                val nextStatus = if (approve) {
                    WithdrawalRequestStatus.APPROVED.name
                } else {
                    WithdrawalRequestStatus.REJECTED.name
                }
                dao.updateWithdrawalRequest(
                    entity.copy(
                        status = nextStatus,
                        updatedAtEpochMs = now
                    )
                )

                if (approve) {
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            id = "tx_${UUID.randomUUID()}",
                            userId = uid,
                            type = TransactionType.WITHDRAWAL.name,
                            title = "Approved ${request.providerEnum.displayName} Payout (${request.accountRef})",
                            amount = request.amount,
                            currency = request.currency,
                            provider = request.provider,
                            accountRef = request.accountRef,
                            fee = request.fee,
                            status = "COMPLETED",
                            createdAtEpochMs = now
                        )
                    )
                } else {
                    val profile = getOrCreateProfile()
                    if (request.sourceEnum == WithdrawSource.WINNING_POINTS) {
                        dao.upsertUserProfile(
                            profile.copy(
                                winningPoints = profile.winningPoints + request.amount,
                                updatedAtEpochMs = now
                            )
                        )
                    } else {
                        dao.upsertUserProfile(
                            profile.copy(
                                walletBalanceRs = profile.walletBalanceRs + request.amount,
                                updatedAtEpochMs = now
                            )
                        )
                    }
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            id = "tx_${UUID.randomUUID()}",
                            userId = uid,
                            type = if (request.sourceEnum == WithdrawSource.WINNING_POINTS) {
                                TransactionType.CONTEST_WIN.name
                            } else {
                                TransactionType.DEPOSIT.name
                            },
                            title = "Withdrawal Rejected & Refunded (${request.accountRef})",
                            amount = request.amount,
                            currency = request.currency,
                            provider = request.provider,
                            accountRef = request.accountRef,
                            fee = 0.0,
                            status = "COMPLETED",
                            createdAtEpochMs = now
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
