package shiroikuma.jikan.koyomi

/**
 * The words of the old calendar and the old hours with their readings and a line on what they
 * mean: what the lists opened from 暦 and 和時計 show.
 */
object Jiten {
    /** One word: as written, as read, and a short note in Japanese, English and Czech. */
    class Entry(val kanji: String, val reading: String, private val ja: String, private val en: String, private val cs: String) {
        fun note(language: String): String = when (language) { "ja" -> ja; "cs" -> cs; else -> en }
    }

    private fun e(kanji: String, reading: String, ja: String = "", en: String = "", cs: String = "") = Entry(kanji, reading, ja, en, cs)

    /** 和風月名, from the first month. */
    val MONTHS = listOf(
        e("睦月", "むつき", "一月。親しい人が集まり睦み合う月", "1st month. Month of harmony: families gather", "1. měsíc. Měsíc svornosti: rodiny se scházejí"),
        e("如月", "きさらぎ", "二月。寒さに衣を重ねて着る月（衣更着）", "2nd month. Month of wearing more layers", "2. měsíc. Měsíc dalších vrstev oděvu"),
        e("弥生", "やよい", "三月。草木がいよいよ生い茂る月", "3rd month. Month of new growth", "3. měsíc. Měsíc bujícího růstu"),
        e("卯月", "うづき", "四月。卯の花が咲く月", "4th month. Month of the deutzia blossom", "4. měsíc. Měsíc květu trojpuku"),
        e("皐月", "さつき", "五月。早苗を植える月", "5th month. Month of planting rice", "5. měsíc. Měsíc sázení rýže"),
        e("水無月", "みなづき", "六月。水の月、田に水を引く月", "6th month. Month of water: the paddies are flooded", "6. měsíc. Měsíc vody: zaplavují se rýžová pole"),
        e("文月", "ふみづき", "七月。七夕に文を書く月、稲の穂が含む月", "7th month. Month of letters; the rice ears swell", "7. měsíc. Měsíc psaní; rýže nasazuje klasy"),
        e("葉月", "はづき", "八月。木の葉が落ち始める月", "8th month. Month of falling leaves", "8. měsíc. Měsíc padajícího listí"),
        e("長月", "ながつき", "九月。夜が長くなる月", "9th month. Month of long nights", "9. měsíc. Měsíc dlouhých nocí"),
        e("神無月", "かんなづき", "十月。神々が出雲に集まる月", "10th month. Month without gods: they gather at Izumo", "10. měsíc. Měsíc bez bohů: scházejí se v Izumu"),
        e("霜月", "しもつき", "十一月。霜が降りる月", "11th month. Month of frost", "11. měsíc. Měsíc jinovatky"),
        e("師走", "しわす", "十二月。師も走るほど忙しい月", "12th month. Month when even teachers run", "12. měsíc. Měsíc, kdy běhají i učitelé"),
    )

    private val SIGN_READINGS = listOf("ね", "うし", "とら", "う", "たつ", "み", "うま", "ひつじ", "さる", "とり", "いぬ", "い")
    private val ANIMALS = listOf("鼠" to ("Rat" to "Krysa"), "牛" to ("Ox" to "Buvol"), "虎" to ("Tiger" to "Tygr"), "兎" to ("Rabbit" to "Zajíc"), "竜" to ("Dragon" to "Drak"), "蛇" to ("Snake" to "Had"),
        "馬" to ("Horse" to "Kůň"), "羊" to ("Sheep" to "Ovce"), "猿" to ("Monkey" to "Opice"), "鶏" to ("Rooster" to "Kohout"), "犬" to ("Dog" to "Pes"), "猪" to ("Boar" to "Kanec"))

    private val BELL_READINGS = listOf("あけむつ", "あさいつつ", "ひるよつ", "ひるここのつ", "ひるやつ", "ゆうななつ", "くれむつ", "よいいつつ", "よるよつ", "よるここのつ", "よるやつ", "あかつきななつ")
    // How 国立天文台's 暦Wiki words the four bells it names otherwise, by their place among the twelve.
    private val BELL_OTHER = mapOf(2 to "朝四つ", 7 to "夜五つ", 9 to "暁九つ", 10 to "暁八つ")
    private val BELL_WORDS = mapOf(0 to Triple("夜明け", "Dawn", "Úsvit"), 3 to Triple("正午", "Noon", "Poledne"), 6 to Triple("日暮れ", "Dusk", "Soumrak"), 9 to Triple("真夜中", "Midnight", "Půlnoc"))

