package com.example.game

object BoardData {

    const val START_BONUS = 200
    const val JAIL_TILE_INDEX = 10
    const val JAIL_BAIL = 50
    const val BOARD_SIZE = 40

    val tiles: List<BoardTile> = listOf(
        // Side 1: Bottom (0 -> 10, right to left)
        BoardTile(0, "শুরু / যাত্রা", "শুরু/যাত্রা", TileType.START),
        BoardTile(
            1, "বগুড়া", "বগুড়া", TileType.PROPERTY, ColorGroup.LIGHT_BROWN,
            price = 60, houseCost = 50, rents = listOf(6, 30, 80, 140, 200, 250)
        ),
        BoardTile(
            2, "পাবনা", "পাবনা", TileType.PROPERTY, ColorGroup.LIGHT_BROWN,
            price = 60, houseCost = 50, rents = listOf(6, 30, 80, 140, 200, 250)
        ),
        BoardTile(
            3, "সিরাজগঞ্জ", "সিরাজগঞ্জ", TileType.PROPERTY, ColorGroup.LIGHT_BROWN,
            price = 60, houseCost = 50, rents = listOf(10, 35, 85, 145, 205, 250)
        ),
        BoardTile(4, "ভাগ্য পরীক্ষা", "ভাগ্য", TileType.FORTUNE),
        BoardTile(5, "কমলাপুর স্টেশন", "কমলাপুর", TileType.STATION, price = 200),
        BoardTile(
            6, "রংপুর", "রংপুর", TileType.PROPERTY, ColorGroup.SKY_BLUE,
            price = 100, houseCost = 50, rents = listOf(10, 60, 160, 280, 410, 550)
        ),
        BoardTile(
            7, "দিনাজপুর", "দিনাজপুর", TileType.PROPERTY, ColorGroup.SKY_BLUE,
            price = 100, houseCost = 50, rents = listOf(10, 60, 160, 280, 410, 550)
        ),
        BoardTile(
            8, "নীলফামারী", "নীলফামারী", TileType.PROPERTY, ColorGroup.SKY_BLUE,
            price = 120, houseCost = 50, rents = listOf(14, 65, 170, 290, 420, 550)
        ),
        BoardTile(9, "সুযোগ গ্রহণ", "সুযোগ", TileType.CHANCE),
        BoardTile(10, "জেল / পরিদর্শক", "জেল/ভিজিট", TileType.JAIL),

        // Side 2: Left (11 -> 19, bottom to top)
        BoardTile(
            11, "ময়মনসিংহ", "ময়মনসিংহ", TileType.PROPERTY, ColorGroup.PINK,
            price = 140, houseCost = 100, rents = listOf(16, 80, 220, 380, 560, 750)
        ),
        BoardTile(12, "বিদ্যুৎ সুবিধা", "বিদ্যুৎ", TileType.UTILITY, price = 150),
        BoardTile(
            13, "জামালপুর", "জামালপুর", TileType.PROPERTY, ColorGroup.PINK,
            price = 140, houseCost = 100, rents = listOf(16, 80, 220, 380, 560, 750)
        ),
        BoardTile(
            14, "শেরপুর", "শেরপুর", TileType.PROPERTY, ColorGroup.PINK,
            price = 160, houseCost = 100, rents = listOf(20, 85, 230, 395, 575, 750)
        ),
        BoardTile(15, "চট্টগ্রাম স্টেশন", "চট্টগ্রাম", TileType.STATION, price = 200),
        BoardTile(
            16, "বরিশাল", "বরিশাল", TileType.PROPERTY, ColorGroup.ORANGE,
            price = 180, houseCost = 100, rents = listOf(22, 110, 300, 520, 740, 950)
        ),
        BoardTile(
            17, "পটুয়াখালী", "পটুয়াখালী", TileType.PROPERTY, ColorGroup.ORANGE,
            price = 180, houseCost = 100, rents = listOf(22, 110, 300, 520, 740, 950)
        ),
        BoardTile(
            18, "ভোলা", "ভোলা", TileType.PROPERTY, ColorGroup.ORANGE,
            price = 200, houseCost = 100, rents = listOf(26, 115, 310, 535, 755, 950)
        ),
        BoardTile(
            19, "খুলনা", "খুলনা", TileType.PROPERTY, ColorGroup.RED,
            price = 220, houseCost = 150, rents = listOf(28, 150, 380, 620, 860, 1100)
        ),

        // Side 3: Top (20 -> 30, left to right)
        BoardTile(20, "বিশ্রামাগার", "বিশ্রামাগার", TileType.REST_HOUSE),
        BoardTile(
            21, "যশোর", "যশোর", TileType.PROPERTY, ColorGroup.RED,
            price = 220, houseCost = 150, rents = listOf(28, 150, 380, 620, 860, 1100)
        ),
        BoardTile(
            22, "কুষ্টিয়া", "কুষ্টিয়া", TileType.PROPERTY, ColorGroup.RED,
            price = 240, houseCost = 150, rents = listOf(32, 160, 395, 640, 880, 1100)
        ),
        BoardTile(
            23, "রাজশাহী", "রাজশাহী", TileType.PROPERTY, ColorGroup.YELLOW,
            price = 260, houseCost = 150, rents = listOf(34, 180, 450, 720, 1000, 1275)
        ),
        BoardTile(
            24, "নাটোর", "নাটোর", TileType.PROPERTY, ColorGroup.YELLOW,
            price = 260, houseCost = 150, rents = listOf(34, 180, 450, 720, 1000, 1275)
        ),
        BoardTile(25, "সিলেট স্টেশন", "সিলেট", TileType.STATION, price = 200),
        BoardTile(
            26, "চাঁপাইনবাবগঞ্জ", "চাঁপাইনবাবগঞ্জ", TileType.PROPERTY, ColorGroup.YELLOW,
            price = 280, houseCost = 150, rents = listOf(38, 190, 465, 740, 1020, 1275)
        ),
        BoardTile(
            27, "সিলেট", "সিলেট", TileType.PROPERTY, ColorGroup.GREEN,
            price = 300, houseCost = 200, rents = listOf(42, 220, 520, 820, 1120, 1400)
        ),
        BoardTile(28, "পানি সুবিধা", "পানি", TileType.UTILITY, price = 150),
        BoardTile(
            29, "মৌলভীবাজার", "মৌলভীবাজার", TileType.PROPERTY, ColorGroup.GREEN,
            price = 300, houseCost = 200, rents = listOf(42, 220, 520, 820, 1120, 1400)
        ),

        // Side 4: Right (30 -> 39, top to bottom)
        BoardTile(30, "জেলে যাও", "জেলে যাও", TileType.GO_TO_JAIL),
        BoardTile(
            31, "শ্রীমঙ্গল", "শ্রীমঙ্গল", TileType.PROPERTY, ColorGroup.GREEN,
            price = 320, houseCost = 200, rents = listOf(46, 230, 540, 845, 1145, 1400)
        ),
        BoardTile(
            32, "চট্টগ্রাম", "চট্টগ্রাম", TileType.PROPERTY, ColorGroup.DARK_BLUE,
            price = 350, houseCost = 200, rents = listOf(50, 250, 560, 880, 1200, 1500)
        ),
        BoardTile(
            33, "কক্সবাজার", "কক্সবাজার", TileType.PROPERTY, ColorGroup.DARK_BLUE,
            price = 350, houseCost = 200, rents = listOf(50, 250, 560, 880, 1200, 1500)
        ),
        BoardTile(
            34, "বান্দরবান", "বান্দরবান", TileType.PROPERTY, ColorGroup.DARK_BLUE,
            price = 350, houseCost = 200, rents = listOf(50, 250, 560, 880, 1200, 1500)
        ),
        BoardTile(35, "রাজশাহী স্টেশন", "রাজশাহী", TileType.STATION, price = 200),
        BoardTile(
            36, "ধানমন্ডি", "ধানমন্ডি", TileType.PROPERTY, ColorGroup.PURPLE,
            price = 380, houseCost = 200, rents = listOf(60, 300, 700, 1120, 1550, 2000)
        ),
        BoardTile(
            37, "বনানী", "বনানী", TileType.PROPERTY, ColorGroup.PURPLE,
            price = 380, houseCost = 200, rents = listOf(60, 300, 700, 1120, 1550, 2000)
        ),
        BoardTile(38, "কর পরিশোধ", "কর দিন", TileType.TAX),
        BoardTile(
            39, "গুলশান", "গুলশান", TileType.PROPERTY, ColorGroup.PURPLE,
            price = 400, houseCost = 200, rents = listOf(75, 325, 750, 1180, 1600, 2000)
        )
    )

