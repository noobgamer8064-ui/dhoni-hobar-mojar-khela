package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class PetType(val labelBn: String) {
    TIGER("বাঘ"),
    CAT("বিড়াল"),
    DOG("কুকুর"),
    ELEPHANT("হাতি"),
    RABBIT("খরগোশ"),
    PANDA("পান্ডা"),
    BIRD("পাখি")
}

enum class PlayerColorOption(val labelBn: String, val color: Color) {
    CRIMSON("লাল", PlayerCrimson),
    ROYAL_BLUE("নীল", PlayerRoyalBlue),
    AMBER_GOLD("সোনালি", PlayerAmberGold),
    VIOLET("বেগুনি", PlayerViolet),
    TEAL("পান্না", PlayerTeal),
    CORAL("কমলা", PlayerCoral)
}

enum class GameMode(val labelBn: String, val subtitleBn: String) {
    PASS_AND_PLAY("পাস অ্যান্ড প্লে", "একই ফোনে ২–৬ জন বন্ধু"),
    SOLO_VS_AI("সোলো বনাম এআই", "১ জন মানুষ + ১–৫টি বট")
}

enum class AiDifficulty(val labelBn: String) {
    EASY("সহজ"),
    MEDIUM("মাঝারি"),
    HARD("কঠিন")
}

enum class WinConditionType(val labelBn: String, val subtitleBn: String) {
    ELIMINATION("নির্মূল মোড", "শেষ টিকে থাকা খেলোয়াড় জয়ী"),
    TARGET("টার্গেট মোড", "রাউন্ড সীমা বা লক্ষ্য সম্পদে জয়")
}

enum class TaxRule(val labelBn: String) {
    FLAT_200("ফ্ল্যাট ৳200"),
    TEN_PERCENT("নগদের 10%")
}

enum class ColorGroup(val labelBn: String, val color: Color) {
    LIGHT_BROWN("হালকা বাদামি", GroupLightBrown),
    SKY_BLUE("আকাশি নীল", GroupSkyBlue),
    PINK("গোলাপি", GroupPink),
    ORANGE("কমলা", GroupOrange),
    RED("লাল", GroupRed),
    YELLOW("হলুদ", GroupYellow),
    GREEN("সবুজ", GroupGreen),
    DARK_BLUE("গাঢ় নীল", GroupDarkBlue),
    PURPLE("বেগুনি", GroupPurple)
}

enum class TileType {
    START,
    JAIL,
    REST_HOUSE,
    GO_TO_JAIL,
    PROPERTY,
    STATION,
    UTILITY,
    FORTUNE,
    CHANCE,
    TAX
}

data class BoardTile(
    val index: Int,
    val nameBn: String,
    val shortNameBn: String,
    val type: TileType,
    val colorGroup: ColorGroup? = null,
    val price: Int = 0,
    val houseCost: Int = 0,
    // [base, 1H, 2H, 3H, 4H, Hotel]
    val rents: List<Int> = emptyList()
) {
    val mortgageValue: Int get() = price / 2
    // PDF says 55%–60% of purchase price to redeem; using 55% rounded to nearest 5
    val redeemCost: Int get() = ((price * 0.55) / 5.0).let { kotlin.math.ceil(it) * 5 }.toInt()
    val isPurchasable: Boolean
        get() = type == TileType.PROPERTY || type == TileType.STATION || type == TileType.UTILITY
}

enum class CardDeckType(val labelBn: String) {
    FORTUNE("ভাগ্য পরীক্ষা"),
    CHANCE("সুযোগ গ্রহণ")
}

enum class CardActionType {
    CASH,
    MOVE_TO_START,
    MOVE_TO_JAIL,
    MOVE_TO_NEAREST_STATION,
    MOVE_BACK_3,
    REPAIR,
    JAIL_FREE,
    COLLECT_ALL,
    UTILITY_BUFF
}

data class EventCard(
    val id: String,
    val deckType: CardDeckType,
    val titleBn: String,
    val descriptionBn: String,
    val actionType: CardActionType,
    val amount: Int = 0,
    val perHouseCost: Int = 0,
    val perHotelCost: Int = 0
)

data class PlayerSeatConfig(
    val seatIndex: Int,
    val name: String,
    val isBot: Boolean,
    val pet: PetType,
    val colorOption: PlayerColorOption
)

data class PlayerState(
    val id: Int,
    val name: String,
    val isBot: Boolean,
    val pet: PetType,
    val colorOption: PlayerColorOption,
    val cash: Int,
    val position: Int = 0,
    val isBankrupt: Boolean = false,
    val inJail: Boolean = false,
    val jailTurns: Int = 0,
    val jailFreeCards: Int = 0,
    val hasUtilityDiscount: Boolean = false
)

data class TileOwnership(
    val ownerId: Int,
    val houses: Int = 0, // 0..4, 5 = Hotel
    val isMortgaged: Boolean = false
) {
    val hasHotel: Boolean get() = houses >= 5
}

enum class TurnPhase {
    WAITING_ROLL,
    ROLLING_DICE,
    MOVING_PET,
    RESOLVING_TILE,
    AWAITING_BUY_DECISION,
    AWAITING_CARD_ACK,
    AWAITING_AUCTION,
    AWAITING_TRADE_RESPONSE,
    TURN_READY_TO_END,
    GAME_OVER
}

data class PendingBuyInfo(
    val tileIndex: Int,
    val playerId: Int
)

