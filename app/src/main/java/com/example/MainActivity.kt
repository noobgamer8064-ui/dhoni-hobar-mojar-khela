package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GameViewModel
import com.example.game.WifiSessionRole
import com.example.ui.components.GameScreen
import com.example.ui.components.LobbyScreen
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DhoniTheme {
                DhoniGameRoot()
            }
        }
    }
}

@Composable
fun DhoniGameRoot(vm: GameViewModel = viewModel()) {
    val lobby by vm.lobbyState.collectAsStateWithLifecycle()
    val gameState by vm.gameState.collectAsStateWithLifecycle()
    var showExitConfirm by remember { mutableStateOf(false) }

    val currentGame = gameState
    if (currentGame == null) {
        LobbyScreen(
            lobby = lobby,
            onSetGameMode = vm::setGameMode,
            onSetLocalName = vm::setLocalPlayerName,
            onSetLocalPet = vm::setLocalPet,
            onSetLocalColor = vm::setLocalColor,
            onSetBotCount = vm::setBotCount,
            onSetDifficulty = vm::setAiDifficulty,
            onSetWinCondition = vm::setWinCondition,
            onSetRoundLimit = vm::setRoundLimit,
            onSetStartingCash = vm::setStartingCash,
            onSetTaxRule = vm::setTaxRule,
            onSetGameSpeed = vm::setGameSpeed,
            onToggleSound = vm::toggleLobbySound,
            onSetRoomName = vm::setRoomName,
            onStartHostingRoom = vm::startHostingRoom,
            onStopHostingRoom = vm::stopHostingRoom,
            onAddHostBot = vm::addHostBot,
            onRemoveHostSeat = vm::removeHostSeat,
            onResumeSavedHostMatch = vm::resumeSavedHostMatch,
            onRefreshRooms = vm::startRoomDiscovery,
            onJoinWifiRoom = vm::joinWifiRoom,
            onJoinWifiByIp = vm::joinWifiByIp,
            onLeaveJoinedRoom = vm::leaveJoinedRoom,
            onStartGame = vm::startGame
        )
    } else {
        BackHandler {
            showExitConfirm = true
        }

        GameScreen(
            state = currentGame,
            onRollDice = vm::rollDice,
            onEndTurn = vm::endTurn,
            onBuyPending = vm::buyPendingProperty,
            onSkipPendingBuy = { vm.skipPendingBuy(startAuction = true) },
            onAuctionBid = vm::placeAuctionBid,
            onAuctionPass = vm::passAuctionBid,
            onAcknowledgeCard = vm::acknowledgeDrawnCard,
            onPayJailBail = vm::payJailBail,
            onUseJailFreeCard = vm::useJailFreeCard,
            onSelectTile = vm::selectTileForInspector,
            onBuildHouse = vm::buildHouse,
            onSellHouse = vm::sellHouse,
            onMortgage = vm::mortgageProperty,
            onRedeem = vm::redeemProperty,
            onSellToBank = vm::sellPropertyToBank,
            onSubmitTrade = vm::proposeTrade,
            onRespondTrade = vm::respondToTrade,
            onToggleSound = vm::toggleSound,
            onSetGameSpeed = vm::setGameSpeed,
            onPauseSaveHost = vm::pauseAndSaveHostMatch,
            onResumeHost = vm::resumePausedHostMatch,
            onTakeOverDisconnectedWithBot = vm::takeOverDisconnectedPlayerWithBot,
            onDismissBigEvent = vm::dismissBigEvent,
            onPlayAgain = {
                if (currentGame.wifiRole == WifiSessionRole.CLIENT) {
                    vm.returnToLobby()
                } else {
                    vm.startGame()
                }
            },
            onBackToLobby = { showExitConfirm = true }
        )

        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                containerColor = FrameSurface,
                title = {
                    Text(
                        text = "লবিতে ফিরে যাবেন?",
                        fontFamily = NotoSerifBengaliFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                },
                text = {
                    Text(
                        text = if (currentGame.wifiRole == WifiSessionRole.HOST)
                            "খেলাটি স্থানীয়ভাবে সংরক্ষণ করে লবিতে ফিরে যাওয়া হবে।"
                        else
                            "বর্তমান খেলা থেকে বের হয়ে লবিতে ফিরে যাবেন?",
                        fontFamily = HindSiliguriFontFamily,
                        color = WarmCreamText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirm = false
                            vm.returnToLobby()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoneyLossRed, contentColor = Color.White)
                    ) {
                        Text("হ্যাঁ, ফিরে যান", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirm = false }) {
                        Text("খেলা চালিয়ে যান", fontFamily = HindSiliguriFontFamily, color = GoldBright)
                    }
                }
            )
        }
    }
}
