package com.example.network

import androidx.compose.ui.graphics.Color
import com.example.game.*
import com.example.ui.theme.*
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object WifiJson {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val hostEnvelopeAdapter = moshi.adapter(HostEnvelope::class.java)
    val clientEnvelopeAdapter = moshi.adapter(ClientEnvelope::class.java)
    val gameStateDtoAdapter = moshi.adapter(GameStateDto::class.java)
}

enum class ClientMessageType {
    JOIN_REQUEST,
    PROFILE_UPDATE,
    CLIENT_ACTION,
    PING
}

enum class RemoteActionType {
    ROLL_DICE,
    END_TURN,
    BUY_PROPERTY,
    SKIP_BUY,
    AUCTION_BID,
    AUCTION_PASS,
    ACK_CARD,
    PAY_BAIL,
    USE_JAIL_FREE,
    BUILD_HOUSE,
    SELL_HOUSE,
    MORTGAGE,
    REDEEM,
    SELL_TO_BANK,
    PROPOSE_TRADE,
    RESPOND_TRADE,
    DISMISS_BIG_EVENT
}

@JsonClass(generateAdapter = true)
data class TradeOfferDto(
    val fromPlayerId: Int,
    val toPlayerId: Int,
    val offeredTileIndices: List<Int>,
    val requestedTileIndices: List<Int>,
    val offeredCash: Int,
    val requestedCash: Int,
    val offeredJailFreeCards: Int,
    val requestedJailFreeCards: Int
)

@JsonClass(generateAdapter = true)
data class ClientEnvelope(
    val type: ClientMessageType,
    val clientId: String,
    val playerName: String = "",
    val petName: String = "",
    val colorName: String = "",
    val actionId: String = "",
    val actionType: RemoteActionType? = null,
    val tileIndex: Int? = null,
    val amount: Int? = null,
    val acceptTrade: Boolean? = null,
    val tradeOffer: TradeOfferDto? = null
)

enum class HostMessageType {
    JOIN_ACCEPTED,
    JOIN_REJECTED,
    LOBBY_SYNC,
    STATE_SYNC,
    HOST_PAUSED
}

@JsonClass(generateAdapter = true)
data class SeatConfigDto(
    val seatIndex: Int,
    val name: String,
    val isBot: Boolean,
    val petName: String,
    val colorName: String,
    val clientId: String,
    val connectionStatus: String
)

@JsonClass(generateAdapter = true)
data class LobbySyncDto(
    val roomName: String,
    val hostName: String,
    val seats: List<SeatConfigDto>,
    val startingCash: Int,
    val winConditionName: String,
    val roundLimit: Int,
    val targetNetWorth: Int,
    val taxRuleName: String,
    val aiDifficultyName: String,
    val gameSpeedName: String,
    val inGame: Boolean
)

@JsonClass(generateAdapter = true)
data class PlayerStateDto(
    val id: Int,
    val name: String,
    val isBot: Boolean,
    val petName: String,
    val colorName: String,
    val cash: Int,
    val position: Int,
    val isBankrupt: Boolean,
    val inJail: Boolean,
    val jailTurns: Int,
    val jailFreeCards: Int,
    val hasUtilityDiscount: Boolean,
    val clientId: String,
    val connectionStatus: String
)

@JsonClass(generateAdapter = true)
data class OwnershipDto(
    val tileIndex: Int,
    val ownerId: Int,
    val houses: Int,
    val isMortgaged: Boolean
)

@JsonClass(generateAdapter = true)
data class AuctionDto(
    val tileIndex: Int,
    val currentBid: Int,
    val highestBidderId: Int?,
    val activeBidderIds: List<Int>,
    val currentTurnBidderIndex: Int
)

@JsonClass(generateAdapter = true)
data class LogEntryDto(
    val id: Long,
    val textBn: String,
    val colorHex: Int?,
    val roundNumber: Int
)

@JsonClass(generateAdapter = true)
data class BigEventDto(
    val id: Long,
    val typeName: String,
    val titleBn: String,
    val subtitleBn: String,
    val amount: Int?,
    val isGain: Boolean?,
    val colorHex: Int,
    val badgeTextBn: String?
)