    /** The twelve bells, from 明け六つ through the day and from 暮れ六つ through the night. */
    val BELLS = List(12) { i ->
        val night = i >= 6
        val sign = Koyomi.BRANCHES[Futeiji.bellSign(night, i % 6)]
        val w = BELL_WORDS[i]
        e(Futeiji.bellName(night, i % 6), BELL_READINGS[i], (w?.let { it.first + "。" } ?: "") + "${sign}の刻", (w?.let { it.second + ". " } ?: "") + "Hour of $sign", (w?.let { it.third + ". " } ?: "") + "Hodina $sign")
    }

    /** 十二支 as hours, from 子: the animal, the equal hours the sign stands for (its middle on the odd hour), and the bell rung in it. */
    val SIGNS = List(12) { i ->
        val from = (23 + 2 * i) % 24; val to = (from + 2) % 24
        val night = i !in 3..8
        val place = if (night) 6 + (i + 3) % 12 else i - 3
        val bell = BELLS[place]
        val other = BELL_OTHER[place]
        e("${Koyomi.BRANCHES[i]}の刻", SIGN_READINGS[i] + "のこく", "${ANIMALS[i].first}。おおよそ${from}時〜${to}時。鐘は${bell.kanji}（${bell.reading}）" + (other?.let { "、${it}とも" } ?: ""),
            "${ANIMALS[i].second.first}. About $from–$to h. Bell: ${bell.kanji} (${bell.reading})" + (other?.let { ", also $it" } ?: ""),
            "${ANIMALS[i].second.second}. Asi $from–$to h. Zvon: ${bell.kanji} (${bell.reading})" + (other?.let { ", také $it" } ?: ""))
    }

    /** 十二支 by themselves, for 干支. */
    val BRANCHES = List(12) { i -> e(Koyomi.BRANCHES[i].toString(), SIGN_READINGS[i], ANIMALS[i].first, ANIMALS[i].second.first, ANIMALS[i].second.second) }

    /** 六曜 in the order of [Koyomi.ROKUYO]. */
    val ROKUYO = listOf(
        e("大安", "たいあん", "万事に吉", "Lucky all day", "Šťastný celý den"),
        e("赤口", "しゃっこう", "正午ごろのみ吉、ほかは凶", "Lucky only around noon", "Šťastný jen kolem poledne"),
        e("先勝", "せんしょう", "午前は吉、午後は凶", "Lucky in the morning", "Šťastné dopoledne"),
        e("友引", "ともびき", "朝夕は吉、昼は凶。葬儀を避ける", "Lucky except at midday; funerals are avoided", "Šťastný kromě poledne; pohřby se nekonají"),
        e("先負", "せんぶ", "午前は凶、午後は吉", "Lucky in the afternoon", "Šťastné odpoledne"),
        e("仏滅", "ぶつめつ", "万事に凶", "Unlucky all day", "Nešťastný celý den"),
    )

    private val ELEMENTS = listOf(Triple("木", "Wood", "Dřevo"), Triple("火", "Fire", "Oheň"), Triple("土", "Earth", "Země"), Triple("金", "Metal", "Kov"), Triple("水", "Water", "Voda"))
    private val STEM_READINGS = listOf("きのえ", "きのと", "ひのえ", "ひのと", "つちのえ", "つちのと", "かのえ", "かのと", "みずのえ", "みずのと")

    /** 十干, from 甲: the five elements, each as elder and younger. */
    val STEMS = List(10) { i ->
        val el = ELEMENTS[i / 2]; val elder = i % 2 == 0
        e(Koyomi.STEMS[i].toString(), STEM_READINGS[i], el.first + if (elder) "の兄" else "の弟", el.second + if (elder) ", elder" else ", younger", el.third + if (elder) ", starší" else ", mladší")
    }

