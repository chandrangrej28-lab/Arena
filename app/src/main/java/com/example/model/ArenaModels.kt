package com.example.model

const val LOCAL_PLAYER_ID = "local_player"
const val ADMIN_APPROVAL_EMAIL = "chandrangrej28@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TransactionType(val label: String) {
    DEPOSIT("Deposit"),
    CLAIM_POINTS("Free Claim"),
    CONTEST_ENTRY("Contest Entry"),
    CONTEST_WIN("Contest Win"),
    WITHDRAWAL("Withdrawal");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: DEPOSIT
    }
}

enum class TransactionCurrency {
    RS,
    POINTS;

    companion object {
        fun fromRaw(raw: String): TransactionCurrency =
            entries.firstOrNull { it.name == raw } ?: POINTS
    }
}

enum class EntryType(val badge: String) {
    PAID("PAID"),
    FREE_POINTS("FREE POINTS");

    companion object {
        fun fromRaw(raw: String): EntryType =
            entries.firstOrNull { it.name == raw } ?: FREE_POINTS
    }
}

enum class ContestStatus(val label: String) {
    OPEN("Joining now"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): ContestStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class RoomCategory(val label: String) {
    CS_ROOM("CS Rooms"),
    FULL_MAP("Full Map Rooms");

    companion object {
        fun fromRaw(raw: String): RoomCategory =
            entries.firstOrNull { it.name == raw } ?: CS_ROOM
    }
}

enum class RoomStatus(val label: String) {
    OPEN("OPEN"),
    FULL("FULL"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromRaw(raw: String): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class WalletProvider(val displayName: String) {
    ESEWA("eSewa"),
    KHALTI("Khalti"),
    MYPAY("MyPay")
}

enum class WithdrawSource(val label: String) {
    WINNING_POINTS("Winning Points"),
    WALLET_BALANCE("Wallet Balance (Rs)")
}

enum class WithdrawalRequestStatus(val label: String) {
    PENDING("Pending Admin Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected & Refunded");

    companion object {
        fun fromRaw(raw: String): WithdrawalRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class WithdrawalRequest(
    val id: String = "",
    val userId: String = LOCAL_PLAYER_ID,
    val userEmail: String = "",
    val userName: String = "ArenaPlayer",
    val adminEmail: String = ADMIN_APPROVAL_EMAIL,
    val source: String = WithdrawSource.WINNING_POINTS.name,
    val provider: String = WalletProvider.ESEWA.name,
    val accountRef: String = "",
    val amount: Double = 0.0,
    val fee: Double = 0.0,
    val netAmount: Double = 0.0,
    val currency: String = TransactionCurrency.POINTS.name,
    val status: String = WithdrawalRequestStatus.PENDING.name,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    val statusEnum: WithdrawalRequestStatus get() = WithdrawalRequestStatus.fromRaw(status)
    val sourceEnum: WithdrawSource get() = WithdrawSource.entries.firstOrNull { it.name == source } ?: WithdrawSource.WINNING_POINTS
    val providerEnum: WalletProvider get() = WalletProvider.entries.firstOrNull { it.name == provider } ?: WalletProvider.ESEWA
    val currencyEnum: TransactionCurrency get() = TransactionCurrency.fromRaw(currency)
}

data class UserProfile(
    val id: String = LOCAL_PLAYER_ID,
    val userId: String = LOCAL_PLAYER_ID,
    val displayName: String = "ArenaPlayer",
    val freeFireUid: String = "",
    val walletBalanceRs: Double = 0.0,
    val freePoints: Long = 0L,
    val winningPoints: Double = 0.0,
    val lastClaimEpochMs: Long = 0L,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

data class WalletTransaction(
    val id: String = "",
    val userId: String = LOCAL_PLAYER_ID,
    val type: String = TransactionType.DEPOSIT.name,
    val title: String = "",
    val amount: Double = 0.0,
    val currency: String = TransactionCurrency.RS.name,
    val provider: String? = null,
    val accountRef: String? = null,
    val fee: Double = 0.0,
    val status: String = "COMPLETED",
    val createdAtEpochMs: Long = 0L
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
    val currencyEnum: TransactionCurrency get() = TransactionCurrency.fromRaw(currency)
}

data class SkillContest(
    val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val gameId: String = "",
    val gameTitle: String = "",
    val entryType: String = EntryType.FREE_POINTS.name,
    val entryFee: Double = 0.0,
    val topPrize: Double = 0.0,
    val howToWin: String = "",
    val maxPlayers: Int = 2,
    val currentPlayers: Int = 1,
    val participantIds: List<String> = emptyList(),
    val inviteCode: String = "",
    val status: String = ContestStatus.OPEN.name,
    val endsAtEpochMs: Long = 0L,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    val entryTypeEnum: EntryType get() = EntryType.fromRaw(entryType)
    val statusEnum: ContestStatus get() = ContestStatus.fromRaw(status)
}

data class FreeFireRoom(
    val id: String = "",
    val creatorId: String = "",
    val creatorHandle: String = "",
    val roomCategory: String = RoomCategory.CS_ROOM.name,
    val modeTitle: String = "",
    val formatLabel: String = "",
    val entryType: String = EntryType.PAID.name,
    val entryPoints: Double = 0.0,
    val prizePoints: Double = 0.0,
    val maxPlayers: Int = 2,
    val currentPlayers: Int = 1,
    val participantIds: List<String> = emptyList(),
    val status: String = RoomStatus.OPEN.name,
    val roomCode: String = "",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    val categoryEnum: RoomCategory get() = RoomCategory.fromRaw(roomCategory)
    val entryTypeEnum: EntryType get() = EntryType.fromRaw(entryType)
    val statusEnum: RoomStatus get() = RoomStatus.fromRaw(status)
}

enum class MiniGameKind {
    KNIFE_UP,
    EIGHT_BALL_TARGET,
    CARROM_FLICK,
    RAIL_RUSH_DODGE,
    MATCH_PREVIEW
}

data class SkillGame(
    val id: String,
    val title: String,
    val subtitle: String,
    val playersRange: String,
    val durationFormat: String,
    val howToWin: String,
    val rules: List<String>,
    val miniGameKind: MiniGameKind
)

object EightGamesCatalog {
    val games: List<SkillGame> = listOf(
        SkillGame(
            id = "rail_rush_3d",
            title = "Rail Rush 3D",
            subtitle = "High-speed track lane switcher",
            playersRange = "2 to 8 players",
            durationFormat = "2 minutes",
            howToWin = "Dodge barriers, collect gold mints, and post the highest run score.",
            rules = listOf(
                "Switch across 3 rail tracks by tapping Left or Right before barriers hit.",
                "Collect gold mint tokens for +10 bonus score and speed multiplier.",
                "Each collision ends your attempt; highest score when the 2-minute clock ends wins."
            ),
            miniGameKind = MiniGameKind.RAIL_RUSH_DODGE
        ),
        SkillGame(
            id = "hill_rush",
            title = "Hill Rush",
            subtitle = "Precision throttle & crest balance",
            playersRange = "2 to 6 players",
            durationFormat = "90 seconds",
            howToWin = "Reach the farthest checkpoint without flipping over steep crests.",
            rules = listOf(
                "Manage speed on climbs and smooth landings on steep drops.",
                "Collect fuel cells every 250m to extend your run.",
                "Player with maximum distance traveled in 90 seconds wins."
            ),
            miniGameKind = MiniGameKind.MATCH_PREVIEW
        ),
        SkillGame(
            id = "8_ball_pool",
            title = "8-Ball Pool",
            subtitle = "Precision cue angle & pocket duels",
            playersRange = "2 players",
            durationFormat = "15 second shots",
            howToWin = "Pot your assigned target balls cleanly and sink the 8-ball on the final shot.",
            rules = listOf(
                "Each player gets 15 seconds per shot—timeout forfeits ball-in-hand.",
                "Sinking the cue ball awards your opponent free placement.",
                "Sink the 8-ball last to win the contest prize."
            ),
            miniGameKind = MiniGameKind.EIGHT_BALL_TARGET
        ),
        SkillGame(
            id = "carrom_freestyle",
            title = "Carrom Freestyle",
            subtitle = "Striker flick & queen cover",
            playersRange = "2 to 4 players",
            durationFormat = "3 minutes",
            howToWin = "Score the most points before the 3-minute timer expires (Queen = +50).",
            rules = listOf(
                "Line up your striker along the baseline and release to pocket coins.",
                "White/Black coins score +20/+10 points; Red Queen scores +50 when covered.",
                "Pocketing the striker deducts 10 points."
            ),
            miniGameKind = MiniGameKind.CARROM_FLICK
        ),
        SkillGame(
            id = "knife_up",
            title = "Knife Up",
            subtitle = "Rotating timber target precision",
            playersRange = "2 to 8 players",
            durationFormat = "60 seconds",
            howToWin = "Land the maximum knives on the spinning target without colliding.",
            rules = listOf(
                "Tap anywhere to throw a knife upward into the spinning mint target.",
                "Never hit a knife already embedded on the wheel.",
                "Hit bonus apple orbs for +5 score; highest score in 60 seconds takes the pot."
            ),
            miniGameKind = MiniGameKind.KNIFE_UP
        ),
        SkillGame(
            id = "ludo_blitz",
            title = "Ludo Blitz",
            subtitle = "Rapid-fire 4-minute board sprint",
            playersRange = "2 to 4 players",
            durationFormat = "4 minutes",
            howToWin = "Accumulate the highest token travel & capture score in 4 minutes.",
            rules = listOf(
                "All tokens start open for fast-paced tactical movement.",
                "Capturing an opponent token grants +25 bonus points and an extra roll.",
                "Home-base arrival multiplies that token's score by 2x."
            ),
            miniGameKind = MiniGameKind.MATCH_PREVIEW
        ),
        SkillGame(
            id = "archery_pro",
            title = "Archery Pro",
            subtitle = "Wind-compensated bullseye duel",
            playersRange = "2 players",
            durationFormat = "5 arrows",
            howToWin = "Outscore your rival across 5 timed wind-adjusted shots.",
            rules = listOf(
                "Check wind speed and direction before releasing your draw.",
                "Center bullseye awards 10 points; inner rings award 9 down to 5.",
                "Sudden-death single arrow tie-breaker if scores match."
            ),
            miniGameKind = MiniGameKind.MATCH_PREVIEW
        ),
        SkillGame(
            id = "cricket_clash",
            title = "Cricket Clash",
            subtitle = "Super-over timing showdown",
            playersRange = "2 players",
            durationFormat = "1 over (6 balls)",
            howToWin = "Score more runs than your opponent in a 6-ball Super Over.",
            rules = listOf(
                "Time your swing inside the sweet spot for boundaries and sixes.",
                "Wicket loss deducts 4 runs in ArenaMint Super Over scoring.",
                "Highest total after 6 deliveries claims the match reward."
            ),
            miniGameKind = MiniGameKind.MATCH_PREVIEW
        )
    )

    fun byId(gameId: String): SkillGame =
        games.firstOrNull { it.id == gameId } ?: games.first()
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timestampLabel: String,
    val isUnread: Boolean = true
)
