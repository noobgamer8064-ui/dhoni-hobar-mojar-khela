package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.*
import com.example.ui.theme.*

/**
 * Interactive Card Inspector Popup when tapping any board tile.
 * Shows full land price, rent ladder, house/hotel cost, mortgage value,
 * and immediate Bengali action buttons for owned tiles.
 */
@Composable
fun PropertyInspectorDialog(
    state: GameState,
    tileIndex: Int,
    onBuildHouse: () -> Unit,
    onSellHouse: () -> Unit,
    onMortgage: () -> Unit,
    onRedeem: () -> Unit,
    onSellToBank: () -> Unit,
    onDismiss: () -> Unit
) {
    val tile = state.tiles.getOrNull(tileIndex) ?: return
    val ownership = state.ownership[tileIndex]
    val owner = ownership?.let { state.players.getOrNull(it.ownerId) }
    val active = state.activePlayer
    val isMyTurn = active != null && active.id == state.localPlayerId && !active.isBot
    val isOwnedByActive = isMyTurn && ownership?.ownerId == active.id

    val headerColor = tile.colorGroup?.color ?: when (tile.type) {
        TileType.STATION -> Color(0xFF5B21B6)
        TileType.UTILITY -> Color(0xFF0E7490)
        TileType.START -> Color(0xFFB45309)
        TileType.JAIL -> Color(0xFF991B1B)
        TileType.REST_HOUSE -> Color(0xFF0369A1)
        TileType.GO_TO_JAIL -> Color(0xFF9D174D)
        TileType.FORTUNE -> Color(0xFF15803D)
        TileType.CHANCE -> Color(0xFFC2410C)
        TileType.TAX -> Color(0xFFB91C1C)
        TileType.PROPERTY -> EmeraldFeltBright
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(TileIvory)
                .border(2.5.dp, headerColor, RoundedCornerShape(22.dp))
        ) {
            // Title Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.nameBn,
                        fontFamily = NotoSerifBengaliFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    tile.colorGroup?.let {
                        Text(
                            text = "${it.labelBn} সেট",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (owner != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(owner.colorOption.color.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .border(1.dp, owner.colorOption.color.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PetAvatarIcon(pet = owner.pet, size = 22.dp)
                            Text(
                                text = "মালিক: ${owner.name}",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TileInk
                            )
                        }
                        if (ownership.isMortgaged) {
                            Text(
                                text = "বন্ধক",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoneyLossRed
                            )
                        } else if (ownership.hasHotel) {
                            Text(
                                text = "হোটেল",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = HotelRed
                            )
                        } else if (ownership.houses > 0) {
                            Text(
                                text = "${ownership.houses}টি বাড়ি",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = HouseGreen
                            )
                        }
                    }
                }

                when (tile.type) {
                    TileType.PROPERTY -> {
                        InspectorRow("জমির মূল্য", GameEngine.formatTaka(tile.price), highlight = true)
                        InspectorRow("প্রতি বাড়ি / হোটেল খরচ", GameEngine.formatTaka(tile.houseCost))
                        HorizontalDivider(color = TileBorderColor.copy(alpha = 0.2f))
                        InspectorRow("মূল ভাড়া (সেট হলে ২×)", GameEngine.formatTaka(tile.rents.getOrElse(0) { 0 }))
                        InspectorRow("১টি বাড়ি ভাড়া", GameEngine.formatTaka(tile.rents.getOrElse(1) { 0 }))
                        InspectorRow("২টি বাড়ি ভাড়া", GameEngine.formatTaka(tile.rents.getOrElse(2) { 0 }))
                        InspectorRow("৩টি বাড়ি ভাড়া", GameEngine.formatTaka(tile.rents.getOrElse(3) { 0 }))
                        InspectorRow("৪টি বাড়ি ভাড়া", GameEngine.formatTaka(tile.rents.getOrElse(4) { 0 }))
                        InspectorRow("হোটেল ভাড়া", GameEngine.formatTaka(tile.rents.getOrElse(5) { 0 }), highlight = true)
                        HorizontalDivider(color = TileBorderColor.copy(alpha = 0.2f))
                        InspectorRow("বন্ধক মূল্য (৫০%)", GameEngine.formatTaka(tile.mortgageValue))
                        InspectorRow("মুক্ত করার খরচ (৫৫%)", GameEngine.formatTaka(tile.redeemCost))
                    }
                    TileType.STATION -> {
                        InspectorRow("স্টেশনের মূল্য", GameEngine.formatTaka(tile.price), highlight = true)
                        InspectorRow("১টি স্টেশন ভাড়া", "৳25")
                        InspectorRow("২টি স্টেশন ভাড়া", "৳50")
                        InspectorRow("৩টি স্টেশন ভাড়া", "৳100")
                        InspectorRow("৪টি স্টেশন ভাড়া", "৳200", highlight = true)
                        InspectorRow("বন্ধক মূল্য", GameEngine.formatTaka(tile.mortgageValue))
                    }
                    TileType.UTILITY -> {
                        InspectorRow("সুবিধার মূল্য", GameEngine.formatTaka(tile.price), highlight = true)
                        InspectorRow("১টি সুবিধা", "৪ × ছক্কার যোগফল")
                        InspectorRow("২টি সুবিধা", "১০ × ছক্কার যোগফল", highlight = true)
                        InspectorRow("বন্ধক মূল্য", GameEngine.formatTaka(tile.mortgageValue))
                    }
                    TileType.START -> Text("এই ঘর অতিক্রম বা এখানে পৌঁছালে পাবেন ৳200 বেতন বোনাস!", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.JAIL -> Text("সাধারণভাবে পড়লে কেবল পরিদর্শক। আটক থাকলে ডাবল বা ৳50 জামিনে মুক্ত হওয়া যাবে।", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.REST_HOUSE -> Text("সম্পূর্ণ নিরাপদ বিশ্রামাগার — কোনো ভাড়া বা জরিমানা নেই।", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.GO_TO_JAIL -> Text("এখানে পড়লে সরাসরি জেলে যেতে হবে (শুরু/যাত্রা বোনাস মিলবে না)।", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.FORTUNE -> Text("ভাগ্য পরীক্ষা ডেক থেকে একটি কার্ড তুলে নিয়ম পালন করুন।", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.CHANCE -> Text("সুযোগ গ্রহণ ডেক থেকে একটি কার্ড তুলুন — বোনাস, ভ্রমণ বা বিশেষ সুবিধা!", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                    TileType.TAX -> Text("নির্বাচিত নিয়ম অনুযায়ী ফ্ল্যাট ৳200 অথবা নগদের 10% কর পরিশোধ করুন।", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk)
                }

                // Immediate owner action buttons (as specified in PDF Page 5!)
                if (isOwnedByActive && tile.isPurchasable) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val canBuild = GameEngine.canBuildHouse(state, active.id, tileIndex)
                    val canSellHouse = GameEngine.canSellHouse(state, active.id, tileIndex)
                    val canMortgage = GameEngine.canMortgage(state, active.id, tileIndex)
                    val canRedeem = GameEngine.canRedeem(state, active.id, tileIndex)
                    val canSellBank = GameEngine.canSellPropertyToBank(state, active.id, tileIndex)

                    if (tile.type == TileType.PROPERTY) {
                        val nextLabel = if (ownership.houses >= 4) "হোটেল বসান (৳${tile.houseCost})" else "বাড়ি বসান (৳${tile.houseCost})"
                        Button(
                            onClick = onBuildHouse,
                            enabled = canBuild,
                            colors = ButtonDefaults.buttonColors(containerColor = HouseGreen, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("build_house_button")
                        ) {
                            Icon(Icons.Filled.AddHome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(nextLabel, fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                        }
                        if (canSellHouse) {
                            OutlinedButton(
                                onClick = onSellHouse,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("বাড়ি/হোটেল বিক্রি (+${GameEngine.formatTaka(tile.houseCost / 2)})", fontFamily = HindSiliguriFontFamily, color = TileInk)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (ownership.isMortgaged) {
                            Button(
                                onClick = onRedeem,
                                enabled = canRedeem,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldFeltBright, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("মুক্ত করুন\n৳${tile.redeemCost}", fontFamily = HindSiliguriFontFamily, fontSize = 11.5.sp, textAlign = TextAlign.Center)
                            }
                        } else {
                            Button(
                                onClick = onMortgage,
                                enabled = canMortgage,
                                colors = ButtonDefaults.buttonColors(containerColor = InfoAmber, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("বন্ধক\n+৳${tile.mortgageValue}", fontFamily = HindSiliguriFontFamily, fontSize = 11.5.sp, textAlign = TextAlign.Center)
                            }
                        }
                        Button(
                            onClick = onSellToBank,
                            enabled = canSellBank,
                            colors = ButtonDefaults.buttonColors(containerColor = MoneyLossRed, contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "বিক্রি\n+৳${GameEngine.bankSellValue(tile, ownership)}",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 13.sp,
            color = if (highlight) TileInk else TileSubInk,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 13.sp,
            color = if (highlight) EmeraldFeltMid else TileInk,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun BuyPropertyDialog(
    tile: BoardTile,
    player: PlayerState,
    onBuy: () -> Unit,
    onAuction: () -> Unit
) {
    val canAfford = player.cash >= tile.price
    val headerColor = tile.colorGroup?.color ?: EmeraldFeltBright

    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(TileIvory)
                .border(3.dp, headerColor, RoundedCornerShape(22.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tile.nameBn,
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "মূল্য: ${GameEngine.formatTaka(tile.price)}",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TileInk
                )
                Text(
                    text = "${player.name}-এর বর্তমান নগদ: ${GameEngine.formatTaka(player.cash)}",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 13.sp,
                    color = TileSubInk
                )
                if (tile.type == TileType.PROPERTY && tile.rents.isNotEmpty()) {
                    Text(
                        text = "মূল ভাড়া ${GameEngine.formatTaka(tile.rents[0])} • হোটেল ${GameEngine.formatTaka(tile.rents.last())}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 12.sp,
                        color = EmeraldFeltMid
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onBuy,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyGainGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dialog_buy_button")
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canAfford) "ক্রয় করুন (${GameEngine.formatTaka(tile.price)})" else "পর্যাপ্ত টাকা নেই",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onAuction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dialog_auction_button")
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = InfoAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "নিলাম / এড়িয়ে যান",
                        fontFamily = HindSiliguriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TileInk
                    )
                }
            }
        }
    }
}

@Composable
fun AuctionDialog(
    state: GameState,
    auction: AuctionState,
    onBid: (Int) -> Unit,
    onPass: () -> Unit
) {
    val tile = state.tiles[auction.tileIndex]
    val bidder = auction.currentBidderId?.let { state.players.getOrNull(it) }
    val highest = auction.highestBidderId?.let { state.players.getOrNull(it) }
    val minNextBid = if (auction.highestBidderId == null) auction.currentBid else auction.currentBid + 20

    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(TileIvory)
                .border(3.dp, GoldDeep, RoundedCornerShape(22.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GoldDeep)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "নিলাম: ${tile.nameBn}",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "বর্তমান সর্বোচ্চ দর: ${GameEngine.formatTaka(auction.currentBid)}",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TileInk
                )
                Text(
                    text = highest?.let { "শীর্ষ দরদাতা: ${it.name}" } ?: "এখনো কোনো দর পড়েনি",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 13.sp,
                    color = TileSubInk
                )
                if (bidder != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .background(bidder.colorOption.color.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        PetAvatarIcon(pet = bidder.pet, size = 24.dp)
                        Text(
                            text = "${bidder.name}-এর পালা (${GameEngine.formatTaka(bidder.cash)})",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TileInk
                        )
                    }

                    if (bidder.id == state.localPlayerId && !bidder.isBot) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onBid(20) },
                                enabled = bidder.cash >= minNextBid,
                                colors = ButtonDefaults.buttonColors(containerColor = MoneyGainGreen, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    text = if (auction.highestBidderId == null) "৳${auction.currentBid}" else "+৳20",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { onBid(50) },
                                enabled = bidder.cash >= (if (auction.highestBidderId == null) auction.currentBid else auction.currentBid + 50),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldFeltBright, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("+৳50", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onPass,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("বাদ দিন (পাস)", fontFamily = HindSiliguriFontFamily, color = MoneyLossRed, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = if (bidder.isBot) "এআই বট দর বিবেচনা করছে..." else "${bidder.name} দর বিবেচনা করছেন...",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 13.sp,
                            color = InfoAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AssetManagerDialog(
    state: GameState,
    initialTab: Int = 0, // 0 = নির্মাণ, 1 = বন্ধক/বিক্রি
    onSelectTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val localPlayer = state.localPlayer ?: return
    val ownedTiles = remember(state.ownership, localPlayer.id) {
        state.ownership.entries
            .filter { it.value.ownerId == localPlayer.id }
            .map { state.tiles[it.key] to it.value }
            .sortedBy { it.first.index }
    }
    var tab by remember { mutableIntStateOf(initialTab) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(FrameSurface)
                .border(2.dp, GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (tab == 0) "নির্মাণ ও সম্পত্তি" else "বন্ধক ও বিক্রি",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = WarmCreamText)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("নির্মাণ", tab == 0, { tab = 0 }, Modifier.weight(1f))
                SelectablePill("বন্ধক / বিক্রি", tab == 1, { tab = 1 }, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (ownedTiles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "আপনার এখনো কোনো সম্পত্তি নেই।",
                        fontFamily = HindSiliguriFontFamily,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ownedTiles, key = { it.first.index }) { (tile, own) ->
                        val canBuild = GameEngine.canBuildHouse(state, localPlayer.id, tile.index)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FrameElevated)
                                .border(
                                    1.2.dp,
                                    tile.colorGroup?.color ?: FrameBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectTile(tile.index) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 10.dp, height = 34.dp)
                                        .background(tile.colorGroup?.color ?: GoldPrimary, RoundedCornerShape(4.dp))
                                )
                                Column {
                                    Text(
                                        text = tile.nameBn,
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WarmCreamText
                                    )
                                    val status = when {
                                        own.isMortgaged -> "বন্ধক আছে • মুক্ত করতে ৳${tile.redeemCost}"
                                        own.hasHotel -> "হোটেল নির্মিত"
                                        own.houses > 0 -> "${own.houses}টি বাড়ি • পরবর্তী খরচ ৳${tile.houseCost}"
                                        else -> "মূল্য ৳${tile.price} • বন্ধক ৳${tile.mortgageValue}"
                                    }
                                    Text(status, fontFamily = HindSiliguriFontFamily, fontSize = 11.sp, color = MutedSlate)
                                }
                            }
                            if (canBuild && tab == 0) {
                                Box(
                                    modifier = Modifier
                                        .background(HouseGreen, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("বসান", fontFamily = HindSiliguriFontFamily, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GoldBright)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
fun TradeBuilderDialog(
    state: GameState,
    onSubmit: (TradeOffer) -> Unit,
    onDismiss: () -> Unit
) {
    val active = state.activePlayer ?: return
    val partners = GameEngine.activePlayers(state).filter { it.id != active.id }
    if (partners.isEmpty()) return

    var targetId by remember { mutableIntStateOf(partners.first().id) }
    val target = partners.firstOrNull { it.id == targetId } ?: partners.first()

    var offeredTiles by remember { mutableStateOf(setOf<Int>()) }
    var requestedTiles by remember { mutableStateOf(setOf<Int>()) }
    var offeredCash by remember { mutableIntStateOf(0) }
    var requestedCash by remember { mutableIntStateOf(0) }

    val myTiles = state.ownership.filterValues { it.ownerId == active.id && it.houses == 0 }.keys.map { state.tiles[it] }
    val theirTiles = state.ownership.filterValues { it.ownerId == target.id && it.houses == 0 }.keys.map { state.tiles[it] }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(FrameSurface)
                .border(2.dp, GoldPrimary, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "খেলোয়াড় লেনদেন",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = WarmCreamText)
                }
            }

            // Select partner
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                partners.forEach { p ->
                    SelectablePill(
                        text = p.name,
                        selected = p.id == target.id,
                        onClick = {
                            targetId = p.id
                            requestedTiles = emptySet()
                            requestedCash = 0
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("আপনি দেবেন (নগদ: ৳$offeredCash)", fontFamily = HindSiliguriFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MoneyGainGreen)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 50, 100, 200).forEach { amt ->
                            SelectablePill(
                                text = "৳$amt",
                                selected = offeredCash == amt,
                                onClick = { if (amt <= active.cash) offeredCash = amt },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (myTiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        myTiles.forEach { t ->
                            val picked = t.index in offeredTiles
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (picked) MoneyGainGreen.copy(alpha = 0.25f) else FrameElevated)
                                    .clickable {
                                        offeredTiles = if (picked) offeredTiles - t.index else offeredTiles + t.index
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${t.nameBn} (৳${t.price})", fontFamily = HindSiliguriFontFamily, color = WarmCreamText, fontSize = 13.sp)
                                Icon(if (picked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank, contentDescription = null, tint = GoldBright)
                            }
                        }
                    }
                }
                item {
                    HorizontalDivider(color = FrameBorder)
                    Text("আপনি চাইবেন (${target.name} — নগদ: ৳$requestedCash)", fontFamily = HindSiliguriFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = GoldBright)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 50, 100, 200).forEach { amt ->
                            SelectablePill(
                                text = "৳$amt",
                                selected = requestedCash == amt,
                                onClick = { if (amt <= target.cash) requestedCash = amt },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (theirTiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        theirTiles.forEach { t ->
                            val picked = t.index in requestedTiles
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (picked) GoldPrimary.copy(alpha = 0.25f) else FrameElevated)
                                    .clickable {
                                        requestedTiles = if (picked) requestedTiles - t.index else requestedTiles + t.index
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${t.nameBn} (৳${t.price})", fontFamily = HindSiliguriFontFamily, color = WarmCreamText, fontSize = 13.sp)
                                Icon(if (picked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank, contentDescription = null, tint = GoldBright)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        TradeOffer(
                            fromPlayerId = active.id,
                            toPlayerId = target.id,
                            offeredTileIndices = offeredTiles,
                            requestedTileIndices = requestedTiles,
                            offeredCash = offeredCash,
                            requestedCash = requestedCash
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldInk),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("প্রস্তাব পাঠান", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TradeConfirmDialog(
    state: GameState,
    offer: TradeOffer,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val from = state.players.getOrNull(offer.fromPlayerId) ?: return
    val to = state.players.getOrNull(offer.toPlayerId) ?: return

    Dialog(onDismissRequest = onDecline) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(TileIvory)
                .border(3.dp, GoldDeep, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "লেনদেন নিশ্চিতকরণ",
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TileInk
            )
            Text(
                text = "${from.name} → ${to.name}",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldFeltMid
            )
            val offeredText = buildList {
                if (offer.offeredCash > 0) add(GameEngine.formatTaka(offer.offeredCash))
                offer.offeredTileIndices.forEach { add(state.tiles[it].nameBn) }
            }.joinToString(", ").ifEmpty { "কিছুই নয়" }

            val reqText = buildList {
                if (offer.requestedCash > 0) add(GameEngine.formatTaka(offer.requestedCash))
                offer.requestedTileIndices.forEach { add(state.tiles[it].nameBn) }
            }.joinToString(", ").ifEmpty { "কিছুই নয়" }

            Text("দিচ্ছেন: $offeredText", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk, textAlign = TextAlign.Center)
            Text("চাইছেন: $reqText", fontFamily = HindSiliguriFontFamily, fontSize = 13.5.sp, color = TileInk, textAlign = TextAlign.Center)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("বাতিল", fontFamily = HindSiliguriFontFamily, color = MoneyLossRed, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = MoneyGainGreen, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("সম্মত", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MatchLogDialog(
    state: GameState,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = খেলোয়াড় তালিকা, 1 = খেলার লগ

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 510.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(FrameSurface)
                .border(2.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "খেলার ইতিহাস ও খেলোয়াড়",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = WarmCreamText)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("খেলোয়াড় (${state.players.size})", tab == 0, { tab = 0 }, Modifier.weight(1f))
                SelectablePill("খেলার লগ (${state.logs.size})", tab == 1, { tab = 1 }, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (tab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(state.players, key = { it.id }) { p ->
                        val isActive = p.id == state.activePlayer?.id && !p.isBankrupt
                        val isMe = p.id == state.localPlayerId
                        val props = GameEngine.ownedTileCount(state, p.id)
                        val nw = GameEngine.calculateNetWorth(state, p)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) EmeraldFeltMid else FrameElevated)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) GoldBright else p.colorOption.color.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(TileIvory, CircleShape)
                                        .border(2.dp, p.colorOption.color, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PetAvatarIcon(pet = p.pet, size = 25.dp)
                                }
                                Column {
                                    Text(
                                        text = p.name + if (isMe) " (আপনি)" else "",
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WarmCreamText
                                    )
                                    val statusText = when {
                                        p.isBankrupt -> "দেউলিয়া"
                                        p.connectionStatus == ConnectionStatus.DISCONNECTED -> "সংযোগ বিচ্ছিন্ন"
                                        p.inJail -> "জেলে • $props জমি"
                                        else -> "$props জমি • মোট ${GameEngine.formatTaka(nw)}"
                                    }
                                    Text(
                                        text = statusText,
                                        fontFamily = HindSiliguriFontFamily,
                                        fontSize = 11.sp,
                                        color = if (p.isBankrupt || p.connectionStatus == ConnectionStatus.DISCONNECTED) MoneyLossRed else MutedSlate
                                    )
                                }
                            }
                            Text(
                                text = GameEngine.formatTaka(p.cash),
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.logs, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FrameElevated, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(7.dp)
                                    .background(entry.accentColor ?: MutedSlate, CircleShape)
                            )
                            Column {
                                Text(
                                    text = entry.textBn,
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.5.sp,
                                    color = WarmCreamText
                                )
                                Text(
                                    text = "রাউন্ড ${entry.roundNumber}",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 10.sp,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    state: GameState,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val winner = state.winnerId?.let { state.players.getOrNull(it) }
    val ranked = remember(state.players, state.ownership) {
        state.players.sortedByDescending { GameEngine.calculateNetWorth(state, it) }
    }

    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(FrameSurface)
                .border(3.dp, GoldBright, RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "বিজয়ী",
                tint = GoldBright,
                modifier = Modifier.size(54.dp)
            )
            Text(
                text = "বিজয়ী: ${winner?.name.orEmpty()}!",
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Text(
                text = state.winReasonBn,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 13.5.sp,
                color = WarmCreamText,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ranked.forEachIndexed { idx, p ->
                    val nw = GameEngine.calculateNetWorth(state, p)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FrameElevated, RoundedCornerShape(10.dp))
                            .border(1.dp, p.colorOption.color.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("${idx + 1}.", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold, color = GoldBright)
                            PetAvatarIcon(pet = p.pet, size = 24.dp)
                            Text(p.name, fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold, color = WarmCreamText)
                        }
                        Text(
                            text = if (p.isBankrupt) "দেউলিয়া" else GameEngine.formatTaka(nw),
                            fontFamily = HindSiliguriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (p.isBankrupt) MoneyLossRed else MoneyGainGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onPlayAgain,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldInk),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("আবার খেলুন", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            OutlinedButton(
                onClick = onBackToLobby,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("লবিতে ফিরে যান", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold, color = WarmCreamText)
            }
        }
    }
}
