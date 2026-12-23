package com.example.game

import kotlin.math.roundToInt

object GameEngine {

    fun formatTaka(amount: Int): String {
        val abs = kotlin.math.abs(amount)
        val formatted = "%,d".format(abs)
        return if (amount < 0) "-৳$formatted" else "৳$formatted"
    }

    fun ownsCompleteColorSet(
        state: GameState,
        playerId: Int,
        group: ColorGroup
    ): Boolean {
        val groupTiles = BoardData.tilesInGroup(group)
        if (groupTiles.isEmpty()) return false
        return groupTiles.all { tile ->
            state.ownership[tile.index]?.ownerId == playerId
        }
    }

    fun countStationsOwned(state: GameState, ownerId: Int): Int =
        BoardData.stationIndices.count { idx ->
            val owned = state.ownership[idx]
            owned != null && owned.ownerId == ownerId && !owned.isMortgaged
        }

    fun countUtilitiesOwned(state: GameState, ownerId: Int): Int =
        BoardData.utilityIndices.count { idx ->
            val owned = state.ownership[idx]
            owned != null && owned.ownerId == ownerId && !owned.isMortgaged
        }

    fun calculateRent(
        state: GameState,
        tile: BoardTile,
        diceTotal: Int,
        doubleStationRent: Boolean = false,
        payerHasUtilityDiscount: Boolean = false
    ): Int {
        val own = state.ownership[tile.index] ?: return 0
        if (own.isMortgaged) return 0

        return when (tile.type) {
            TileType.PROPERTY -> {
                val baseRent = tile.rents.getOrNull(own.houses.coerceIn(0, 5)) ?: 0
                val group = tile.colorGroup
                if (own.houses == 0 && group != null && ownsCompleteColorSet(state, own.ownerId, group)) {
                    // Any mortgaged tile in the set disables double base rent in classic rules
                    val anyMortgaged = BoardData.tilesInGroup(group).any {
                        state.ownership[it.index]?.isMortgaged == true
                    }
                    if (anyMortgaged) baseRent else baseRent * 2
                } else {
                    baseRent
                }
            }
            TileType.STATION -> {
                val count = countStationsOwned(state, own.ownerId).coerceIn(1, 4)
                val base = when (count) {
                    1 -> 25
                    2 -> 50
                    3 -> 100
                    else -> 200
                }
                if (doubleStationRent) base * 2 else base
            }
            TileType.UTILITY -> {
                val count = countUtilitiesOwned(state, own.ownerId)
                val multiplier = if (count >= 2) 10 else 4
                val raw = diceTotal * multiplier
                if (payerHasUtilityDiscount) (raw * 0.5).roundToInt() else raw
            }
            else -> 0
        }
    }

    fun calculateTax(player: PlayerState, taxRule: TaxRule): Int {
        return when (taxRule) {
            TaxRule.FLAT_200 -> 200
            TaxRule.TEN_PERCENT -> (player.cash * 0.10).roundToInt().coerceAtLeast(20)
        }
    }

    fun calculateRepairCost(state: GameState, playerId: Int, perHouse: Int, perHotel: Int): Int {
        var total = 0
        state.ownership.values.filter { it.ownerId == playerId }.forEach { own ->
            if (own.hasHotel) {
                total += perHotel
            } else {
                total += own.houses * perHouse
            }
        }
        return total
    }

    fun calculateNetWorth(state: GameState, player: PlayerState): Int {
        if (player.isBankrupt) return 0
        var total = player.cash
        state.ownership.forEach { (tileIndex, own) ->
            if (own.ownerId == player.id) {
                val tile = state.tiles[tileIndex]
                total += if (own.isMortgaged) tile.mortgageValue else tile.price
                total += own.houses * (tile.houseCost / 2)
            }
        }
        return total
    }

    fun canBuildHouse(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val player = state.players.getOrNull(playerId) ?: return false
        if (player.isBankrupt) return false
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (tile.type != TileType.PROPERTY) return false
        val group = tile.colorGroup ?: return false
        val own = state.ownership[tileIndex] ?: return false
        if (own.ownerId != playerId || own.isMortgaged || own.houses >= 5) return false
        if (!ownsCompleteColorSet(state, playerId, group)) return false
        val groupTiles = BoardData.tilesInGroup(group)
        if (groupTiles.any { state.ownership[it.index]?.isMortgaged == true }) return false
        // Even build rule: cannot be more than 1 house ahead of minimum in set
        val minHouses = groupTiles.minOf { state.ownership[it.index]?.houses ?: 0 }
        if (own.houses > minHouses) return false
        return player.cash >= tile.houseCost
    }

