package com.example.data.model

data class SurahMetadata(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val verseCount: Int,
    val type: String
) {
    val typeAr: String
        get() = if (type.lowercase() == "meccan" || type.lowercase() == "mecca") "مَكِّيَّةٌ" else "مَدَنِيَّةٌ"
}

object QuranMetadata {
    val ALL_SURAHS = listOf(
        SurahMetadata(1, "سُورَةُ الْفَاتِحَةِ", "Al-Fatiha", 7, "Meccan"),
        SurahMetadata(2, "سُورَةُ الْبَقَرَةِ", "Al-Baqarah", 286, "Medinan"),
        SurahMetadata(3, "سُورَةُ آلِ عِمْرَانَ", "Ali 'Imran", 200, "Medinan"),
        SurahMetadata(4, "سُورَةُ النِّسَاءِ", "An-Nisa", 176, "Medinan"),
        SurahMetadata(5, "سُورَةُ الْمَائِدَةِ", "Al-Ma'idah", 120, "Medinan"),
        SurahMetadata(6, "سُورَةُ الْأَنْعَامِ", "Al-An'am", 165, "Meccan"),
        SurahMetadata(7, "سُورَةُ الْأَعْرَافِ", "Al-A'raf", 206, "Meccan"),
        SurahMetadata(8, "سُورَةُ الْأَنْفَالِ", "Al-Anfal", 75, "Medinan"),
        SurahMetadata(9, "سُورَةُ التَّوْبَةِ", "At-Tawbah", 129, "Medinan"),
        SurahMetadata(10, "سُورَةُ يُونُسَ", "Yunus", 109, "Meccan"),
        SurahMetadata(11, "سُورَةُ هُودٍ", "Hud", 123, "Meccan"),
        SurahMetadata(12, "سُورَةُ يُوسُفَ", "Yusuf", 111, "Meccan"),
        SurahMetadata(13, "سُورَةُ الرَّعْدِ", "Ar-Ra'd", 43, "Medinan"),
        SurahMetadata(14, "سُورَةُ إِبْرَاهِيمَ", "Ibrahim", 52, "Meccan"),
        SurahMetadata(15, "سُورَةُ الْحِجْرِ", "Al-Hijr", 99, "Meccan"),
        SurahMetadata(16, "سُورَةُ النَّحْلِ", "An-Nahl", 128, "Meccan"),
        SurahMetadata(17, "سُورَةُ الْإِسْرَاءِ", "Al-Isra", 111, "Meccan"),
        SurahMetadata(18, "سُورَةُ الْكَهْفِ", "Al-Kahf", 110, "Meccan"),
        SurahMetadata(19, "سُورَةُ مَرْيَمَ", "Maryam", 98, "Meccan"),
        SurahMetadata(20, "سُورَةُ طٰهٰ", "Taha", 135, "Meccan"),
        SurahMetadata(21, "سُورَةُ الْأَنْبِيَاءِ", "Al-Anbya", 112, "Meccan"),
        SurahMetadata(22, "سُورَةُ الْحَجِّ", "Al-Haj", 78, "Medinan"),
        SurahMetadata(23, "سُورَةُ الْمُؤْمِنُونَ", "Al-Mu'minun", 118, "Meccan"),
        SurahMetadata(24, "سُورَةُ النُّورِ", "An-Nur", 64, "Medinan"),
        SurahMetadata(25, "سُورَةُ الْفُرْقَانِ", "Al-Furqan", 77, "Meccan"),
        SurahMetadata(26, "سُورَةُ الشُّعَرَاءِ", "Ash-Shu'ara", 227, "Meccan"),
        SurahMetadata(27, "سُورَةُ النَّمْلِ", "An-Naml", 93, "Meccan"),
        SurahMetadata(28, "سُورَةُ الْقَصَصِ", "Al-Qasas", 88, "Meccan"),
        SurahMetadata(29, "سُورَةُ الْعَنْكَبُوتِ", "Al-Ankabut", 69, "Meccan"),
        SurahMetadata(30, "سُورَةُ الرُّومِ", "Ar-Rum", 60, "Meccan"),
        SurahMetadata(31, "سُورَةُ لُقْمَانَ", "Luqman", 34, "Meccan"),
        SurahMetadata(32, "سُورَةُ السَّجْدَةِ", "As-Sajdah", 30, "Meccan"),
        SurahMetadata(33, "سُورَةُ الْأَحْزَابِ", "Al-Ahzab", 73, "Medinan"),
        SurahMetadata(34, "سُورَةُ سَبَإٍ", "Saba", 54, "Meccan"),
        SurahMetadata(35, "سُورَةُ فَاطِرٍ", "Fatir", 45, "Meccan"),
        SurahMetadata(36, "سُورَةُ يس", "Ya-Sin", 83, "Meccan"),
        SurahMetadata(37, "سُورَةُ الصَّافَّاتِ", "As-Saffat", 182, "Meccan"),
        SurahMetadata(38, "سُورَةُ ص", "Sad", 88, "Meccan"),
        SurahMetadata(39, "سُورَةُ الزُّمَرِ", "Az-Zumar", 75, "Meccan"),
        SurahMetadata(40, "سُورَةُ غَافِرٍ", "Ghafir", 85, "Meccan"),
        SurahMetadata(41, "سُورَةُ فُصِّلَتْ", "Fussilat", 54, "Meccan"),
        SurahMetadata(42, "سُورَةُ الشُّورَىٰ", "Ash-Shura", 53, "Meccan"),
        SurahMetadata(43, "سُورَةُ الزُّخْرُفِ", "Az-Zukhruf", 89, "Meccan"),
        SurahMetadata(44, "سُورَةُ الدُّخَانِ", "Ad-Dukhan", 59, "Meccan"),
        SurahMetadata(45, "سُورَةُ الْجَاثِيَةِ", "Al-Jathiyah", 37, "Meccan"),
        SurahMetadata(46, "سُورَةُ الْأَحْقَافِ", "Al-Ahqaf", 35, "Meccan"),
        SurahMetadata(47, "سُورَةُ مُحَمَّدٍ", "Muhammad", 38, "Medinan"),
        SurahMetadata(48, "سُورَةُ الْفَتْحِ", "Al-Fath", 29, "Medinan"),
        SurahMetadata(49, "سُورَةُ الْحُجُرَاتِ", "Al-Hujurat", 18, "Medinan"),
        SurahMetadata(50, "سُورَةُ ق", "Qaf", 45, "Meccan"),
        SurahMetadata(51, "سُورَةُ الذَّارِيَاتِ", "Adh-Dhariyat", 60, "Meccan"),
        SurahMetadata(52, "سُورَةُ الطُّورِ", "At-Tur", 49, "Meccan"),
        SurahMetadata(53, "سُورَةُ النَّجْمِ", "An-Najm", 62, "Meccan"),
        SurahMetadata(54, "سُورَةُ الْقَمَرِ", "Al-Qamar", 55, "Meccan"),
        SurahMetadata(55, "سُورَةُ الرَّحْمَٰنِ", "Ar-Rahman", 78, "Medinan"),
        SurahMetadata(56, "سُورَةُ الْوَاقِعَةِ", "Al-Waqi'ah", 96, "Meccan"),
        SurahMetadata(57, "سُورَةُ الْحَدِيدِ", "Al-Hadid", 29, "Medinan"),
        SurahMetadata(58, "سُورَةُ الْمُجَادِلَةِ", "Al-Mujadila", 22, "Medinan"),
        SurahMetadata(59, "سُورَةُ الْحَشْرِ", "Al-Hashr", 24, "Medinan"),
        SurahMetadata(60, "سُورَةُ الْمُمْتَحَنَةِ", "Al-Mumtahanah", 13, "Medinan"),
        SurahMetadata(61, "سُورَةُ الصَّفِّ", "As-Saff", 14, "Medinan"),
        SurahMetadata(62, "سُورَةُ الْجُمُعَةِ", "Al-Jumu'ah", 11, "Medinan"),
        SurahMetadata(63, "سُورَةُ الْمُنَافِقُونَ", "Al-Munafiqun", 11, "Medinan"),
        SurahMetadata(64, "سُورَةُ التَّغَابُنِ", "At-Taghabun", 18, "Medinan"),
        SurahMetadata(65, "سُورَةُ الطَّلَاقِ", "At-Talaq", 12, "Medinan"),
        SurahMetadata(66, "سُورَةُ التَّحْرِيمِ", "At-Tahrim", 12, "Medinan"),
        SurahMetadata(67, "سُورَةُ الْمُلْكِ", "Al-Mulk", 30, "Meccan"),
        SurahMetadata(68, "سُورَةُ الْقَلَمِ", "Al-Qalam", 52, "Meccan"),
        SurahMetadata(69, "سُورَةُ الْحَاقَّةِ", "Al-Haqqah", 52, "Meccan"),
        SurahMetadata(70, "سُورَةُ الْمَعَارِجِ", "Al-Ma'arij", 44, "Meccan"),
        SurahMetadata(71, "سُورَةُ نُوحٍ", "Nuh", 28, "Meccan"),
        SurahMetadata(72, "سُورَةُ الْجِنِّ", "Al-Jinn", 28, "Meccan"),
        SurahMetadata(73, "سُورَةُ الْمُزَّمِّلِ", "Al-Muzzammil", 20, "Meccan"),
        SurahMetadata(74, "سُورَةُ الْمُدَّثِّرِ", "Al-Muddaththir", 56, "Meccan"),
        SurahMetadata(75, "سُورَةُ الْقِيَامَةِ", "Al-Qiyamah", 40, "Meccan"),
        SurahMetadata(76, "سُورَةُ الْإِنْسَانِ", "Al-Insan", 31, "Medinan"),
        SurahMetadata(77, "سُورَةُ الْمُرْسَلَاتِ", "Al-Mursalat", 50, "Meccan"),
        SurahMetadata(78, "سُورَةُ النَّبَإِ", "An-Naba", 40, "Meccan"),
        SurahMetadata(79, "سُورَةُ النَّازِعَاتِ", "An-Nazi'at", 46, "Meccan"),
        SurahMetadata(80, "سُورَةُ عَبَسَ", "'Abasa", 42, "Meccan"),
        SurahMetadata(81, "سُورَةُ التَّكْوِيرِ", "At-Takwir", 29, "Meccan"),
        SurahMetadata(82, "سُورَةُ الِانْفِطَارِ", "Al-Infitar", 19, "Meccan"),
        SurahMetadata(83, "سُورَةُ الْمُطَفِّفِينَ", "Al-Mutaffifin", 36, "Meccan"),
        SurahMetadata(84, "سُورَةُ الِانْشِقَاقِ", "Al-Inshiqaq", 25, "Meccan"),
        SurahMetadata(85, "سُورَةُ الْبُرُوجِ", "Al-Buruj", 22, "Meccan"),
        SurahMetadata(86, "سُورَةُ الطَّارِقِ", "At-Tariq", 17, "Meccan"),
        SurahMetadata(87, "سُورَةُ الْأَعْلَىٰ", "Al-A'la", 19, "Meccan"),
        SurahMetadata(88, "سُورَةُ الْغَاشِيَةِ", "Al-Ghashiyah", 26, "Meccan"),
        SurahMetadata(89, "سُورَةُ الْفَجْرِ", "Al-Fajr", 30, "Meccan"),
        SurahMetadata(90, "سُورَةُ الْبَلَدِ", "Al-Balad", 20, "Meccan"),
        SurahMetadata(91, "سُورَةُ الشَّمْسِ", "Ash-Shams", 15, "Meccan"),
        SurahMetadata(92, "سُورَةُ اللَّيْلِ", "Al-Layl", 21, "Meccan"),
        SurahMetadata(93, "سُورَةُ الضُّحَىٰ", "Ad-Duha", 11, "Meccan"),
        SurahMetadata(94, "سُورَةُ الشَّرْحِ", "Ash-Sharh", 8, "Meccan"),
        SurahMetadata(95, "سُورَةُ التِّينِ", "At-Tin", 8, "Meccan"),
        SurahMetadata(96, "سُورَةُ الْعَلَقِ", "Al-Alaq", 19, "Meccan"),
        SurahMetadata(97, "سُورَةُ الْقَدْرِ", "Al-Qadr", 5, "Meccan"),
        SurahMetadata(98, "سُورَةُ الْبَيِّنَةِ", "Al-Bayyinah", 8, "Medinan"),
        SurahMetadata(99, "سُورَةُ الزَّلْزَلَةِ", "Az-Zalzalah", 8, "Medinan"),
        SurahMetadata(100, "سُورَةُ الْعَادِيَاتِ", "Al-Adiyat", 11, "Meccan"),
        SurahMetadata(101, "سُورَةُ الْقَارِعَةِ", "Al-Qari'ah", 11, "Meccan"),
        SurahMetadata(102, "سُورَةُ التَّكَاثُرِ", "At-Takathur", 8, "Meccan"),
        SurahMetadata(103, "سُورَةُ الْعَصْرِ", "Al-Asr", 3, "Meccan"),
        SurahMetadata(104, "سُورَةُ الْهُمَزَةِ", "Al-Humazah", 9, "Meccan"),
        SurahMetadata(105, "سُورَةُ الْفِيلِ", "Al-Fil", 5, "Meccan"),
        SurahMetadata(106, "سُورَةُ قُرَيْشٍ", "Quraysh", 4, "Meccan"),
        SurahMetadata(107, "سُورَةُ الْمَاعُونِ", "Al-Ma'un", 7, "Meccan"),
        SurahMetadata(108, "سُورَةُ الْكَوْثَرِ", "Al-Kawthar", 3, "Meccan"),
        SurahMetadata(109, "سُورَةُ الْكَافِرُونَ", "Al-Kafirun", 6, "Meccan"),
        SurahMetadata(110, "سُورَةُ النَّصْرِ", "An-Nasr", 3, "Medinan"),
        SurahMetadata(111, "سُورَةُ الْمَسَدِ", "Al-Masad", 5, "Meccan"),
        SurahMetadata(112, "سُورَةُ الْإِخْلَاصِ", "Al-Ikhlas", 4, "Meccan"),
        SurahMetadata(113, "سُورَةُ الْفَلَقِ", "Al-Falaq", 5, "Meccan"),
        SurahMetadata(114, "سُورَةُ النَّاسِ", "An-Nas", 6, "Meccan")
    )