data class DrawnCardInfo(
    val card: EventCard,
    val playerId: Int
)

data class AuctionState(
    val tileIndex: Int,
    val currentBid: Int,
    val highestBidderId: Int?,
    val activeBidderIds: List<Int>,
    val currentTurnBidderIndex: Int
) {
    val currentBidderId: Int?
        get() = activeBidderIds.getOrNull(currentTurnBidderIndex)
}

data class TradeOffer(
    val fromPlayerId: Int,
    val toPlayerId: Int,
    val offeredTileIndices: Set<Int> = emptySet(),
    val requestedTileIndices: Set<Int> = emptySet(),
    val offeredCash: Int = 0,
    val requestedCash: Int = 0,
    val offeredJailFreeCards: Int = 0,
    val requestedJailFreeCards: Int = 0
)

enum class GameSpeed(val multiplier: Float, val labelBn: String) {
    SLOW(0.5f, "0.5x"),
    NORMAL(1.0f, "1x"),
    FAST(2.0f, "2x");

    val delayFactor: Double get() = 1.0 / multiplier.toDouble()

    fun next(): GameSpeed = when (this) {
        SLOW -> NORMAL
        NORMAL -> FAST
        FAST -> SLOW
    }
}

enum class BigEventType {
    PROPERTY_BOUGHT,
    RENT_PAID,
    BANK_GAIN,
    BANK_LOSS,
    DOUBLE_BONUS,
    GO_TO_JAIL,
    AUCTION_WON,
    TRADE_DONE,
    BANKRUPT
}

data class BigEventPopup(
    val id: Long,
    val type: BigEventType,
    val titleBn: String,
    val subtitleBn: String,
    val amount: Int? = null,
    val isGain: Boolean? = null,
    val accentColor: Color,
    val badgeTextBn: String? = null
)

data class FlyingMoneyEvent(
    val id: Long,
    val amount: Int,
    val isGain: Boolean,
    val labelBn: String,
    val playerId: Int
)

data class BuildEffectEvent(
    val id: Long,
    val tileIndex: Int,
    val isHotel: Boolean
)

data class GameLogEntry(
    val id: Long,
    val textBn: String,
    val accentColor: Color? = null,
    val roundNumber: Int = 1
)

data class LobbyState(
    val gameMode: GameMode = GameMode.SOLO_VS_AI,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val winCondition: WinConditionType = WinConditionType.ELIMINATION,
    val roundLimit: Int = 25,
    val targetNetWorth: Int = 4500,
    val startingCash: Int = 2000,
    val taxRule: TaxRule = TaxRule.FLAT_200,
    val soundEnabled: Boolean = true,
    val gameSpeed: GameSpeed = GameSpeed.NORMAL,
    val seats: List<PlayerSeatConfig> = defaultSeats()
) {
    companion object {
        fun defaultSeats(): List<PlayerSeatConfig> = listOf(
            PlayerSeatConfig(0, "আপনি", false, PetType.TIGER, PlayerColorOption.CRIMSON),
            PlayerSeatConfig(1, "বট ১", true, PetType.ELEPHANT, PlayerColorOption.ROYAL_BLUE),
            PlayerSeatConfig(2, "বট ২", true, PetType.PANDA, PlayerColorOption.AMBER_GOLD),
            PlayerSeatConfig(3, "বট ৩", true, PetType.RABBIT, PlayerColorOption.VIOLET)
        )
    }
}

data class GameState(
    val tiles: List<BoardTile> = BoardData.tiles,
    val players: List<PlayerState> = emptyList(),
    val ownership: Map<Int, TileOwnership> = emptyMap(),
    val currentPlayerIndex: Int = 0,
    val roundNumber: Int = 1,
    val turnPhase: TurnPhase = TurnPhase.WAITING_ROLL,
    val die1: Int = 1,
    val die2: Int = 1,
    val doublesCount: Int = 0,
    val bonusTurnAvailable: Boolean = false,
    val showDoublesBanner: Boolean = false,
    val lastMovePath: List<Int> = emptyList(),
    val fortuneDeck: List<EventCard> = emptyList(),
    val chanceDeck: List<EventCard> = emptyList(),
    val pendingBuy: PendingBuyInfo? = null,
    val drawnCard: DrawnCardInfo? = null,
    val auction: AuctionState? = null,
    val pendingTrade: TradeOffer? = null,
    val selectedTileIndex: Int? = null,
    val statusBannerBn: String = "",
    val logs: List<GameLogEntry> = emptyList(),
    val flyingMoneyEvents: List<FlyingMoneyEvent> = emptyList(),
    val buildEffects: List<BuildEffectEvent> = emptyList(),
    val activeBigEvent: BigEventPopup? = null,
    val winnerId: Int? = null,
    val winReasonBn: String = "",
    // Match config snapshot
    val gameMode: GameMode = GameMode.SOLO_VS_AI,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val winCondition: WinConditionType = WinConditionType.ELIMINATION,
    val roundLimit: Int = 25,
    val targetNetWorth: Int = 4500,
    val taxRule: TaxRule = TaxRule.FLAT_200,
    val soundEnabled: Boolean = true,
    val gameSpeed: GameSpeed = GameSpeed.NORMAL
) {
    val activePlayer: PlayerState?
        get() = players.getOrNull(currentPlayerIndex)
    val diceTotal: Int get() = die1 + die2
    val isDoubles: Boolean get() = die1 == die2
}