    val stationIndices: List<Int> = listOf(5, 15, 25, 35)
    val utilityIndices: List<Int> = listOf(12, 28)

    // Deck A: ভাগ্য পরীক্ষা (Fortune Check — Risk, Fines & Audits)
    val fortuneCards: List<EventCard> = listOf(
        EventCard(
            id = "f1",
            deckType = CardDeckType.FORTUNE,
            titleBn = "আয়কর / অডিট ধরা পড়ল",
            descriptionBn = "ব্যাংকে ৳100 জরিমানা পরিশোধ করুন।",
            actionType = CardActionType.CASH,
            amount = -100
        ),
        EventCard(
            id = "f2",
            deckType = CardDeckType.FORTUNE,
            titleBn = "অপ্রত্যাশিত মেরামত",
            descriptionBn = "প্রতি বাড়ির জন্য ৳25 এবং প্রতি হোটেলের জন্য ৳100 পরিশোধ করুন।",
            actionType = CardActionType.REPAIR,
            perHouseCost = 25,
            perHotelCost = 100
        ),
        EventCard(
            id = "f3",
            deckType = CardDeckType.FORTUNE,
            titleBn = "সড়ক ও ড্রেনেজ উন্নয়ন ফি",
            descriptionBn = "ব্যাংকে ৳150 উন্নয়ন ফি জমা দিন।",
            actionType = CardActionType.CASH,
            amount = -150
        ),
        EventCard(
            id = "f4",
            deckType = CardDeckType.FORTUNE,
            titleBn = "ভুল হিসাবের জরিমানা",
            descriptionBn = "ব্যাংকে ৳50 জরিমানা পরিশোধ করুন।",
            actionType = CardActionType.CASH,
            amount = -50
        ),
        EventCard(
            id = "f5",
            deckType = CardDeckType.FORTUNE,
            titleBn = "আদালতের তলব",
            descriptionBn = "সরাসরি জেলে যান (শুরু/যাত্রা বোনাস পাবেন না)।",
            actionType = CardActionType.MOVE_TO_JAIL
        ),
        EventCard(
            id = "f6",
            deckType = CardDeckType.FORTUNE,
            titleBn = "চিকিৎসা / জরুরি খরচ",
            descriptionBn = "জরুরি প্রয়োজনে ব্যাংকে ৳120 প্রদান করুন।",
            actionType = CardActionType.CASH,
            amount = -120
        ),
        EventCard(
            id = "f7",
            deckType = CardDeckType.FORTUNE,
            titleBn = "বন্ধকী কিস্তি বকেয়া",
            descriptionBn = "ব্যাংকে ৳80 কিস্তি পরিশোধ করুন।",
            actionType = CardActionType.CASH,
            amount = -80
        ),
        EventCard(
            id = "f8",
            deckType = CardDeckType.FORTUNE,
            titleBn = "মন্দার ধাক্কা",
            descriptionBn = "ব্যবসায়িক মন্দায় ব্যাংকে ৳100 পরিশোধ করুন।",
            actionType = CardActionType.CASH,
            amount = -100
        )
    )

