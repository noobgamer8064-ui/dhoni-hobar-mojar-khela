package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.theme.EmeraldFeltBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.InfoAmber
import com.example.ui.theme.MoneyGainGreen
import com.example.ui.theme.MoneyLossRed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel : ViewModel() {

    private val _lobbyState = MutableStateFlow(LobbyState())
    val lobbyState: StateFlow<LobbyState> = _lobbyState.asStateFlow()

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private var eventSeq = 1L
    private var logSeq = 1L
    private var pendingDoubleStationRent = false

    // Managed coroutine jobs to eliminate double-dice / AI re-entrancy softlocks
    private var aiActionJob: Job? = null
    private var aiAuctionJob: Job? = null
    private var activeRollJob: Job? = null
    private var activeCardJob: Job? = null
    private var bigEventJob: Job? = null

    private fun speedFactor(): Double =
        (_gameState.value?.gameSpeed ?: _lobbyState.value.gameSpeed).delayFactor

    private fun scaledDelay(baseMs: Long, minMs: Long = 80L, maxMs: Long = 3600L): Long =
        (baseMs * speedFactor()).toLong().coerceIn(minMs, maxMs)

    private fun soundOn(): Boolean =
        _gameState.value?.soundEnabled ?: _lobbyState.value.soundEnabled

    private fun cancelActiveJobs() {
        aiActionJob?.cancel()
        aiAuctionJob?.cancel()
        activeRollJob?.cancel()
        activeCardJob?.cancel()
        bigEventJob?.cancel()
        aiActionJob = null
        aiAuctionJob = null
        activeRollJob = null
        activeCardJob = null
        bigEventJob = null
    }

    // -------------------------------------------------------------------------
    // Lobby Actions
    // -------------------------------------------------------------------------

    fun setGameMode(mode: GameMode) {
        _lobbyState.update { state ->
            val updatedSeats = state.seats.mapIndexed { idx, seat ->
                when (mode) {
                    GameMode.PASS_AND_PLAY -> seat.copy(
                        isBot = false,
                        name = if (seat.name.startsWith("বট ")) "খেলোয়াড় ${idx + 1}" else seat.name
                    )
                    GameMode.SOLO_VS_AI -> seat.copy(
                        isBot = idx > 0,
                        name = if (idx == 0) {
                            if (seat.name.startsWith("খেলোয়াড় ")) "আপনি" else seat.name
                        } else {
                            if (seat.name.startsWith("খেলোয়াড় ") || seat.name == "আপনি") "বট $idx" else seat.name
                        }
                    )
                }
            }
            state.copy(gameMode = mode, seats = updatedSeats)
        }
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        _lobbyState.update { it.copy(aiDifficulty = difficulty) }
    }

    fun setWinCondition(condition: WinConditionType) {
        _lobbyState.update { it.copy(winCondition = condition) }
    }

    fun setRoundLimit(rounds: Int) {
        _lobbyState.update { it.copy(roundLimit = rounds.coerceIn(10, 50)) }
    }

    fun setTargetNetWorth(target: Int) {
        _lobbyState.update { it.copy(targetNetWorth = target) }
    }

    fun setStartingCash(amount: Int) {
        _lobbyState.update { it.copy(startingCash = amount) }
    }

    fun setTaxRule(rule: TaxRule) {
        _lobbyState.update { it.copy(taxRule = rule) }
    }

    fun setGameSpeed(speed: GameSpeed) {
        _lobbyState.update { it.copy(gameSpeed = speed) }
        _gameState.update { it?.copy(gameSpeed = speed) }
    }

    fun cycleGameSpeed() {
        val current = _gameState.value?.gameSpeed ?: _lobbyState.value.gameSpeed
        setGameSpeed(current.next())
    }

    fun toggleLobbySound() {
        _lobbyState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun addSeat() {
        _lobbyState.update { state ->
            if (state.seats.size >= 6) return@update state
            val usedPets = state.seats.map { it.pet }.toSet()
            val usedColors = state.seats.map { it.colorOption }.toSet()
            val nextPet = PetType.entries.firstOrNull { it !in usedPets } ?: PetType.BIRD
            val nextColor = PlayerColorOption.entries.firstOrNull { it !in usedColors }
                ?: PlayerColorOption.CORAL
            val idx = state.seats.size
            val isBot = state.gameMode == GameMode.SOLO_VS_AI
            val newSeat = PlayerSeatConfig(
                seatIndex = idx,
                name = if (isBot) "বট $idx" else "খেলোয়াড় ${idx + 1}",
                isBot = isBot,
                pet = nextPet,
                colorOption = nextColor
            )
            state.copy(seats = state.seats + newSeat)
        }
    }

    fun removeSeat(seatIndex: Int) {
        _lobbyState.update { state ->
            if (state.seats.size <= 2) return@update state
            val filtered = state.seats.filterNot { it.seatIndex == seatIndex }
                .mapIndexed { newIdx, s -> s.copy(seatIndex = newIdx) }
            state.copy(seats = filtered)
        }
    }

    fun updateSeatName(seatIndex: Int, name: String) {
        _lobbyState.update { state ->
            state.copy(
                seats = state.seats.map {
                    if (it.seatIndex == seatIndex) it.copy(name = name.take(14)) else it
                }
            )
        }
    }

    fun toggleSeatBot(seatIndex: Int) {
        _lobbyState.update { state ->
            if (seatIndex == 0 && state.gameMode == GameMode.SOLO_VS_AI) return@update state
            state.copy(
                seats = state.seats.map {
                    if (it.seatIndex == seatIndex) it.copy(isBot = !it.isBot) else it
                }
            )
        }
    }

    fun selectSeatPet(seatIndex: Int, pet: PetType) {
        _lobbyState.update { state ->
            val taken = state.seats.any { it.seatIndex != seatIndex && it.pet == pet }
            if (taken) return@update state
            state.copy(
                seats = state.seats.map {
                    if (it.seatIndex == seatIndex) it.copy(pet = pet) else it
                }
            )
        }
    }

    fun selectSeatColor(seatIndex: Int, colorOption: PlayerColorOption) {
        _lobbyState.update { state ->
            val taken = state.seats.any { it.seatIndex != seatIndex && it.colorOption == colorOption }
            if (taken) return@update state
            state.copy(
                seats = state.seats.map {
                    if (it.seatIndex == seatIndex) it.copy(colorOption = colorOption) else it
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Game Start & Exit
    // -------------------------------------------------------------------------

    fun startGame() {
        cancelActiveJobs()
        val lobby = _lobbyState.value
        val players = lobby.seats.mapIndexed { idx, seat ->
            PlayerState(
                id = idx,
                name = seat.name.ifBlank { if (seat.isBot) "বট $idx" else "খেলোয়াড় ${idx + 1}" },
                isBot = seat.isBot,
                pet = seat.pet,
                colorOption = seat.colorOption,
                cash = lobby.startingCash,
                position = 0
            )
        }
        val firstPlayerName = players.firstOrNull()?.name.orEmpty()
        _gameState.value = GameState(
            players = players,
            fortuneDeck = BoardData.fortuneCards.shuffled(),
            chanceDeck = BoardData.chanceCards.shuffled(),
            statusBannerBn = "$firstPlayerName-এর চাল — ছক্কা চালুন!",
            logs = listOf(
                newLog(
                    "খেলা শুরু হয়েছে! প্রত্যেকে ${GameEngine.formatTaka(lobby.startingCash)} নিয়ে যাত্রা শুরু করলেন।",
                    GoldBright,
                    1
                )
            ),
            gameMode = lobby.gameMode,
            aiDifficulty = lobby.aiDifficulty,
            winCondition = lobby.winCondition,
            roundLimit = lobby.roundLimit,
            targetNetWorth = lobby.targetNetWorth,
            taxRule = lobby.taxRule,
            soundEnabled = lobby.soundEnabled,
            gameSpeed = lobby.gameSpeed
        )
        pendingDoubleStationRent = false
        scheduleAiTurnIfNeeded()
    }

    fun returnToLobby() {
        cancelActiveJobs()
        _gameState.value = null
    }

    fun toggleSound() {
        _gameState.update { it?.copy(soundEnabled = !it.soundEnabled) }
        _lobbyState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun selectTileForInspector(tileIndex: Int?) {
        _gameState.update { it?.copy(selectedTileIndex = tileIndex) }
    }

    fun dismissBigEvent() {
        bigEventJob?.cancel()
        bigEventJob = null
        _gameState.update { it?.copy(activeBigEvent = null) }
    }

    // -------------------------------------------------------------------------
    // Core Turn Flow (Double-Dice Safe)
    // -------------------------------------------------------------------------

    fun rollDice() {
        val current = _gameState.value ?: return
        if (current.turnPhase != TurnPhase.WAITING_ROLL) return
        if (activeRollJob?.isActive == true) return
        val active = current.activePlayer ?: return
        if (active.isBankrupt) return

        aiActionJob?.cancel()
        aiActionJob = null
        SoundEffects.playDiceRoll(soundOn())

        activeRollJob = viewModelScope.launch {
            try {
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.ROLLING_DICE,
                        showDoublesBanner = false,
                        lastMovePath = emptyList(),
                        statusBannerBn = "${active.name} ছক্কা চালছেন..."
                    )
                }
                delay(scaledDelay(680L, minMs = 240L, maxMs = 1500L))

                val d1 = Random.nextInt(1, 7)
                val d2 = Random.nextInt(1, 7)
                val isDoubles = d1 == d2
                val total = d1 + d2

                val stateAfterSpin = _gameState.value ?: return@launch
                val player = stateAfterSpin.activePlayer ?: return@launch

                if (player.inJail) {
                    handleJailRoll(player, d1, d2, isDoubles)
                    return@launch
                }

                val nextDoublesCount = if (isDoubles) stateAfterSpin.doublesCount + 1 else 0
                if (isDoubles) {
                    SoundEffects.playDoubles(soundOn())
                }

                // 3 consecutive doubles -> Jail (safely resets doubles & bonus flags!)
                if (nextDoublesCount >= 3) {
                    _gameState.update { s ->
                        s?.copy(
                            die1 = d1,
                            die2 = d2,
                            doublesCount = 0,
                            bonusTurnAvailable = false,
                            showDoublesBanner = false
                        )
                    }
                    addLog("পরপর ৩ বার ডাবল! ${player.name} সরাসরি জেলে গেলেন।", MoneyLossRed)
                    sendPlayerToJail(player.id)
                    emitBigEvent(
                        type = BigEventType.GO_TO_JAIL,
                        title = "জেলে পাঠানো হয়েছে!",
                        subtitle = "${player.name} পরপর ৩ বার ডাবল ($d1+$d2) পেয়েছেন",
                        accentColor = MoneyLossRed,
                        badge = "৩য় ডাবল"
                    )
                    _gameState.update { s ->
                        s?.copy(
                            turnPhase = TurnPhase.TURN_READY_TO_END,
                            statusBannerBn = "টানা ৩ বার ডাবল! জেলে পাঠানো হয়েছে।"
                        )
                    }
                    activeRollJob = null
                    scheduleAiTurnIfNeeded()
                    return@launch
                }

                _gameState.update { s ->
                    s?.copy(
                        die1 = d1,
                        die2 = d2,
                        doublesCount = nextDoublesCount,
                        bonusTurnAvailable = isDoubles,
                        showDoublesBanner = isDoubles,
                        statusBannerBn = if (isDoubles) "ডাবল! ($d1 + $d2 = $total)" else "${player.name} পেয়েছেন $total ($d1 + $d2)"
                    )
                }
                if (isDoubles) {
                    emitBigEvent(
                        type = BigEventType.DOUBLE_BONUS,
                        title = "ডাবল! বোনাস চাল",
                        subtitle = "${player.name} পেয়েছেন $d1 + $d2 = $total",
                        accentColor = GoldPrimary,
                        badge = "বোনাস চাল ($nextDoublesCount/3)"
                    )
                }
                addLog(
                    if (isDoubles) "${player.name} ডাবল চাললেন ($d1+$d2=$total)! বোনাস চাল পাবেন।"
                    else "${player.name} ছক্কায় পেয়েছেন $total ($d1+$d2)।",
                    if (isDoubles) GoldBright else null
                )

                movePlayerStepByStep(player.id, total, forward = true)
                activeRollJob = null
                resolveCurrentTile(player.id, total)
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                activeRollJob = null
            }
        }
    }

    private suspend fun handleJailRoll(player: PlayerState, d1: Int, d2: Int, isDoubles: Boolean) {
        val total = d1 + d2
        if (isDoubles) {
            SoundEffects.playDoubles(soundOn())
            updatePlayer(player.id) { it.copy(inJail = false, jailTurns = 0) }
            _gameState.update {
                it?.copy(
                    die1 = d1,
                    die2 = d2,
                    doublesCount = 0,
                    bonusTurnAvailable = false,
                    showDoublesBanner = true,
                    statusBannerBn = "ডাবল! ${player.name} জেল থেকে মুক্ত!"
                )
            }
            emitBigEvent(
                type = BigEventType.DOUBLE_BONUS,
                title = "জেল থেকে মুক্ত!",
                subtitle = "${player.name} ডাবল ($d1+$d2) পেয়েছেন!",
                accentColor = MoneyGainGreen,
                badge = "মুক্তি"
            )
            addLog("ডাবল ($d1+$d2)! ${player.name} জেল থেকে মুক্ত হয়ে এগিয়ে যাচ্ছেন।", MoneyGainGreen)
            movePlayerStepByStep(player.id, total, forward = true)
            activeRollJob = null
            resolveCurrentTile(player.id, total)
        } else {
            val newTurns = player.jailTurns + 1
            if (newTurns >= 3) {
                addLog("${player.name} ৩য় চেষ্টায়ও ডাবল পাননি। বাধ্যতামূলক ৳50 জরিমানা দিয়ে মুক্ত হলেন।", MoneyLossRed)
                updatePlayer(player.id) { it.copy(inJail = false, jailTurns = 0) }
                chargePlayerToBank(player.id, BoardData.JAIL_BAIL, "জেল জামিন", showPopup = true)
                _gameState.update { it?.copy(die1 = d1, die2 = d2, doublesCount = 0, bonusTurnAvailable = false) }
                movePlayerStepByStep(player.id, total, forward = true)
                activeRollJob = null
                resolveCurrentTile(player.id, total)
            } else {
                updatePlayer(player.id) { it.copy(jailTurns = newTurns) }
                _gameState.update {
                    it?.copy(
                        die1 = d1,
                        die2 = d2,
                        doublesCount = 0,
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        bonusTurnAvailable = false,
                        statusBannerBn = "ডাবল মেলেনি — ${player.name} জেলেই আছেন ($newTurns/3)।"
                    )
                }
                addLog("${player.name} ($d1+$d2) ডাবল না পাওয়ায় জেলেই থাকলেন।")
                activeRollJob = null
                scheduleAiTurnIfNeeded()
            }
        }
    }

    fun payJailBail() {
        val s = _gameState.value ?: return
        val p = s.activePlayer ?: return
        if (!p.inJail || p.cash < BoardData.JAIL_BAIL) return
        chargePlayerToBank(p.id, BoardData.JAIL_BAIL, "জেল জামিন", showPopup = true)
        updatePlayer(p.id) { it.copy(inJail = false, jailTurns = 0) }
        addLog("${p.name} ৳50 জামিন দিয়ে জেল থেকে মুক্ত হলেন।", MoneyGainGreen)
        _gameState.update { it?.copy(statusBannerBn = "${p.name} মুক্ত! এখন ছক্কা চালুন।") }
    }

    fun useJailFreeCard() {
        val s = _gameState.value ?: return
        val p = s.activePlayer ?: return
        if (!p.inJail || p.jailFreeCards <= 0) return
        updatePlayer(p.id) { it.copy(inJail = false, jailTurns = 0, jailFreeCards = it.jailFreeCards - 1) }
        SoundEffects.playCoinGain(soundOn())
        addLog("${p.name} 'জেল মুক্তির পাস' ব্যবহার করে মুক্ত হলেন!", MoneyGainGreen)
        _gameState.update { it?.copy(statusBannerBn = "${p.name} মুক্ত! এখন ছক্কা চালুন।") }
    }

    private suspend fun movePlayerStepByStep(playerId: Int, steps: Int, forward: Boolean) {
        val startPos = _gameState.value?.players?.getOrNull(playerId)?.position ?: return
        val path = mutableListOf(startPos)
        _gameState.update { it?.copy(turnPhase = TurnPhase.MOVING_PET, lastMovePath = path) }

        val stepDelay = scaledDelay(170L, minMs = 70L, maxMs = 380L)
        repeat(steps) {
            delay(stepDelay)
            val currentPos = _gameState.value?.players?.getOrNull(playerId)?.position ?: return
            val nextPos = if (forward) {
                (currentPos + 1) % BoardData.BOARD_SIZE
            } else {
                (currentPos - 1 + BoardData.BOARD_SIZE) % BoardData.BOARD_SIZE
            }
            path.add(nextPos)
            SoundEffects.playStep(soundOn())
            updatePlayer(playerId) { it.copy(position = nextPos) }
            _gameState.update { it?.copy(lastMovePath = path.toList()) }

            if (forward && nextPos == 0) {
                val name = _gameState.value?.players?.getOrNull(playerId)?.name.orEmpty()
                payPlayerFromBank(
                    playerId = playerId,
                    amount = BoardData.START_BONUS,
                    label = "শুরু/যাত্রা বোনাস",
                    showPopup = true,
                    popupTitle = "বেতন বোনাস!",
                    popupSubtitle = "$name শুরু/যাত্রা ঘর পার হয়েছেন"
                )
                addLog("$name শুরু/যাত্রা ঘর পার হয়ে ৳200 বেতন পেলেন!", MoneyGainGreen)
            }
        }
        delay(scaledDelay(140L, minMs = 60L, maxMs = 320L))
    }

    private suspend fun movePlayerDirectlyTo(playerId: Int, targetPos: Int, awardStartBonus: Boolean) {
        val currentPos = _gameState.value?.players?.getOrNull(playerId)?.position ?: return
        val stepsForward = (targetPos - currentPos + BoardData.BOARD_SIZE) % BoardData.BOARD_SIZE
        if (stepsForward == 0) return
        if (awardStartBonus) {
            movePlayerStepByStep(playerId, stepsForward, forward = true)
        } else {
            val path = listOf(currentPos, targetPos)
            updatePlayer(playerId) { it.copy(position = targetPos) }
            _gameState.update { it?.copy(lastMovePath = path) }
            delay(scaledDelay(240L, minMs = 90L, maxMs = 500L))
        }
    }

    private fun resolveCurrentTile(playerId: Int, diceTotal: Int) {
        val state = _gameState.value ?: return
        val player = state.players.getOrNull(playerId) ?: return
        if (player.isBankrupt) {
            finishTurnOrVictory()
            return
        }
        val tile = state.tiles[player.position]
        val useDoubleStation = pendingDoubleStationRent
        pendingDoubleStationRent = false

        when (tile.type) {
            TileType.START -> {
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        statusBannerBn = "${player.name} শুরু/যাত্রা ঘরে আছেন।"
                    )
                }
                scheduleAiTurnIfNeeded()
            }
            TileType.JAIL -> {
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        statusBannerBn = "${player.name} জেল পরিদর্শন করছেন।"
                    )
                }
                scheduleAiTurnIfNeeded()
            }
            TileType.REST_HOUSE -> {
                addLog("${player.name} বিশ্রামাগারে নিরাপদে বিশ্রাম নিচ্ছেন।")
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        statusBannerBn = "বিশ্রামাগার — নিরাপদ অবস্থান।"
                    )
                }
                scheduleAiTurnIfNeeded()
            }
            TileType.GO_TO_JAIL -> {
                sendPlayerToJail(playerId)
                addLog("${player.name} জেলে যাও ঘরে পড়লেন! সরাসরি জেলে পাঠানো হয়েছে।", MoneyLossRed)
                emitBigEvent(
                    type = BigEventType.GO_TO_JAIL,
                    title = "জেলে পাঠানো হয়েছে!",
                    subtitle = "${player.name} সরাসরি জেলে গেলেন",
                    accentColor = MoneyLossRed,
                    badge = "জেল"
                )
                _gameState.update {
                    it?.copy(
                        bonusTurnAvailable = false,
                        doublesCount = 0,
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        statusBannerBn = "${player.name} সরাসরি জেলে গেলেন!"
                    )
                }
                scheduleAiTurnIfNeeded()
            }
            TileType.TAX -> {
                val tax = GameEngine.calculateTax(player, state.taxRule)
                chargePlayerToBank(
                    playerId = playerId,
                    amount = tax,
                    label = "কর পরিশোধ",
                    showPopup = true,
                    popupTitle = "কর পরিশোধ!",
                    popupSubtitle = "${player.name} ব্যাংকে কর জমা দিয়েছেন"
                )
                addLog("${player.name} কর বাবদ ${GameEngine.formatTaka(tax)} পরিশোধ করলেন।", MoneyLossRed)
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.TURN_READY_TO_END,
                        statusBannerBn = "কর পরিশোধ: ${GameEngine.formatTaka(tax)}"
                    )
                }
                checkBankruptcyOrContinue(playerId)
            }
            TileType.FORTUNE -> drawCard(CardDeckType.FORTUNE, playerId)
            TileType.CHANCE -> drawCard(CardDeckType.CHANCE, playerId)
            TileType.PROPERTY, TileType.STATION, TileType.UTILITY -> {
                val own = state.ownership[tile.index]
                if (own == null) {
                    _gameState.update {
                        it?.copy(
                            pendingBuy = PendingBuyInfo(tile.index, playerId),
                            turnPhase = TurnPhase.AWAITING_BUY_DECISION,
                            statusBannerBn = "${tile.nameBn} বিক্রির জন্য উপলব্ধ (${GameEngine.formatTaka(tile.price)})।"
                        )
                    }
                    scheduleAiTurnIfNeeded()
                } else if (own.ownerId == playerId) {
                    _gameState.update {
                        it?.copy(
                            turnPhase = TurnPhase.TURN_READY_TO_END,
                            statusBannerBn = "নিজের সম্পত্তি — ${tile.nameBn}।"
                        )
                    }
                    scheduleAiTurnIfNeeded()
                } else if (own.isMortgaged) {
                    addLog("${tile.nameBn} বন্ধক আছে — কোনো ভাড়া লাগছে না।")
                    _gameState.update {
                        it?.copy(
                            turnPhase = TurnPhase.TURN_READY_TO_END,
                            statusBannerBn = "${tile.nameBn} বন্ধক — ভাড়া মওকুফ।"
                        )
                    }
                    scheduleAiTurnIfNeeded()
                } else {
                    val hasUtilDiscount = tile.type == TileType.UTILITY && player.hasUtilityDiscount
                    val rent = GameEngine.calculateRent(
                        state = state,
                        tile = tile,
                        diceTotal = diceTotal,
                        doubleStationRent = useDoubleStation,
                        payerHasUtilityDiscount = hasUtilDiscount
                    )
                    if (hasUtilDiscount) {
                        updatePlayer(playerId) { it.copy(hasUtilityDiscount = false) }
                        addLog("${player.name} বিদ্যুৎ/পানি ৫০% ছাড় কার্ড ব্যবহার করলেন!", MoneyGainGreen)
                    }
                    val ownerName = state.players.getOrNull(own.ownerId)?.name.orEmpty()
                    transferBetweenPlayers(
                        fromId = playerId,
                        toId = own.ownerId,
                        amount = rent,
                        label = "ভাড়া (${tile.shortNameBn})"
                    )
                    emitBigEvent(
                        type = BigEventType.RENT_PAID,
                        title = "ভাড়া লেনদেন!",
                        subtitle = "${player.name} → $ownerName (${tile.nameBn})",
                        amount = rent,
                        isGain = false,
                        accentColor = tile.colorGroup?.color ?: MoneyLossRed,
                        badge = if (useDoubleStation) "দ্বিগুণ ভাড়া" else if (hasUtilDiscount) "৫০% ছাড়" else "ভাড়া"
                    )
                    addLog(
                        "${player.name} → $ownerName: ${tile.nameBn}-এর ভাড়া ${GameEngine.formatTaka(rent)}" +
                            if (useDoubleStation) " (দ্বিগুণ ভাড়া)" else "",
                        MoneyLossRed
                    )
                    _gameState.update {
                        it?.copy(
                            turnPhase = TurnPhase.TURN_READY_TO_END,
                            statusBannerBn = "$ownerName-কে ভাড়া দিয়েছেন ${GameEngine.formatTaka(rent)}"
                        )
                    }
                    checkBankruptcyOrContinue(playerId)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Property Buying & Auctions
    // -------------------------------------------------------------------------

    fun buyPendingProperty() {
        val s = _gameState.value ?: return
        val pending = s.pendingBuy ?: return
        val player = s.players.getOrNull(pending.playerId) ?: return
        val tile = s.tiles[pending.tileIndex]
        if (s.ownership.containsKey(tile.index) || player.cash < tile.price) return

        chargePlayerToBank(player.id, tile.price, "ক্রয়: ${tile.shortNameBn}", showPopup = false)
        _gameState.update { state ->
            state?.copy(
                ownership = state.ownership + (tile.index to TileOwnership(ownerId = player.id)),
                pendingBuy = null,
                turnPhase = TurnPhase.TURN_READY_TO_END,
                statusBannerBn = "${player.name} কিনেছেন ${tile.nameBn}!"
            )
        }
        emitBigEvent(
            type = BigEventType.PROPERTY_BOUGHT,
            title = "সম্পত্তি ক্রয়!",
            subtitle = "${player.name} কিনেছেন ${tile.nameBn}",
            amount = tile.price,
            isGain = false,
            accentColor = tile.colorGroup?.color ?: EmeraldFeltBright,
            badge = tile.colorGroup?.labelBn ?: "ক্রয়"
        )
        addLog("${player.name} ${GameEngine.formatTaka(tile.price)} দিয়ে ${tile.nameBn} কিনলেন!", MoneyGainGreen)
        checkVictoryOrScheduleAi()
    }

    fun skipPendingBuy(startAuction: Boolean = true) {
        val s = _gameState.value ?: return
        val pending = s.pendingBuy ?: return
        val activeIds = GameEngine.activePlayers(s).map { it.id }
        if (!startAuction || activeIds.size < 2) {
            _gameState.update {
                it?.copy(
                    pendingBuy = null,
                    turnPhase = TurnPhase.TURN_READY_TO_END,
                    statusBannerBn = "ক্রয় এড়িয়ে যাওয়া হয়েছে।"
                )
            }
            scheduleAiTurnIfNeeded()
            return
        }
        val tile = s.tiles[pending.tileIndex]
        val startBid = (tile.price / 2).coerceAtLeast(20)
        addLog("${tile.nameBn} নিলামে উঠেছে! প্রারম্ভিক দর ${GameEngine.formatTaka(startBid)}।", GoldBright)
        _gameState.update {
            it?.copy(
                pendingBuy = null,
                turnPhase = TurnPhase.AWAITING_AUCTION,
                auction = AuctionState(
                    tileIndex = tile.index,
                    currentBid = startBid,
                    highestBidderId = null,
                    activeBidderIds = activeIds,
                    currentTurnBidderIndex = 0
                ),
                statusBannerBn = "${tile.nameBn} — নিলাম চলছে!"
            )
        }
        maybeRunAiAuctionStep()
    }

    fun placeAuctionBid(increment: Int) {
        val s = _gameState.value ?: return
        val auc = s.auction ?: return
        val bidderId = auc.currentBidderId ?: return
        val bidder = s.players.getOrNull(bidderId) ?: return
        val newBid = if (auc.highestBidderId == null) auc.currentBid else auc.currentBid + increment
        if (bidder.cash < newBid) {
            passAuctionBid()
            return
        }
        val nextIdx = (auc.currentTurnBidderIndex + 1) % auc.activeBidderIds.size
        SoundEffects.playCoinGain(soundOn())
        _gameState.update {
            it?.copy(
                auction = auc.copy(
                    currentBid = newBid,
                    highestBidderId = bidderId,
                    currentTurnBidderIndex = nextIdx
                )
            )
        }
        if (auc.activeBidderIds.size == 1) {
            concludeAuction()
        } else {
            maybeRunAiAuctionStep()
        }
    }

    fun passAuctionBid() {
        val s = _gameState.value ?: return
        val auc = s.auction ?: return
        val bidderId = auc.currentBidderId ?: return
        val remaining = auc.activeBidderIds.filterNot { it == bidderId }
        if (remaining.isEmpty() || (remaining.size == 1 && auc.highestBidderId != null && remaining.first() == auc.highestBidderId)) {
            concludeAuction()
            return
        }
        val nextIdx = auc.currentTurnBidderIndex % remaining.size
        _gameState.update {
            it?.copy(
                auction = auc.copy(
                    activeBidderIds = remaining,
                    currentTurnBidderIndex = nextIdx
                )
            )
        }
        maybeRunAiAuctionStep()
    }

    private fun concludeAuction() {
        aiAuctionJob?.cancel()
        aiAuctionJob = null
        val s = _gameState.value ?: return
        val auc = s.auction ?: return
        val tile = s.tiles[auc.tileIndex]
        val winnerId = auc.highestBidderId
        if (winnerId != null) {
            val winnerName = s.players.getOrNull(winnerId)?.name.orEmpty()
            chargePlayerToBank(winnerId, auc.currentBid, "নিলাম জয়: ${tile.shortNameBn}", showPopup = false)
            _gameState.update { state ->
                state?.copy(
                    ownership = state.ownership + (tile.index to TileOwnership(ownerId = winnerId)),
                    auction = null,
                    turnPhase = TurnPhase.TURN_READY_TO_END,
                    statusBannerBn = "$winnerName নিলামে জিতেছেন ${tile.nameBn}!"
                )
            }
            emitBigEvent(
                type = BigEventType.AUCTION_WON,
                title = "নিলাম জয়!",
                subtitle = "$winnerName জিতেছেন ${tile.nameBn}",
                amount = auc.currentBid,
                isGain = false,
                accentColor = GoldPrimary,
                badge = "নিলাম"
            )
            addLog("$winnerName নিলামে ${GameEngine.formatTaka(auc.currentBid)}-এ ${tile.nameBn} পেলেন!", GoldBright)
        } else {
            addLog("কেউ দর দেননি — ${tile.nameBn} ব্যাংকেই রয়ে গেল।")
            _gameState.update {
                it?.copy(
                    auction = null,
                    turnPhase = TurnPhase.TURN_READY_TO_END,
                    statusBannerBn = "নিলাম শেষ — কোনো ক্রেতা নেই।"
                )
            }
        }
        checkVictoryOrScheduleAi()
    }

    private fun maybeRunAiAuctionStep() {
        aiAuctionJob?.cancel()
        val s = _gameState.value ?: return
        val auc = s.auction ?: return
        val bidderId = auc.currentBidderId ?: return
        val bot = s.players.getOrNull(bidderId) ?: return
        if (!bot.isBot) return
        aiAuctionJob = viewModelScope.launch {
            delay(scaledDelay(520L, minMs = 180L, maxMs = 1300L))
            val latest = _gameState.value ?: return@launch
            val latestAuc = latest.auction ?: return@launch
            if (latestAuc.currentBidderId != bidderId) return@launch
            val tile = latest.tiles[latestAuc.tileIndex]
            val maxBid = GameEngine.aiMaxAuctionBid(latest, bot, tile)
            val nextRequired = if (latestAuc.highestBidderId == null) latestAuc.currentBid else latestAuc.currentBid + 20
            if (nextRequired <= maxBid && nextRequired <= bot.cash) {
                placeAuctionBid(20)
            } else {
                passAuctionBid()
            }
        }
    }

    // -------------------------------------------------------------------------
    // Cards (Deck A: ভাগ্য পরীক্ষা, Deck B: সুযোগ গ্রহণ)
    // -------------------------------------------------------------------------

    private fun drawCard(deckType: CardDeckType, playerId: Int) {
        val s = _gameState.value ?: return
        val deck = if (deckType == CardDeckType.FORTUNE) s.fortuneDeck else s.chanceDeck
        if (deck.isEmpty()) return
        val top = deck.first()
        val rest = deck.drop(1)
        val recycled = if (top.actionType == CardActionType.JAIL_FREE) rest else rest + top
        SoundEffects.playCardFlip(soundOn())
        _gameState.update { state ->
            state?.copy(
                fortuneDeck = if (deckType == CardDeckType.FORTUNE) recycled else state.fortuneDeck,
                chanceDeck = if (deckType == CardDeckType.CHANCE) recycled else state.chanceDeck,
                drawnCard = DrawnCardInfo(top, playerId),
                turnPhase = TurnPhase.AWAITING_CARD_ACK,
                statusBannerBn = "${deckType.labelBn}: ${top.titleBn}"
            )
        }
        addLog("${s.players[playerId].name} তুললেন '${top.titleBn}' (${deckType.labelBn})।", GoldBright)
        scheduleAiTurnIfNeeded()
    }

    fun acknowledgeDrawnCard() {
        val s = _gameState.value ?: return
        val drawn = s.drawnCard ?: return
        val card = drawn.card
        val playerId = drawn.playerId
        val player = s.players.getOrNull(playerId) ?: return

        activeCardJob?.cancel()
        _gameState.update { it?.copy(drawnCard = null) }

        activeCardJob = viewModelScope.launch {
            try {
                when (card.actionType) {
                    CardActionType.CASH -> {
                        if (card.amount >= 0) {
                            payPlayerFromBank(
                                playerId = playerId,
                                amount = card.amount,
                                label = card.titleBn,
                                showPopup = true,
                                popupTitle = "ব্যাংক থেকে আয়!",
                                popupSubtitle = "${player.name} — ${card.titleBn}"
                            )
                        } else {
                            chargePlayerToBank(
                                playerId = playerId,
                                amount = -card.amount,
                                label = card.titleBn,
                                showPopup = true,
                                popupTitle = "ব্যাংক পরিশোধ!",
                                popupSubtitle = "${player.name} — ${card.titleBn}"
                            )
                        }
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        checkBankruptcyOrContinue(playerId)
                    }
                    CardActionType.REPAIR -> {
                        val latest = _gameState.value ?: return@launch
                        val cost = GameEngine.calculateRepairCost(latest, playerId, card.perHouseCost, card.perHotelCost)
                        if (cost > 0) {
                            chargePlayerToBank(
                                playerId = playerId,
                                amount = cost,
                                label = "মেরামত খরচ",
                                showPopup = true,
                                popupTitle = "মেরামত খরচ!",
                                popupSubtitle = "${player.name} বাড়ি/হোটেল মেরামত দিয়েছেন"
                            )
                            addLog("${player.name} মেরামত বাবদ ${GameEngine.formatTaka(cost)} পরিশোধ করলেন।", MoneyLossRed)
                        } else {
                            addLog("${player.name}-এর কোনো বাড়ি/হোটেল নেই — কোনো খরচ লাগেনি।", MoneyGainGreen)
                        }
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        checkBankruptcyOrContinue(playerId)
                    }
                    CardActionType.MOVE_TO_START -> {
                        movePlayerDirectlyTo(playerId, 0, awardStartBonus = true)
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        checkVictoryOrScheduleAi()
                    }
                    CardActionType.MOVE_TO_JAIL -> {
                        sendPlayerToJail(playerId)
                        emitBigEvent(
                            type = BigEventType.GO_TO_JAIL,
                            title = "আদালতের তলব!",
                            subtitle = "${player.name} সরাসরি জেলে গেছেন",
                            accentColor = MoneyLossRed,
                            badge = "জেল"
                        )
                        _gameState.update {
                            it?.copy(
                                bonusTurnAvailable = false,
                                doublesCount = 0,
                                turnPhase = TurnPhase.TURN_READY_TO_END,
                                statusBannerBn = "আদালতের তলব — ${player.name} জেলে!"
                            )
                        }
                        activeCardJob = null
                        scheduleAiTurnIfNeeded()
                    }
                    CardActionType.MOVE_TO_NEAREST_STATION -> {
                        val latest = _gameState.value ?: return@launch
                        val curPos = latest.players[playerId].position
                        val stationIdx = BoardData.nearestStationFrom(curPos)
                        pendingDoubleStationRent = true
                        movePlayerDirectlyTo(playerId, stationIdx, awardStartBonus = true)
                        activeCardJob = null
                        resolveCurrentTile(playerId, latest.diceTotal)
                    }
                    CardActionType.MOVE_BACK_3 -> {
                        movePlayerStepByStep(playerId, 3, forward = false)
                        val latest = _gameState.value ?: return@launch
                        activeCardJob = null
                        resolveCurrentTile(playerId, latest.diceTotal)
                    }
                    CardActionType.JAIL_FREE -> {
                        updatePlayer(playerId) { it.copy(jailFreeCards = it.jailFreeCards + 1) }
                        SoundEffects.playCoinGain(soundOn())
                        emitBigEvent(
                            type = BigEventType.BANK_GAIN,
                            title = "জেল মুক্তির পাস!",
                            subtitle = "${player.name} বিশেষ পাস পেয়েছেন",
                            accentColor = GoldPrimary,
                            badge = "সুবিধা"
                        )
                        addLog("${player.name} একটি 'জেল মুক্তির পাস' পেলেন!", MoneyGainGreen)
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        scheduleAiTurnIfNeeded()
                    }
                    CardActionType.COLLECT_ALL -> {
                        val latest = _gameState.value ?: return@launch
                        val others = GameEngine.activePlayers(latest).filter { it.id != playerId }
                        others.forEach { other ->
                            transferBetweenPlayers(other.id, playerId, card.amount, "উপহার")
                        }
                        val totalGift = others.size * card.amount
                        emitBigEvent(
                            type = BigEventType.BANK_GAIN,
                            title = "উৎসবের উপহার!",
                            subtitle = "${player.name} সবার কাছ থেকে উপহার পেলেন",
                            amount = totalGift,
                            isGain = true,
                            accentColor = MoneyGainGreen,
                            badge = "উপহার"
                        )
                        addLog("${player.name} প্রত্যেকের কাছ থেকে ${GameEngine.formatTaka(card.amount)} করে উপহার পেলেন!", MoneyGainGreen)
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        scheduleAiTurnIfNeeded()
                    }
                    CardActionType.UTILITY_BUFF -> {
                        updatePlayer(playerId) { it.copy(hasUtilityDiscount = true) }
                        SoundEffects.playCoinGain(soundOn())
                        emitBigEvent(
                            type = BigEventType.BANK_GAIN,
                            title = "বিদ্যুৎ/পানি ছাড়!",
                            subtitle = "${player.name} পরবর্তী ইউটিলিটি ভাড়ায় ৫০% ছাড় পাবেন",
                            accentColor = EmeraldFeltBright,
                            badge = "৫০% ছাড়"
                        )
                        addLog("${player.name} পরবর্তী বিদ্যুৎ/পানি ভাড়ায় ৫০% ছাড় পেলেন!", MoneyGainGreen)
                        _gameState.update { it?.copy(turnPhase = TurnPhase.TURN_READY_TO_END) }
                        activeCardJob = null
                        scheduleAiTurnIfNeeded()
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                activeCardJob = null
            }
        }
    }

    // -------------------------------------------------------------------------
    // Building, Selling & Mortgage Actions
    // -------------------------------------------------------------------------

    fun buildHouse(tileIndex: Int) {
        val s = _gameState.value ?: return
        val player = s.activePlayer ?: return
        if (!GameEngine.canBuildHouse(s, player.id, tileIndex)) return
        val tile = s.tiles[tileIndex]
        val own = s.ownership[tileIndex] ?: return
        val newHouses = own.houses + 1
        val isHotel = newHouses == 5

        chargePlayerToBank(
            playerId = player.id,
            amount = tile.houseCost,
            label = if (isHotel) "হোটেল নির্মাণ" else "বাড়ি নির্মাণ",
            showPopup = false
        )
        SoundEffects.playBuild(soundOn())
        val effectId = eventSeq++
        _gameState.update { state ->
            state?.copy(
                ownership = state.ownership + (tileIndex to own.copy(houses = newHouses)),
                buildEffects = state.buildEffects + BuildEffectEvent(effectId, tileIndex, isHotel),
                statusBannerBn = if (isHotel) "${tile.nameBn}-এ হোটেল নির্মাণ সম্পন্ন!" else "${tile.nameBn}-এ বাড়ি নির্মাণ সম্পন্ন!"
            )
        }
        emitBigEvent(
            type = BigEventType.BANK_LOSS,
            title = if (isHotel) "হোটেল নির্মিত!" else "বাড়ি নির্মিত!",
            subtitle = "${player.name} — ${tile.nameBn}",
            amount = tile.houseCost,
            isGain = false,
            accentColor = tile.colorGroup?.color ?: EmeraldFeltBright,
            badge = if (isHotel) "হোটেল" else "নির্মাণ"
        )
        addLog(
            "${player.name} ${tile.nameBn}-এ একটি ${if (isHotel) "হোটেল" else "বাড়ি"} নির্মাণ করলেন।",
            MoneyGainGreen
        )
        viewModelScope.launch {
            delay(scaledDelay(900L, minMs = 450L, maxMs = 1900L))
            _gameState.update { state ->
                state?.copy(buildEffects = state.buildEffects.filterNot { it.id == effectId })
            }
        }
    }

    fun sellHouse(tileIndex: Int) {
        val s = _gameState.value ?: return
        val player = s.activePlayer ?: return
        if (!GameEngine.canSellHouse(s, player.id, tileIndex)) return
        val tile = s.tiles[tileIndex]
        val own = s.ownership[tileIndex] ?: return
        val refund = tile.houseCost / 2
        payPlayerFromBank(player.id, refund, "বাড়ি বিক্রি", showPopup = true, popupTitle = "বিক্রি থেকে আয়!", popupSubtitle = tile.nameBn)
        _gameState.update { state ->
            state?.copy(ownership = state.ownership + (tileIndex to own.copy(houses = own.houses - 1)))
        }
        addLog("${player.name} ${tile.nameBn}-এর একটি ${if (own.hasHotel) "হোটেল" else "বাড়ি"} বিক্রি করে ${GameEngine.formatTaka(refund)} পেলেন।")
    }

    fun mortgageProperty(tileIndex: Int) {
        val s = _gameState.value ?: return
        val player = s.activePlayer ?: return
        if (!GameEngine.canMortgage(s, player.id, tileIndex)) return
        val tile = s.tiles[tileIndex]
        val own = s.ownership[tileIndex] ?: return
        payPlayerFromBank(player.id, tile.mortgageValue, "বন্ধক: ${tile.shortNameBn}", showPopup = true, popupTitle = "বন্ধক সম্পন্ন!", popupSubtitle = tile.nameBn)
        _gameState.update { state ->
            state?.copy(ownership = state.ownership + (tileIndex to own.copy(isMortgaged = true)))
        }
        addLog("${player.name} ${tile.nameBn} বন্ধক রেখে ${GameEngine.formatTaka(tile.mortgageValue)} পেলেন।")
    }

    fun redeemProperty(tileIndex: Int) {
        val s = _gameState.value ?: return
        val player = s.activePlayer ?: return
        if (!GameEngine.canRedeem(s, player.id, tileIndex)) return
        val tile = s.tiles[tileIndex]
        val own = s.ownership[tileIndex] ?: return
        chargePlayerToBank(player.id, tile.redeemCost, "বন্ধক মুক্ত", showPopup = true, popupTitle = "বন্ধক মুক্ত!", popupSubtitle = tile.nameBn)
        _gameState.update { state ->
            state?.copy(ownership = state.ownership + (tileIndex to own.copy(isMortgaged = false)))
        }
        addLog("${player.name} ${GameEngine.formatTaka(tile.redeemCost)} দিয়ে ${tile.nameBn} বন্ধক মুক্ত করলেন।", MoneyGainGreen)
    }

    fun sellPropertyToBank(tileIndex: Int) {
        val s = _gameState.value ?: return
        val player = s.activePlayer ?: return
        if (!GameEngine.canSellPropertyToBank(s, player.id, tileIndex)) return
        val tile = s.tiles[tileIndex]
        val own = s.ownership[tileIndex] ?: return
        val value = GameEngine.bankSellValue(tile, own)
        payPlayerFromBank(player.id, value, "সম্পত্তি বিক্রি", showPopup = true, popupTitle = "সম্পত্তি বিক্রি!", popupSubtitle = tile.nameBn)
        _gameState.update { state ->
            state?.copy(ownership = state.ownership - tileIndex)
        }
        addLog("${player.name} ${tile.nameBn} ব্যাংকে বিক্রি করে ${GameEngine.formatTaka(value)} পেলেন।")
    }

    // -------------------------------------------------------------------------
    // Player-to-Player Trading
    // -------------------------------------------------------------------------

    fun proposeTrade(offer: TradeOffer) {
        val s = _gameState.value ?: return
        val toPlayer = s.players.getOrNull(offer.toPlayerId) ?: return
        val fromPlayer = s.players.getOrNull(offer.fromPlayerId) ?: return
        if (offer.offeredCash > fromPlayer.cash || offer.requestedCash > toPlayer.cash) return
        if (offer.offeredTileIndices.isEmpty() && offer.requestedTileIndices.isEmpty() &&
            offer.offeredCash == 0 && offer.requestedCash == 0 &&
            offer.offeredJailFreeCards == 0 && offer.requestedJailFreeCards == 0
        ) return

        if (toPlayer.isBot) {
            val accepted = GameEngine.aiAcceptsTrade(s, toPlayer, offer)
            if (accepted) {
                executeTrade(offer)
                addLog("${toPlayer.name} লেনদেনের প্রস্তাব গ্রহণ করেছেন!", MoneyGainGreen)
            } else {
                addLog("${toPlayer.name} লেনদেনের প্রস্তাব প্রত্যাখ্যান করেছেন।", MoneyLossRed)
                _gameState.update { it?.copy(statusBannerBn = "${toPlayer.name} প্রস্তাব প্রত্যাখ্যান করেছেন।") }
            }
        } else {
            _gameState.update {
                it?.copy(
                    pendingTrade = offer,
                    turnPhase = TurnPhase.AWAITING_TRADE_RESPONSE,
                    statusBannerBn = "${toPlayer.name}-এর জন্য লেনদেনের প্রস্তাব!"
                )
            }
        }
    }

    fun respondToTrade(accept: Boolean) {
        val s = _gameState.value ?: return
        val offer = s.pendingTrade ?: return
        val toName = s.players.getOrNull(offer.toPlayerId)?.name.orEmpty()
        if (accept) {
            executeTrade(offer)
            addLog("$toName লেনদেন নিশ্চিত করেছেন!", MoneyGainGreen)
        } else {
            addLog("$toName লেনদেন বাতিল করেছেন।", MoneyLossRed)
        }
        _gameState.update {
            it?.copy(
                pendingTrade = null,
                turnPhase = TurnPhase.TURN_READY_TO_END
            )
        }
        scheduleAiTurnIfNeeded()
    }

    private fun executeTrade(offer: TradeOffer) {
        val s = _gameState.value ?: return
        val fromName = s.players.getOrNull(offer.fromPlayerId)?.name.orEmpty()
        val toName = s.players.getOrNull(offer.toPlayerId)?.name.orEmpty()
        if (offer.offeredCash > 0) {
            transferBetweenPlayers(offer.fromPlayerId, offer.toPlayerId, offer.offeredCash, "লেনদেন")
        }
        if (offer.requestedCash > 0) {
            transferBetweenPlayers(offer.toPlayerId, offer.fromPlayerId, offer.requestedCash, "লেনদেন")
        }
        _gameState.update { state ->
            if (state == null) return@update null
            val newOwn = state.ownership.toMutableMap()
            offer.offeredTileIndices.forEach { idx ->
                val cur = newOwn[idx]
                if (cur != null && cur.ownerId == offer.fromPlayerId) {
                    newOwn[idx] = cur.copy(ownerId = offer.toPlayerId)
                }
            }
            offer.requestedTileIndices.forEach { idx ->
                val cur = newOwn[idx]
                if (cur != null && cur.ownerId == offer.toPlayerId) {
                    newOwn[idx] = cur.copy(ownerId = offer.fromPlayerId)
                }
            }
            val newPlayers = state.players.map { p ->
                when (p.id) {
                    offer.fromPlayerId -> p.copy(
                        jailFreeCards = (p.jailFreeCards - offer.offeredJailFreeCards + offer.requestedJailFreeCards).coerceAtLeast(0)
                    )
                    offer.toPlayerId -> p.copy(
                        jailFreeCards = (p.jailFreeCards - offer.requestedJailFreeCards + offer.offeredJailFreeCards).coerceAtLeast(0)
                    )
                    else -> p
                }
            }
            state.copy(
                ownership = newOwn,
                players = newPlayers,
                pendingTrade = null,
                statusBannerBn = "লেনদেন সফলভাবে সম্পন্ন হয়েছে!"
            )
        }
        emitBigEvent(
            type = BigEventType.TRADE_DONE,
            title = "লেনদেন সম্পন্ন!",
            subtitle = "$fromName ↔ $toName",
            accentColor = InfoAmber,
            badge = "লেনদেন"
        )
    }

    // -------------------------------------------------------------------------
    // End Turn, Bankruptcy & Victory
    // -------------------------------------------------------------------------

    fun endTurn() {
        val s = _gameState.value ?: return
        if (s.turnPhase != TurnPhase.TURN_READY_TO_END) return
        finishTurnOrVictory()
    }

    private fun finishTurnOrVictory() {
        if (checkAndTriggerVictory()) return
        val s = _gameState.value ?: return
        val active = s.activePlayer

        // Clean bonus turn transition on Doubles!
        if (active != null && !active.isBankrupt && s.bonusTurnAvailable && !active.inJail) {
            _gameState.update {
                it?.copy(
                    bonusTurnAvailable = false,
                    turnPhase = TurnPhase.WAITING_ROLL,
                    showDoublesBanner = true,
                    statusBannerBn = "ডাবল বোনাস চাল! ${active.name} আবার ছক্কা চালুন।"
                )
            }
            scheduleAiTurnIfNeeded()
            return
        }

        val nextIdx = GameEngine.nextActivePlayerIndex(s.players, s.currentPlayerIndex)
        val wrappedRound = nextIdx <= s.currentPlayerIndex
        val nextRound = if (wrappedRound) s.roundNumber + 1 else s.roundNumber

        if (s.winCondition == WinConditionType.TARGET && wrappedRound && nextRound > s.roundLimit) {
            declareTargetModeWinner(s, "রাউন্ড সীমা (${s.roundLimit}) শেষ হয়েছে!")
            return
        }

        val nextPlayer = s.players.getOrNull(nextIdx)
        _gameState.update {
            it?.copy(
                currentPlayerIndex = nextIdx,
                roundNumber = nextRound,
                doublesCount = 0,
                bonusTurnAvailable = false,
                showDoublesBanner = false,
                turnPhase = TurnPhase.WAITING_ROLL,
                statusBannerBn = "${nextPlayer?.name.orEmpty()}-এর চাল!"
            )
        }
        scheduleAiTurnIfNeeded()
    }

    private fun checkBankruptcyOrContinue(playerId: Int) {
        val s = _gameState.value ?: return
        val player = s.players.getOrNull(playerId) ?: return
        if (player.cash < 0) {
            val cashNeeded = -player.cash
            val ownedEntries = s.ownership.entries
                .filter { it.value.ownerId == playerId }
                .sortedByDescending { s.tiles[it.key].price }

            val mutableOwn = s.ownership.toMutableMap()
            var raised = 0
            // 1. Sell houses first
            for ((tileIdx, own) in ownedEntries) {
                var h = own.houses
                val tile = s.tiles[tileIdx]
                while (h > 0 && raised < cashNeeded) {
                    h--
                    raised += tile.houseCost / 2
                }
                if (h != own.houses) {
                    mutableOwn[tileIdx] = own.copy(houses = h)
                }
            }
            // 2. Mortgage properties if still needed
            if (raised < cashNeeded) {
                for ((tileIdx, own) in mutableOwn.entries.filter { it.value.ownerId == playerId && !it.value.isMortgaged && it.value.houses == 0 }) {
                    if (raised >= cashNeeded) break
                    val tile = s.tiles[tileIdx]
                    raised += tile.mortgageValue
                    mutableOwn[tileIdx] = own.copy(isMortgaged = true)
                }
            }
            // 3. Still short -> declare Bankruptcy
            val finalCash = player.cash + raised
            if (finalCash < 0) {
                val remainingOwn = mutableOwn.filterValues { it.ownerId != playerId }
                _gameState.update { state ->
                    state?.copy(
                        ownership = remainingOwn,
                        players = state.players.map {
                            if (it.id == playerId) it.copy(cash = 0, isBankrupt = true) else it
                        },
                        bonusTurnAvailable = false,
                        doublesCount = 0,
                        statusBannerBn = "${player.name} দেউলিয়া হয়ে খেলা থেকে বাদ পড়েছেন!"
                    )
                }
                SoundEffects.playJail(soundOn())
                emitBigEvent(
                    type = BigEventType.BANKRUPT,
                    title = "দেউলিয়া!",
                    subtitle = "${player.name} খেলা থেকে বাদ পড়েছেন",
                    accentColor = MoneyLossRed,
                    badge = "বাদ"
                )
                addLog("দেউলিয়া! ${player.name} ঋণ শোধ করতে না পেরে বাদ পড়েছেন।", MoneyLossRed)
            } else {
                _gameState.update { state ->
                    state?.copy(
                        ownership = mutableOwn,
                        players = state.players.map {
                            if (it.id == playerId) it.copy(cash = finalCash) else it
                        }
                    )
                }
                addLog("${player.name} ঋণ মেটাতে স্বয়ংক্রিয়ভাবে সম্পত্তি বন্ধক/বিক্রি করে ${GameEngine.formatTaka(raised)} সংগ্রহ করলেন।")
            }
        }
        checkVictoryOrScheduleAi()
    }

    private fun checkVictoryOrScheduleAi() {
        if (!checkAndTriggerVictory()) {
            scheduleAiTurnIfNeeded()
        }
    }

    private fun checkAndTriggerVictory(): Boolean {
        val s = _gameState.value ?: return false
        val alive = GameEngine.activePlayers(s)
        if (alive.size <= 1) {
            val winner = alive.firstOrNull()
            if (winner != null) {
                cancelActiveJobs()
                SoundEffects.playVictory(soundOn())
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.GAME_OVER,
                        winnerId = winner.id,
                        winReasonBn = "সর্বশেষ টিকে থাকা খেলোয়াড়!",
                        statusBannerBn = "বিজয়ী: ${winner.name}!"
                    )
                }
                addLog("খেলা শেষ! বিজয়ী: ${winner.name}!", GoldBright)
                return true
            }
        }
        if (s.winCondition == WinConditionType.TARGET) {
            val targetHit = alive.firstOrNull { GameEngine.calculateNetWorth(s, it) >= s.targetNetWorth }
            if (targetHit != null) {
                cancelActiveJobs()
                SoundEffects.playVictory(soundOn())
                _gameState.update {
                    it?.copy(
                        turnPhase = TurnPhase.GAME_OVER,
                        winnerId = targetHit.id,
                        winReasonBn = "${GameEngine.formatTaka(s.targetNetWorth)} সম্পদের লক্ষ্য অর্জিত!",
                        statusBannerBn = "বিজয়ী: ${targetHit.name}!"
                    )
                }
                addLog("লক্ষ্য অর্জিত! বিজয়ী: ${targetHit.name}!", GoldBright)
                return true
            }
        }
        return false
    }

    private fun declareTargetModeWinner(s: GameState, reason: String) {
        val winner = GameEngine.activePlayers(s)
            .maxByOrNull { GameEngine.calculateNetWorth(s, it) } ?: return
        cancelActiveJobs()
        SoundEffects.playVictory(soundOn())
        _gameState.update {
            it?.copy(
                turnPhase = TurnPhase.GAME_OVER,
                winnerId = winner.id,
                winReasonBn = reason,
                statusBannerBn = "বিজয়ী: ${winner.name}!"
            )
        }
        addLog("$reason সর্বোচ্চ সম্পদে বিজয়ী: ${winner.name}!", GoldBright)
    }

    // -------------------------------------------------------------------------
    // Deadlock-Free AI Turn Scheduler
    // -------------------------------------------------------------------------

    private fun scheduleAiTurnIfNeeded() {
        val s = _gameState.value ?: return
        if (s.turnPhase == TurnPhase.GAME_OVER) return
        val active = s.activePlayer ?: return
        if (!active.isBot || active.isBankrupt) return

        val phase = s.turnPhase
        if (phase != TurnPhase.WAITING_ROLL &&
            phase != TurnPhase.AWAITING_BUY_DECISION &&
            phase != TurnPhase.AWAITING_CARD_ACK &&
            phase != TurnPhase.TURN_READY_TO_END
        ) return

        val scheduledPlayerId = active.id
        val scheduledRound = s.roundNumber
        val scheduledDoubles = s.doublesCount
        val scheduledBonus = s.bonusTurnAvailable

        aiActionJob?.cancel()
        aiActionJob = viewModelScope.launch {
            val baseDelay = when (phase) {
                TurnPhase.WAITING_ROLL -> 540L
                TurnPhase.AWAITING_BUY_DECISION -> 620L
                TurnPhase.AWAITING_CARD_ACK -> 920L
                TurnPhase.TURN_READY_TO_END -> 560L
                else -> 420L
            }
            delay(scaledDelay(baseDelay, minMs = 190L, maxMs = 2400L))

            val current = _gameState.value ?: return@launch
            if (current.turnPhase != phase ||
                current.activePlayer?.id != scheduledPlayerId ||
                current.roundNumber != scheduledRound ||
                current.doublesCount != scheduledDoubles ||
                current.bonusTurnAvailable != scheduledBonus
            ) return@launch

            when (phase) {
                TurnPhase.WAITING_ROLL -> {
                    val bot = current.activePlayer ?: return@launch
                    if (bot.inJail) {
                        if (bot.jailFreeCards > 0) {
                            useJailFreeCard()
                            delay(scaledDelay(300L, minMs = 110L, maxMs = 800L))
                        } else if (bot.cash >= 220) {
                            payJailBail()
                            delay(scaledDelay(300L, minMs = 110L, maxMs = 800L))
                        }
                    }
                    rollDice()
                }
                TurnPhase.AWAITING_BUY_DECISION -> {
                    val bot = current.activePlayer ?: return@launch
                    val pending = current.pendingBuy ?: return@launch
                    val tile = current.tiles[pending.tileIndex]
                    if (GameEngine.aiShouldBuyProperty(current, bot, tile)) {
                        buyPendingProperty()
                    } else {
                        skipPendingBuy(startAuction = true)
                    }
                }
                TurnPhase.AWAITING_CARD_ACK -> {
                    acknowledgeDrawnCard()
                }
                TurnPhase.TURN_READY_TO_END -> {
                    val bot = current.activePlayer ?: return@launch
                    tryAiBuildHouses(bot.id)
                    delay(scaledDelay(380L, minMs = 130L, maxMs = 1100L))
                    val latest = _gameState.value ?: return@launch
                    if (latest.turnPhase == TurnPhase.TURN_READY_TO_END &&
                        latest.activePlayer?.id == bot.id
                    ) {
                        endTurn()
                    }
                }
                else -> Unit
            }
        }
    }

    private fun tryAiBuildHouses(botId: Int) {
        var safety = 0
        while (safety < 6) {
            safety++
            val s = _gameState.value ?: return
            val bot = s.players.getOrNull(botId) ?: return
            val reserve = when (s.aiDifficulty) {
                AiDifficulty.EASY -> 350
                AiDifficulty.MEDIUM -> 220
                AiDifficulty.HARD -> 120
            }
            val candidate = s.tiles.firstOrNull {
                GameEngine.canBuildHouse(s, botId, it.index) && (bot.cash - it.houseCost) >= reserve
            } ?: break
            buildHouse(candidate.index)
        }
    }

    // -------------------------------------------------------------------------
    // Economy & Visual Event Primitives
    // -------------------------------------------------------------------------

    private fun sendPlayerToJail(playerId: Int) {
        SoundEffects.playJail(soundOn())
        updatePlayer(playerId) {
            it.copy(position = BoardData.JAIL_TILE_INDEX, inJail = true, jailTurns = 0)
        }
    }

    private fun payPlayerFromBank(
        playerId: Int,
        amount: Int,
        label: String,
        showPopup: Boolean = false,
        popupTitle: String = "ব্যাংক থেকে আয়!",
        popupSubtitle: String = label
    ) {
        if (amount <= 0) return
        SoundEffects.playCoinGain(soundOn())
        updatePlayer(playerId) { it.copy(cash = it.cash + amount) }
        emitFlyingMoney(amount, true, label, playerId)
        if (showPopup) {
            emitBigEvent(
                type = BigEventType.BANK_GAIN,
                title = popupTitle,
                subtitle = popupSubtitle,
                amount = amount,
                isGain = true,
                accentColor = MoneyGainGreen,
                badge = "ব্যাংক"
            )
        }
    }

    private fun chargePlayerToBank(
        playerId: Int,
        amount: Int,
        label: String,
        showPopup: Boolean = false,
        popupTitle: String = "ব্যাংক পরিশোধ!",
        popupSubtitle: String = label
    ) {
        if (amount <= 0) return
        SoundEffects.playCoinLoss(soundOn())
        updatePlayer(playerId) { it.copy(cash = it.cash - amount) }
        emitFlyingMoney(amount, false, label, playerId)
        if (showPopup) {
            emitBigEvent(
                type = BigEventType.BANK_LOSS,
                title = popupTitle,
                subtitle = popupSubtitle,
                amount = amount,
                isGain = false,
                accentColor = MoneyLossRed,
                badge = "ব্যাংক"
            )
        }
    }

    private fun transferBetweenPlayers(fromId: Int, toId: Int, amount: Int, label: String) {
        if (amount <= 0 || fromId == toId) return
        SoundEffects.playCoinLoss(soundOn())
        _gameState.update { state ->
            state?.copy(
                players = state.players.map { p ->
                    when (p.id) {
                        fromId -> p.copy(cash = p.cash - amount)
                        toId -> p.copy(cash = p.cash + amount)
                        else -> p
                    }
                }
            )
        }
        emitFlyingMoney(amount, false, label, fromId)
        emitFlyingMoney(amount, true, label, toId)
    }

    private fun emitFlyingMoney(amount: Int, isGain: Boolean, label: String, playerId: Int) {
        val id = eventSeq++
        _gameState.update { state ->
            state?.copy(
                flyingMoneyEvents = state.flyingMoneyEvents + FlyingMoneyEvent(
                    id = id,
                    amount = amount,
                    isGain = isGain,
                    labelBn = label,
                    playerId = playerId
                )
            )
        }
        viewModelScope.launch {
            delay(scaledDelay(1450L, minMs = 700L, maxMs = 2800L))
            _gameState.update { state ->
                state?.copy(
                    flyingMoneyEvents = state.flyingMoneyEvents.filterNot { it.id == id }
                )
            }
        }
    }

    private fun emitBigEvent(
        type: BigEventType,
        title: String,
        subtitle: String,
        amount: Int? = null,
        isGain: Boolean? = null,
        accentColor: Color,
        badge: String? = null
    ) {
        val id = eventSeq++
        bigEventJob?.cancel()
        _gameState.update { state ->
            state?.copy(
                activeBigEvent = BigEventPopup(
                    id = id,
                    type = type,
                    titleBn = title,
                    subtitleBn = subtitle,
                    amount = amount,
                    isGain = isGain,
                    accentColor = accentColor,
                    badgeTextBn = badge
                )
            )
        }
        bigEventJob = viewModelScope.launch {
            delay(scaledDelay(1750L, minMs = 850L, maxMs = 3400L))
            _gameState.update { state ->
                if (state?.activeBigEvent?.id == id) {
                    state.copy(activeBigEvent = null)
                } else state
            }
        }
    }

    private fun updatePlayer(playerId: Int, transform: (PlayerState) -> PlayerState) {
        _gameState.update { state ->
            state?.copy(
                players = state.players.map { p ->
                    if (p.id == playerId) transform(p) else p
                }
            )
        }
    }

    private fun addLog(text: String, accentColor: Color? = null) {
        _gameState.update { state ->
            if (state == null) return@update null
            val entry = newLog(text, accentColor, state.roundNumber)
            state.copy(logs = (listOf(entry) + state.logs).take(60))
        }
    }

    private fun newLog(text: String, accentColor: Color?, round: Int): GameLogEntry =
        GameLogEntry(id = logSeq++, textBn = text, accentColor = accentColor, roundNumber = round)
}
