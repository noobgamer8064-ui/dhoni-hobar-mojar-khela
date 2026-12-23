package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.game.*
import com.example.network.LocalMatchStorage
import com.example.network.toDomain
import com.example.network.toDto
import com.example.ui.theme.DhoniTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class GameArchitectureRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun boardData_has40Tiles_andFullBengaliCityNames() {
        assertEquals(40, BoardData.tiles.size)
        val chapai = BoardData.tiles[26]
        val moulvi = BoardData.tiles[29]
        val nilphamari = BoardData.tiles[8]
        val coxs = BoardData.tiles[33]

        assertEquals("চাঁপাইনবাবগঞ্জ", chapai.shortNameBn)
        assertEquals("মৌলভীবাজার", moulvi.shortNameBn)
        assertEquals("নীলফামারী", nilphamari.shortNameBn)
        assertEquals("কক্সবাজার", coxs.shortNameBn)
        assertEquals(4, BoardData.stationIndices.size)
        assertEquals(2, BoardData.utilityIndices.size)
    }

    @Test
    fun soloSetup_enforcesOneHumanAndUpTo5UniqueBots() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = GameViewModel(app)
        vm.setLocalPlayerName("রাফি")
        vm.setLocalPet(PetType.PANDA)
        vm.setLocalColor(PlayerColorOption.TEAL)
        vm.setBotCount(5)
        vm.startSoloGame()

        val state = vm.gameState.value
        assertNotNull(state)
        state!!
        assertEquals(6, state.players.size)
        assertEquals(0, state.localPlayerId)
        assertEquals(1, state.players.count { !it.isBot })
        assertEquals(5, state.players.count { it.isBot })
        assertEquals("রাফি", state.localPlayer?.name)
        assertEquals(6, state.players.map { it.pet }.toSet().size)
        assertEquals(6, state.players.map { it.colorOption }.toSet().size)
    }

    @Test
    fun wifiProtocol_roundtripPreservesPlayersOwnershipAndPhase() {
        val players = listOf(
            PlayerState(0, "হোস্ট", false, PetType.TIGER, PlayerColorOption.CRIMSON, 1850, position = 5, clientId = "c0"),
            PlayerState(1, "সাকিব", false, PetType.CAT, PlayerColorOption.ROYAL_BLUE, 2100, position = 12, clientId = "c1")
        )
        val original = GameState(
            players = players,
            ownership = mapOf(
                1 to TileOwnership(ownerId = 0, houses = 2, isMortgaged = false),
                5 to TileOwnership(ownerId = 1, houses = 0, isMortgaged = true)
            ),
            currentPlayerIndex = 1,
            roundNumber = 4,
            turnPhase = TurnPhase.AWAITING_BUY_DECISION,
            die1 = 4,
            die2 = 4,
            doublesCount = 1,
            bonusTurnAvailable = true,
            pendingBuy = PendingBuyInfo(tileIndex = 12, playerId = 1),
            gameMode = GameMode.HOST_WIFI,
            wifiRole = WifiSessionRole.HOST,
            localPlayerId = 0
        )

        val restored = original.toDto().toDomain(
            localPlayerId = 1,
            wifiRole = WifiSessionRole.CLIENT,
            soundEnabled = true,
            selectedTileIndex = null
        )

        assertEquals(2, restored.players.size)
        assertEquals("সাকিব", restored.localPlayer?.name)
        assertEquals(1850, restored.players[0].cash)
        assertEquals(2, restored.ownership[1]?.houses)
        assertEquals(true, restored.ownership[5]?.isMortgaged)
        assertEquals(TurnPhase.AWAITING_BUY_DECISION, restored.turnPhase)
        assertEquals(12, restored.pendingBuy?.tileIndex)
        assertTrue(restored.bonusTurnAvailable)
    }

    @Test
    fun localMatchStorage_savesAndLoadsHostMatch() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val storage = LocalMatchStorage(app)
        storage.clearSavedHostMatch()
        assertFalse(storage.hasSavedHostMatch())

        val state = GameState(
            players = listOf(
                PlayerState(0, "হোস্ট", false, PetType.TIGER, PlayerColorOption.CRIMSON, 2200, clientId = "h1"),
                PlayerState(1, "বট ১", true, PetType.DOG, PlayerColorOption.AMBER_GOLD, 1900)
            ),
            roundNumber = 3,
            gameMode = GameMode.HOST_WIFI,
            wifiRole = WifiSessionRole.HOST,
            localPlayerId = 0
        )
        storage.saveHostMatch(state)
        assertTrue(storage.hasSavedHostMatch())

        val loaded = storage.loadHostMatch(soundEnabled = true)
        assertNotNull(loaded)
        assertEquals(3, loaded!!.roundNumber)
        assertEquals(2200, loaded.players[0].cash)

        storage.clearSavedHostMatch()
        assertFalse(storage.hasSavedHostMatch())
    }

    @Test
    fun fullScreenBoardAndMenuSheet_renderAllNineOptions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = GameViewModel(app)

        composeRule.setContent {
            DhoniTheme {
                DhoniGameRoot(vm = vm)
            }
        }
        composeRule.waitForIdle()

        // Lobby shows 3 new modes (Pass & Play removed)
        composeRule.onNodeWithTag("mode_solo_vs_ai").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_host_wifi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mode_join_wifi").performScrollTo().assertIsDisplayed()

        // Start Solo Game -> Full-screen BoardView + Single Floating Menu Button
        composeRule.onNodeWithTag("start_game_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("local_player_center_card").assertIsDisplayed()
        composeRule.onNodeWithTag("center_dice_roll_button").assertIsDisplayed()
        composeRule.onNodeWithTag("center_deck_fortune").assertIsDisplayed()
        composeRule.onNodeWithTag("center_deck_chance").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_menu_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("খেলার মেনু").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_buy_property").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_mortgage_property").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_build_house").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_build_hotel").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_sell_property").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_trade").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_logs").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_sound_toggle").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_game_settings").performScrollTo().assertExists()
    }
}