@JsonClass(generateAdapter = true)
data class FlyingMoneyDto(
    val id: Long,
    val amount: Int,
    val isGain: Boolean,
    val labelBn: String,
    val playerId: Int
)

@JsonClass(generateAdapter = true)
data class BuildEffectDto(
    val id: Long,
    val tileIndex: Int,
    val isHotel: Boolean
)

@JsonClass(generateAdapter = true)
data class GameStateDto(
    val players: List<PlayerStateDto>,
    val ownership: List<OwnershipDto>,
    val currentPlayerIndex: Int,
    val roundNumber: Int,
    val turnPhaseName: String,
    val die1: Int,
    val die2: Int,
    val doublesCount: Int,
    val bonusTurnAvailable: Boolean,
    val showDoublesBanner: Boolean,
    val lastMovePath: List<Int>,
    val fortuneDeckIds: List<String>,
    val chanceDeckIds: List<String>,
    val pendingBuyTileIndex: Int?,
    val pendingBuyPlayerId: Int?,
    val drawnCardId: String?,
    val drawnCardDeckName: String?,
    val drawnCardPlayerId: Int?,
    val auction: AuctionDto?,
    val pendingTrade: TradeOfferDto?,
    val statusBannerBn: String,
    val logs: List<LogEntryDto>,
    val flyingMoneyEvents: List<FlyingMoneyDto>,
    val buildEffects: List<BuildEffectDto>,
    val activeBigEvent: BigEventDto?,
    val winnerId: Int?,
    val winReasonBn: String,
    val gameModeName: String,
    val aiDifficultyName: String,
    val winConditionName: String,
    val roundLimit: Int,
    val targetNetWorth: Int,
    val taxRuleName: String,
    val gameSpeedName: String,
    val isHostPaused: Boolean
)

@JsonClass(generateAdapter = true)
data class HostEnvelope(
    val type: HostMessageType,
    val assignedSeatIndex: Int? = null,
    val clientId: String? = null,
    val reasonBn: String? = null,
    val lobby: LobbySyncDto? = null,
    val state: GameStateDto? = null,
    val paused: Boolean? = null
)

// -----------------------------------------------------------------------------
// Mapping Helpers
// -----------------------------------------------------------------------------

fun TradeOffer.toDto(): TradeOfferDto = TradeOfferDto(
    fromPlayerId = fromPlayerId,
    toPlayerId = toPlayerId,
    offeredTileIndices = offeredTileIndices.toList(),
    requestedTileIndices = requestedTileIndices.toList(),
    offeredCash = offeredCash,
    requestedCash = requestedCash,
    offeredJailFreeCards = offeredJailFreeCards,
    requestedJailFreeCards = requestedJailFreeCards
)

fun TradeOfferDto.toDomain(): TradeOffer = TradeOffer(
    fromPlayerId = fromPlayerId,
    toPlayerId = toPlayerId,
    offeredTileIndices = offeredTileIndices.toSet(),
    requestedTileIndices = requestedTileIndices.toSet(),
    offeredCash = offeredCash,
    requestedCash = requestedCash,
    offeredJailFreeCards = offeredJailFreeCards,
    requestedJailFreeCards = requestedJailFreeCards
)

fun PlayerSeatConfig.toDto(): SeatConfigDto = SeatConfigDto(
    seatIndex = seatIndex,
    name = name,
    isBot = isBot,
    petName = pet.name,
    colorName = colorOption.name,
    clientId = clientId,
    connectionStatus = connectionStatus.name
)

fun SeatConfigDto.toDomain(): PlayerSeatConfig = PlayerSeatConfig(
    seatIndex = seatIndex,
    name = name,
    isBot = isBot,
    pet = runCatching { PetType.valueOf(petName) }.getOrDefault(PetType.TIGER),
    colorOption = runCatching { PlayerColorOption.valueOf(colorName) }.getOrDefault(PlayerColorOption.CRIMSON),
    clientId = clientId,
    connectionStatus = runCatching { ConnectionStatus.valueOf(connectionStatus) }.getOrDefault(ConnectionStatus.CONNECTED)
)

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f).toInt().coerceIn(0, 255)
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