    // Deck B: সুযোগ গ্রহণ (Chance — Bonuses, Movement & Perks)
    val chanceCards: List<EventCard> = listOf(
        EventCard(
            id = "c1",
            deckType = CardDeckType.CHANCE,
            titleBn = "যাত্রা/শুরুতে ফিরে যান",
            descriptionBn = "সরাসরি শুরু/যাত্রা ঘরে যান এবং ৳200 বোনাস নিন।",
            actionType = CardActionType.MOVE_TO_START
        ),
        EventCard(
            id = "c2",
            deckType = CardDeckType.CHANCE,
            titleBn = "দ্রুত ভ্রমণ",
            descriptionBn = "নিকটতম স্টেশনে যান। মালিক না থাকলে কিনুন, অন্যথায় দ্বিগুণ ভাড়া দিন।",
            actionType = CardActionType.MOVE_TO_NEAREST_STATION
        ),
        EventCard(
            id = "c3",
            deckType = CardDeckType.CHANCE,
            titleBn = "নগদ বোনাস",
            descriptionBn = "ব্যাংক থেকে ৳150 বোনাস গ্রহণ করুন।",
            actionType = CardActionType.CASH,
            amount = 150
        ),
        EventCard(
            id = "c4",
            deckType = CardDeckType.CHANCE,
            titleBn = "লটারি / র‍্যাফেল জয়",
            descriptionBn = "অভিনন্দন! ব্যাংক থেকে ৳200 পুরস্কার নিন।",
            actionType = CardActionType.CASH,
            amount = 200
        ),
        EventCard(
            id = "c5",
            deckType = CardDeckType.CHANCE,
            titleBn = "জেল থেকে মুক্তির পাস",
            descriptionBn = "নিজের কাছে রাখুন — বিনা মূল্যে জেল থেকে মুক্ত হতে বা অন্যের কাছে বিক্রি করতে পারবেন।",
            actionType = CardActionType.JAIL_FREE
        ),
        EventCard(
            id = "c6",
            deckType = CardDeckType.CHANCE,
            titleBn = "৩ ঘর পিছিয়ে যান",
            descriptionBn = "বর্তমান অবস্থান থেকে ৩ ঘর পিছিয়ে সেই ঘরের নিয়ম পালন করুন।",
            actionType = CardActionType.MOVE_BACK_3
        ),
        EventCard(
            id = "c7",
            deckType = CardDeckType.CHANCE,
            titleBn = "জন্মদিন / উৎসবের উপহার",
            descriptionBn = "প্রতিটি সক্রিয় খেলোয়াড়ের কাছ থেকে ৳50 করে উপহার নিন।",
            actionType = CardActionType.COLLECT_ALL,
            amount = 50
        ),
        EventCard(
            id = "c8",
            deckType = CardDeckType.CHANCE,
            titleBn = "বিদ্যুৎ/পানি ছাড়",
            descriptionBn = "পরবর্তী বিদ্যুৎ বা পানি সুবিধার ভাড়ায় ৫০% ছাড় পাবেন।",
            actionType = CardActionType.UTILITY_BUFF
        )
    )

    fun tilesInGroup(group: ColorGroup): List<BoardTile> =
        tiles.filter { it.colorGroup == group }

    fun nearestStationFrom(currentPos: Int): Int {
        for (offset in 1..BOARD_SIZE) {
            val idx = (currentPos + offset) % BOARD_SIZE
            if (idx in stationIndices) return idx
        }
        return stationIndices.first()
    }
}