    private val SEKKI_DATA = listOf(
        Triple("しょうかん", "Lesser cold", "Menší chlad"), Triple("だいかん", "Greater cold", "Větší chlad"), Triple("りっしゅん", "Start of spring", "Začátek jara"), Triple("うすい", "Rain water", "Dešťová voda"),
        Triple("けいちつ", "Insects awaken", "Probouzení hmyzu"), Triple("しゅんぶん", "Spring equinox", "Jarní rovnodennost"), Triple("せいめい", "Clear and bright", "Jasno a čisto"), Triple("こくう", "Grain rain", "Déšť pro obilí"),
        Triple("りっか", "Start of summer", "Začátek léta"), Triple("しょうまん", "Lesser fullness", "Menší plnost"), Triple("ぼうしゅ", "Grain in ear", "Obilí v klasu"), Triple("げし", "Summer solstice", "Letní slunovrat"),
        Triple("しょうしょ", "Lesser heat", "Menší horko"), Triple("たいしょ", "Greater heat", "Větší horko"), Triple("りっしゅう", "Start of autumn", "Začátek podzimu"), Triple("しょしょ", "End of heat", "Konec horka"),
        Triple("はくろ", "White dew", "Bílá rosa"), Triple("しゅうぶん", "Autumn equinox", "Podzimní rovnodennost"), Triple("かんろ", "Cold dew", "Studená rosa"), Triple("そうこう", "Frost falls", "Padá jinovatka"),
        Triple("りっとう", "Start of winter", "Začátek zimy"), Triple("しょうせつ", "Lesser snow", "Menší sníh"), Triple("たいせつ", "Greater snow", "Větší sníh"), Triple("とうじ", "Winter solstice", "Zimní slunovrat"))

    /** 二十四節気 in the order of [Koyomi.SEKKI], with the sun's longitude each begins at. */
    val SEKKI = List(24) { i ->
        val lon = (285 + 15 * i) % 360
        e(Koyomi.SEKKI[i], SEKKI_DATA[i].first, "太陽黄経 $lon°", "${SEKKI_DATA[i].second}. Sun at $lon°", "${SEKKI_DATA[i].third}. Slunce na $lon°")
    }

    /** 十二直 in the order of [Koyomi.CHOKU]: the reading 国立天文台's 暦Wiki gives and the Sino-Japanese one; the Japanese meanings as the Japanese Wikipedia's table has them. */
    val CHOKU = listOf(
        e("建", "たつ・けん", "万物を建て生じる日", "A day to begin things", "Den pro začátky"),
        e("除", "のぞく・じょ", "障害を取り除く日", "A day to clear obstacles away", "Den k odstraňování překážek"),
        e("満", "みつ・まん", "全てが満たされる日", "A day when all is fulfilled", "Den, kdy se vše naplní"),
        e("平", "たいら・へい", "物事が平らになる日", "A day when things level out", "Den, kdy se věci urovnají"),
        e("定", "さだん・てい", "善悪が定まる日", "A day when good and ill are settled", "Den, kdy se rozhoduje o dobrém a zlém"),
        e("執", "とる・しつ", "執り行う日", "A day to carry things out", "Den k vykonání věcí"),
        e("破", "やぶる・は", "物事を突破する日", "A day to break through", "Den k prolomení"),
        e("危", "あやふ・き", "物事を危惧する日", "A day for caution", "Den opatrnosti"),
        e("成", "なる・せい", "物事が成就する日", "A day when things come to fruition", "Den, kdy se věci dovrší"),
        e("納", "おさん・のう", "物事を納め入れる日", "A day to gather things in", "Den ke sklízení a ukládání"),
        e("開", "ひらく・かい", "開き通じる日", "A day when the way opens", "Den, kdy se cesty otevírají"),
        e("閉", "とづ・へい", "閉じ込める日", "A day of closing in", "Den uzavírání"),
    )

    /** 七十二候 in the order of [Koyomi.KO], from 立春: reading and meaning from [KO_DATA]. */
    val KO = List(72) { i -> e(Koyomi.KO[i], KO_DATA[i][0], KO_DATA[i][1], KO_DATA[i][2], KO_DATA[i][3]) }
}
