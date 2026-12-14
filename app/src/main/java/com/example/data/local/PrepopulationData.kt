package com.example.data.local

import com.example.data.model.ThikrItem
import com.example.data.model.CachedQuranVerse

object PrepopulationData {
    fun getInitialQuranVerses(): List<CachedQuranVerse> {
        val list = mutableListOf<CachedQuranVerse>()

        // Surah Al-Fatiha (1)
        list.add(CachedQuranVerse(1, 1, "بِسْمِ [h[اللَّهِ] [h[ال]رَّحْمَٰ[m[نِ] [h[ال]رَّحِي[m[مِ]", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3"))
        list.add(CachedQuranVerse(1, 2, "[h[ال]حَمْدُ لِلَّهِ رَبِّ [h[ال]عَالَمِي[m[نَ]", "[All] praise is [due] to Allah, Lord of the worlds -", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/2.mp3"))
        list.add(CachedQuranVerse(1, 3, "[h[ال]رَّحْمَٰ[m[نِ] [h[ال]رَّحِي[m[مِ]", "The Entirely Merciful, the Especially Merciful,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/3.mp3"))
        list.add(CachedQuranVerse(1, 4, "مَالِكِ يَوْمِ [h[ال]دِّي[m[نِ]", "Sovereign of the Day of Recompense.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/4.mp3"))
        list.add(CachedQuranVerse(1, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِي[m[نُ]", "It is You we worship and You we ask for help.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5.mp3"))
        list.add(CachedQuranVerse(1, 6, "اهْدِنَا [h[ال]صِّرَاطَ [h[ال]مُسْتَقِي[m[مَ]", "Guide us to the straight path -", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6.mp3"))
        list.add(CachedQuranVerse(1, 7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ [h[ال]مَغْضُوبِ عَلَيْهِمْ وَلَا [h[ال]ضَّا[m[لِّي]نَ", "The path of those upon whom You have bestowed favor, not of those who have earned [Your] anger or of those who are astray.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3"))

        // Surah Al-Ikhlas (112)
        list.add(CachedQuranVerse(112, 1, "قُلْ هُوَ [h[اللَّهُ] أَحَدٌ", "Say, \"He is Allah, [who is] One,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/112_1.mp3"))
        list.add(CachedQuranVerse(112, 2, "[h[اللَّهُ] [h[ال]صَّمَدُ", "Allah, the Eternal Refuge.", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/112_2.mp3"))
        list.add(CachedQuranVerse(112, 3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/112_3.mp3"))
        list.add(CachedQuranVerse(112, 4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "And there is none co-equal or comparable to Him.\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/112_4.mp3"))

        // Surah Al-Falaq (113)
        list.add(CachedQuranVerse(113, 1, "قُلْ أَعُوذُ بِرَبِّ [h[ال]فَلَقِ", "Say, \"I seek refuge in the Lord of daybreak", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/113_1.mp3"))
        list.add(CachedQuranVerse(113, 2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/113_2.mp3"))
        list.add(CachedQuranVerse(113, 3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/113_3.mp3"))
        list.add(CachedQuranVerse(113, 4, "مِن شَرِّ [h[ال]نَّفَّاثَاتِ فِي [h[ال]عُقَدِ", "And from the evil of the blowers in knots", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/113_4.mp3"))
        list.add(CachedQuranVerse(113, 5, "مِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/113_5.mp3"))

        // Surah An-Nas (114)
        list.add(CachedQuranVerse(114, 1, "قُلْ أَعُوذُ بِرَبِّ [h[ال]نَّاسِ", "Say, \"I seek refuge in the Lord of mankind,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_1.mp3"))
        list.add(CachedQuranVerse(114, 2, "مَلِكِ [h[ال]نَّاسِ", "The Sovereign of mankind,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_2.mp3"))
        list.add(CachedQuranVerse(114, 3, "إِلَٰهِ [h[ال]نَّاسِ", "The God of mankind,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_3.mp3"))
        list.add(CachedQuranVerse(114, 4, "مِن شَرِّ [h[ال]وَسْوَاسِ [h[ال]خَنَّاسِ", "From the evil of the retreating whisperer -", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_4.mp3"))
        list.add(CachedQuranVerse(114, 5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ [h[ال]نَّاسِ", "Who whispers [evil] into the breasts of mankind -", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_5.mp3"))
        list.add(CachedQuranVerse(114, 6, "مِنَ [h[ال]جِنَّةِ وَ[h[ال]نَّاسِ", "From among the jinn and mankind.\"", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/114_6.mp3"))

        return list
    }

    fun getInitialThikrs(): List<ThikrItem> {
        val list = mutableListOf<ThikrItem>()

        // 1. أذكار الصباح
        list.add(ThikrItem(
            text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translation = "قراءة مرة واحدة في الصباح",
            countTarget = 1,
            category = "morning"
        ))
        list.add(ThikrItem(
            text = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
            translation = "قراءة مرة واحدة في الصباح",
            countTarget = 1,
            category = "morning"
        ))
        list.add(ThikrItem(
            text = "سُبْحَانَ اللهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
            translation = "قراءة 3 مرات",
            countTarget = 3,
            category = "morning"
        ))
        list.add(ThikrItem(
            text = "اللَّهُمَّ عافِني في بَدَني، اللَّهُمَّ عافِني في سَمْعي، اللَّهُمَّ عافِني في بَصَري، لا إلهَ إلاَّ أنْتَ.",
            translation = "قراءة 3 مرات",
            countTarget = 3,
            category = "morning"
        ))

        // 2. أذكار المساء
        list.add(ThikrItem(
            text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translation = "قراءة مرة واحدة في المساء",
            countTarget = 1,
            category = "evening"
        ))
        list.add(ThikrItem(
            text = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            translation = "قراءة مرة واحدة في المساء",
            countTarget = 1,
            category = "evening"
        ))
        list.add(ThikrItem(
            text = "أَعُوذُ بِكَلِمَاتِ اللهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            translation = "قراءة 3 مرات",
            countTarget = 3,
            category = "evening"
        ))

        // 3. أذكار بعد الصلاة
        list.add(ThikrItem(
            text = "أَسْتَغْفِرُ اللهَ (ثلاثاً) - اللَّهُمَّ أَنْتَ السَّلاَمُ وَمِنْكَ السَّلاَمُ تَبَارَكْتَ يَا ذَا الْجَلاَلِ وَالإِكْرَامِ.",
            translation = "قراءة مرة واحدة بعد الصلاة مباشرة",
            countTarget = 1,
            category = "after_prayer"
        ))
        list.add(ThikrItem(
            text = "سُبْحَانَ اللهِ.",
            translation = "تُقرأ 33 مرة بعد الفريضة",
            countTarget = 33,
            category = "after_prayer"
        ))
        list.add(ThikrItem(
            text = "الْحَمْدُ لِلَّهِ.",
            translation = "تُقرأ 33 مرة بعد الفريضة",
            countTarget = 33,
            category = "after_prayer"
        ))
        list.add(ThikrItem(
            text = "اللهُ أَكْبَرُ.",
            translation = "تُقرأ 33 مرة بعد الفريضة",
            countTarget = 33,
            category = "after_prayer"
        ))
        list.add(ThikrItem(
            text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            translation = "تمام المائة بعد الصلاة",
            countTarget = 1,
            category = "after_prayer"
        ))

        // 4. تسابيح عامة (Sibha)
        list.add(ThikrItem(
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            translation = "مائة مرة تمحو الذنوب ولو كانت مثل زبد البحر",
            countTarget = 100,
            category = "custom_sibha"
        ))
        list.add(ThikrItem(
            text = "سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ",
            translation = "غُرست له نخلة في الجنة",
            countTarget = 33,
            category = "custom_sibha"
        ))
        list.add(ThikrItem(
            text = "لاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ",
            translation = "كنز من كنوز الجنة",
            countTarget = 33,
            category = "custom_sibha"
        ))
        list.add(ThikrItem(
            text = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
            translation = "تفتح أبواب الرزق والمغفرة",
            countTarget = 100,
            category = "custom_sibha"
        ))
        list.add(ThikrItem(
            text = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            translation = "من صلى عليّ صلاة صلى الله عليه بها عشراً",
            countTarget = 100,
            category = "custom_sibha"
        ))

        return list
    }
}