    /** Official Medina Mushaf (Hafs 'an Asim, 604 pages) starting page for Surahs 1..114. */
    val SURAH_START_PAGES: IntArray = intArrayOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208,       // 1..10
        221, 235, 249, 255, 262, 267, 282, 293, 305, 312, // 11..20
        322, 332, 342, 350, 359, 367, 377, 385, 396, 404, // 21..30
        411, 415, 418, 428, 434, 440, 446, 453, 458, 467, // 31..40
        477, 483, 489, 496, 499, 502, 507, 511, 515, 518, // 41..50
        520, 523, 526, 528, 531, 534, 537, 542, 545, 549, // 51..60
        551, 553, 554, 556, 558, 560, 562, 564, 566, 568, // 61..70
        570, 572, 574, 575, 577, 578, 580, 582, 583, 585, // 71..80
        586, 587, 587, 589, 590, 591, 591, 592, 593, 594, // 81..90
        595, 595, 596, 596, 597, 597, 598, 598, 599, 599, // 91..100
        600, 600, 601, 601, 601, 602, 602, 602, 603, 603, // 101..110
        603, 604, 604, 604                                // 111..114
    )

    fun startPageForSurah(surahNumber: Int): Int {
        val idx = (surahNumber - 1).coerceIn(0, SURAH_START_PAGES.lastIndex)
        return SURAH_START_PAGES[idx]
    }
}