fun GameState.toDto(): GameStateDto = GameStateDto(
    players = players.map {
        PlayerStateDto(
            id = it.id,
            name = it.name,
            isBot = it.isBot,
            petName = it.pet.name,
            colorName = it.colorOption.name,
            cash = it.cash,
            position = it.position,
            isBankrupt = it.isBankrupt,
            inJail = it.inJail,
            jailTurns = it.jailTurns,
            jailFreeCards = it.jailFreeCards,
            hasUtilityDiscount = it.hasUtilityDiscount,
            clientId = it.clientId,
            connectionStatus = it.connectionStatus.name
        )
    },
    ownership = ownership.map { (idx, own) ->
        OwnershipDto(idx, own.ownerId, own.houses, own.isMortgaged)
    },
    currentPlayerIndex = currentPlayerIndex,
    roundNumber = roundNumber,
    turnPhaseName = turnPhase.name,
    die1 = die1,
    die2 = die2,
    doublesCount = doublesCount,
    bonusTurnAvailable = bonusTurnAvailable,
    showDoublesBanner = showDoublesBanner,
    lastMovePath = lastMovePath,
    fortuneDeckIds = fortuneDeck.map { it.id },
    chanceDeckIds = chanceDeck.map { it.id },
    pendingBuyTileIndex = pendingBuy?.tileIndex,
    pendingBuyPlayerId = pendingBuy?.playerId,
    drawnCardId = drawnCard?.card?.id,
    drawnCardDeckName = drawnCard?.card?.deckType?.name,
    drawnCardPlayerId = drawnCard?.playerId,
    auction = auction?.let {
        AuctionDto(
            it.tileIndex,
            it.currentBid,
            it.highestBidderId,
            it.activeBidderIds,
            it.currentTurnBidderIndex
        )
    },
    pendingTrade = pendingTrade?.toDto(),
    statusBannerBn = statusBannerBn,
    logs = logs.take(40).map {
        LogEntryDto(it.id, it.textBn, it.accentColor?.toArgbInt(), it.roundNumber)
    },
    flyingMoneyEvents = flyingMoneyEvents.map {
        FlyingMoneyDto(it.id, it.amount, it.isGain, it.labelBn, it.playerId)
    },
    buildEffects = buildEffects.map {
        BuildEffectDto(it.id, it.tileIndex, it.isHotel)
    },
    activeBigEvent = activeBigEvent?.let {
        BigEventDto(
            it.id,
            it.type.name,
            it.titleBn,
            it.subtitleBn,
            it.amount,
            it.isGain,
            it.accentColor.toArgbInt(),
            it.badgeTextBn
        )
    },
    winnerId = winnerId,
    winReasonBn = winReasonBn,
    gameModeName = gameMode.name,
    aiDifficultyName = aiDifficulty.name,
    winConditionName = winCondition.name,
    roundLimit = roundLimit,
    targetNetWorth = targetNetWorth,
    taxRuleName = taxRule.name,
    gameSpeedName = gameSpeed.name,
    isHostPaused = isHostPaused
)

