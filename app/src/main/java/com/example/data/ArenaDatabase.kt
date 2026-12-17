package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.model.ADMIN_APPROVAL_EMAIL
import com.example.model.FreeFireRoom
import com.example.model.LOCAL_PLAYER_ID
import com.example.model.SkillContest
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.model.WithdrawalRequest
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String = LOCAL_PLAYER_ID,
    val displayName: String = "ArenaPlayer",
    val freeFireUid: String = "",
    val walletBalanceRs: Double = 0.0,
    val freePoints: Long = 0L,
    val winningPoints: Double = 0.0,
    val lastClaimEpochMs: Long = 0L,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    fun toModel(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        freeFireUid = freeFireUid,
        walletBalanceRs = walletBalanceRs,
        freePoints = freePoints,
        winningPoints = winningPoints,
        lastClaimEpochMs = lastClaimEpochMs,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val amount: Double,
    val currency: String,
    val provider: String? = null,
    val accountRef: String? = null,
    val fee: Double = 0.0,
    val status: String = "COMPLETED",
    val createdAtEpochMs: Long
) {
    fun toModel(): WalletTransaction = WalletTransaction(
        id = id,
        userId = userId,
        type = type,
        title = title,
        amount = amount,
        currency = currency,
        provider = provider,
        accountRef = accountRef,
        fee = fee,
        status = status,
        createdAtEpochMs = createdAtEpochMs
    )
}

@Entity(tableName = "skill_contests")
data class SkillContestEntity(
    @PrimaryKey val id: String,
    val creatorId: String,
    val creatorName: String,
    val gameId: String,
    val gameTitle: String,
    val entryType: String,
    val entryFee: Double,
    val topPrize: Double,
    val howToWin: String,
    val maxPlayers: Int,
    val currentPlayers: Int,
    val participantIdsCsv: String,
    val inviteCode: String,
    val status: String,
    val endsAtEpochMs: Long,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toModel(): SkillContest = SkillContest(
        id = id,
        creatorId = creatorId,
        creatorName = creatorName,
        gameId = gameId,
        gameTitle = gameTitle,
        entryType = entryType,
        entryFee = entryFee,
        topPrize = topPrize,
        howToWin = howToWin,
        maxPlayers = maxPlayers,
        currentPlayers = currentPlayers,
        participantIds = participantIdsCsv.split(",").filter { it.isNotBlank() },
        inviteCode = inviteCode,
        status = status,
        endsAtEpochMs = endsAtEpochMs,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

@Entity(tableName = "free_fire_rooms")
data class FreeFireRoomEntity(
    @PrimaryKey val id: String,
    val creatorId: String,
    val creatorHandle: String,
    val roomCategory: String,
    val modeTitle: String,
    val formatLabel: String,
    val entryType: String,
    val entryPoints: Double,
    val prizePoints: Double,
    val maxPlayers: Int,
    val currentPlayers: Int,
    val participantIdsCsv: String,
    val status: String,
    val roomCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toModel(): FreeFireRoom = FreeFireRoom(
        id = id,
        creatorId = creatorId,
        creatorHandle = creatorHandle,
        roomCategory = roomCategory,
        modeTitle = modeTitle,
        formatLabel = formatLabel,
        entryType = entryType,
        entryPoints = entryPoints,
        prizePoints = prizePoints,
        maxPlayers = maxPlayers,
        currentPlayers = currentPlayers,
        participantIds = participantIdsCsv.split(",").filter { it.isNotBlank() },
        status = status,
        roomCode = roomCode,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

@Entity(tableName = "withdrawal_requests")
data class WithdrawalRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userEmail: String = "",
    val userName: String = "ArenaPlayer",
    val adminEmail: String = ADMIN_APPROVAL_EMAIL,
    val source: String,
    val provider: String,
    val accountRef: String,
    val amount: Double,
    val fee: Double,
    val netAmount: Double,
    val currency: String,
    val status: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    fun toModel(): WithdrawalRequest = WithdrawalRequest(
        id = id,
        userId = userId,
        userEmail = userEmail,
        userName = userName,
        adminEmail = adminEmail,
        source = source,
        provider = provider,
        accountRef = accountRef,
        amount = amount,
        fee = fee,
        netAmount = netAmount,
        currency = currency,
        status = status,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

@Dao
interface ArenaDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeUserProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getUserProfile(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY createdAtEpochMs DESC LIMIT 30")
    fun observeTransactions(userId: String): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE id = :txId LIMIT 1")
    suspend fun getTransactionById(txId: String): WalletTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(tx: WalletTransactionEntity)

    @Query("SELECT * FROM skill_contests WHERE status = 'OPEN' ORDER BY endsAtEpochMs ASC")
    fun observeOpenContests(): Flow<List<SkillContestEntity>>

    @Query("SELECT * FROM skill_contests ORDER BY createdAtEpochMs DESC")
    fun observeAllContests(): Flow<List<SkillContestEntity>>

    @Query("SELECT * FROM skill_contests WHERE id = :contestId LIMIT 1")
    suspend fun getContest(contestId: String): SkillContestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContest(contest: SkillContestEntity)

    @Update
    suspend fun updateContest(contest: SkillContestEntity)

    @Query("SELECT * FROM free_fire_rooms WHERE status = 'OPEN' ORDER BY prizePoints DESC")
    fun observeOpenFreeFireRooms(): Flow<List<FreeFireRoomEntity>>

    @Query("SELECT * FROM free_fire_rooms ORDER BY createdAtEpochMs DESC")
    fun observeAllFreeFireRooms(): Flow<List<FreeFireRoomEntity>>

    @Query("SELECT * FROM free_fire_rooms WHERE id = :roomId LIMIT 1")
    suspend fun getFreeFireRoom(roomId: String): FreeFireRoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFreeFireRoom(room: FreeFireRoomEntity)

    @Update
    suspend fun updateFreeFireRoom(room: FreeFireRoomEntity)

    @Query("SELECT * FROM withdrawal_requests WHERE userId = :userId ORDER BY createdAtEpochMs DESC")
    fun observeMyWithdrawalRequests(userId: String): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests WHERE status = 'PENDING' ORDER BY createdAtEpochMs DESC")
    fun observePendingWithdrawalRequests(): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests WHERE id = :requestId LIMIT 1")
    suspend fun getWithdrawalRequest(requestId: String): WithdrawalRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawalRequest(request: WithdrawalRequestEntity)

    @Update
    suspend fun updateWithdrawalRequest(request: WithdrawalRequestEntity)
}

@Database(
    entities = [
        UserProfileEntity::class,
        WalletTransactionEntity::class,
        SkillContestEntity::class,
        FreeFireRoomEntity::class,
        WithdrawalRequestEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ArenaDatabase : RoomDatabase() {
    abstract fun arenaDao(): ArenaDao

    companion object {
        @Volatile
        private var INSTANCE: ArenaDatabase? = null

        fun getInstance(context: Context): ArenaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArenaDatabase::class.java,
                    "arenamint_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