    fun canSellHouse(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (tile.type != TileType.PROPERTY) return false
        val group = tile.colorGroup ?: return false
        val own = state.ownership[tileIndex] ?: return false
        if (own.ownerId != playerId || own.houses <= 0) return false
        val groupTiles = BoardData.tilesInGroup(group)
        val maxHouses = groupTiles.maxOf { state.ownership[it.index]?.houses ?: 0 }
        return own.houses >= maxHouses
    }

    fun canMortgage(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (!tile.isPurchasable) return false
        val own = state.ownership[tileIndex] ?: return false
        if (own.ownerId != playerId || own.isMortgaged || own.houses > 0) return false
        if (tile.type == TileType.PROPERTY && tile.colorGroup != null) {
            val anyBuildings = BoardData.tilesInGroup(tile.colorGroup)
                .any { (state.ownership[it.index]?.houses ?: 0) > 0 }
            if (anyBuildings) return false
        }
        return true
    }

    fun canRedeem(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val player = state.players.getOrNull(playerId) ?: return false
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        val own = state.ownership[tileIndex] ?: return false
        return own.ownerId == playerId && own.isMortgaged && player.cash >= tile.redeemCost
    }

    fun canSellPropertyToBank(state: GameState, playerId: Int, tileIndex: Int): Boolean {
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        val own = state.ownership[tileIndex] ?: return false
        if (!tile.isPurchasable || own.ownerId != playerId || own.houses > 0) return false
        if (tile.type == TileType.PROPERTY && tile.colorGroup != null) {
            val anyBuildings = BoardData.tilesInGroup(tile.colorGroup)
                .any { (state.ownership[it.index]?.houses ?: 0) > 0 }
            if (anyBuildings) return false
        }
        return true
    }

    fun bankSellValue(tile: BoardTile, own: TileOwnership): Int {
        return if (own.isMortgaged) (tile.price * 0.25).roundToInt() else tile.mortgageValue
    }

    fun ownedTileCount(state: GameState, playerId: Int): Int =
        state.ownership.values.count { it.ownerId == playerId }

    fun activePlayers(state: GameState): List<PlayerState> =
        state.players.filter { !it.isBankrupt }

    fun nextActivePlayerIndex(players: List<PlayerState>, currentIdx: Int): Int {
        if (players.isEmpty()) return 0
        for (offset in 1..players.size) {
            val idx = (currentIdx + offset) % players.size
            if (!players[idx].isBankrupt) return idx
        }
        return currentIdx
    }

    // AI Bot helper evaluations
    fun aiShouldBuyProperty(state: GameState, bot: PlayerState, tile: BoardTile): Boolean {
        if (bot.cash < tile.price) return false
        val reserve = when (state.aiDifficulty) {
            AiDifficulty.EASY -> 220
            AiDifficulty.MEDIUM -> 140
            AiDifficulty.HARD -> 70
        }
        val group = tile.colorGroup
        val completesSet = group != null && BoardData.tilesInGroup(group)
            .filter { it.index != tile.index }
            .all { state.ownership[it.index]?.ownerId == bot.id }
        if (completesSet && bot.cash >= tile.price) return true
        if (tile.type == TileType.STATION && countStationsOwned(state, bot.id) >= 1) return true
        return (bot.cash - tile.price) >= reserve
    }

    fun aiMaxAuctionBid(state: GameState, bot: PlayerState, tile: BoardTile): Int {
        val baseMultiplier = when (state.aiDifficulty) {
            AiDifficulty.EASY -> 0.85
            AiDifficulty.MEDIUM -> 1.05
            AiDifficulty.HARD -> 1.25
        }
        val group = tile.colorGroup
        val bonus = if (group != null && BoardData.tilesInGroup(group)
                .any { state.ownership[it.index]?.ownerId == bot.id }
        ) 1.2 else 1.0
        val valueCap = (tile.price * baseMultiplier * bonus).roundToInt()
        val cashCap = (bot.cash - 100).coerceAtLeast(0)
        return minOf(valueCap, cashCap)
    }

    fun aiAcceptsTrade(state: GameState, bot: PlayerState, offer: TradeOffer): Boolean {
        val offeredVal = offer.offeredCash +
            offer.offeredJailFreeCards * 60 +
            offer.offeredTileIndices.sumOf { state.tiles[it].price }
        val requestedVal = offer.requestedCash +
            offer.requestedJailFreeCards * 60 +
            offer.requestedTileIndices.sumOf { state.tiles[it].price }
        if (offer.requestedCash > bot.cash - 60) return false
        val threshold = when (state.aiDifficulty) {
            AiDifficulty.EASY -> 0.90
            AiDifficulty.MEDIUM -> 1.05
            AiDifficulty.HARD -> 1.20
        }
        return offeredVal >= (requestedVal * threshold)
    }
}