fun GameStateDto.toDomain(
    localPlayerId: Int,
    wifiRole: WifiSessionRole,
    soundEnabled: Boolean,
    selectedTileIndex: Int?
): GameState {
    val allCards = (BoardData.fortuneCards + BoardData.chanceCards).associateBy { it.id }
    val drawnCardObj = drawnCardId?.let { allCards[it] }
    val drawnInfo = if (drawnCardObj != null && drawnCardPlayerId != null) {
        DrawnCardInfo(drawnCardObj, drawnCardPlayerId)
    } else null

    val pendingBuyInfo = if (pendingBuyTileIndex != null && pendingBuyPlayerId != null) {
        PendingBuyInfo(pendingBuyTileIndex, pendingBuyPlayerId)
    } else null

    return GameState(
        tiles = BoardData.tiles,
        players = players.map {
            PlayerState(
                id = it.id,
                name = it.name,
                isBot = it.isBot,
                pet = runCatching { PetType.valueOf(it.petName) }.getOrDefault(PetType.TIGER),
                colorOption = runCatching { PlayerColorOption.valueOf(it.colorName) }.getOrDefault(PlayerColorOption.CRIMSON),
                cash = it.cash,
                position = it.position,
                isBankrupt = it.isBankrupt,
                inJail = it.inJail,
                jailTurns = it.jailTurns,
                jailFreeCards = it.jailFreeCards,
                hasUtilityDiscount = it.hasUtilityDiscount,
                clientId = it.clientId,
                connectionStatus = runCatching { ConnectionStatus.valueOf(it.connectionStatus) }.getOrDefault(ConnectionStatus.CONNECTED)
            )
        },
        ownership = ownership.associate { it.tileIndex to TileOwnership(it.ownerId, it.houses, it.isMortgaged) },
        currentPlayerIndex = currentPlayerIndex,
        roundNumber = roundNumber,
        turnPhase = runCatching { TurnPhase.valueOf(turnPhaseName) }.getOrDefault(TurnPhase.WAITING_ROLL),
        die1 = die1,
        die2 = die2,
        doublesCount = doublesCount,
        bonusTurnAvailable = bonusTurnAvailable,
        showDoublesBanner = showDoublesBanner,
        lastMovePath = lastMovePath,
        fortuneDeck = fortuneDeckIds.mapNotNull { allCards[it] }.ifEmpty { BoardData.fortuneCards },
        chanceDeck = chanceDeckIds.mapNotNull { allCards[it] }.ifEmpty { BoardData.chanceCards },
        pendingBuy = pendingBuyInfo,
        drawnCard = drawnInfo,
        auction = auction?.let {
            AuctionState(
                it.tileIndex,
                it.currentBid,
                it.highestBidderId,
                it.activeBidderIds,
                it.currentTurnBidderIndex
            )
        },
        pendingTrade = pendingTrade?.toDomain(),
        selectedTileIndex = selectedTileIndex,
        statusBannerBn = statusBannerBn,
        logs = logs.map {
            GameLogEntry(it.id, it.textBn, it.colorHex?.let { argb -> Color(argb) }, it.roundNumber)
        },
        flyingMoneyEvents = flyingMoneyEvents.map {
            FlyingMoneyEvent(it.id, it.amount, it.isGain, it.labelBn, it.playerId)
        },
        buildEffects = buildEffects.map {
            BuildEffectEvent(it.id, it.tileIndex, it.isHotel)
        },
        activeBigEvent = activeBigEvent?.let {
            BigEventPopup(
                id = it.id,
                type = runCatching { BigEventType.valueOf(it.typeName) }.getOrDefault(BigEventType.BANK_GAIN),
                titleBn = it.titleBn,
                subtitleBn = it.subtitleBn,
                amount = it.amount,
                isGain = it.isGain,
                accentColor = Color(it.colorHex),
                badgeTextBn = it.badgeTextBn
            )
        },
        winnerId = winnerId,
        winReasonBn = winReasonBn,
        gameMode = runCatching { GameMode.valueOf(gameModeName) }.getOrDefault(GameMode.JOIN_WIFI),
        aiDifficulty = runCatching { AiDifficulty.valueOf(aiDifficultyName) }.getOrDefault(AiDifficulty.MEDIUM),
        winCondition = runCatching { WinConditionType.valueOf(winConditionName) }.getOrDefault(WinConditionType.ELIMINATION),
        roundLimit = roundLimit,
        targetNetWorth = targetNetWorth,
        taxRule = runCatching { TaxRule.valueOf(taxRuleName) }.getOrDefault(TaxRule.FLAT_200),
        soundEnabled = soundEnabled,
        gameSpeed = runCatching { GameSpeed.valueOf(gameSpeedName) }.getOrDefault(GameSpeed.NORMAL),
        localPlayerId = localPlayerId,
        wifiRole = wifiRole,
        isHostPaused = isHostPaused,
        hostDisconnected = false
    )
}
