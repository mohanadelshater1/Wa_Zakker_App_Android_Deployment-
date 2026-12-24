package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.QuranPageAyah
import com.example.data.model.QuranPageData
import com.example.data.model.QuranPageHelper
import com.example.ui.screens.getQuranFontFamily
import com.example.ui.screens.glacierCard
import com.example.ui.screens.parseTajweedText
import com.example.ui.theme.LocalAppThemeSpec
import com.example.ui.viewmodel.QuranReciter
import com.example.ui.viewmodel.SajdahViewModel
import kotlinx.coroutines.launch

/**
 * Lightweight 604-page Medina Mushaf reader with page-by-page audio recitation,
 * swipe navigation (beyondViewportPageCount = 0 for low-RAM devices),
 * auto-advance to the next page, and jump-to-page navigation.
 */
@Composable
fun MushafPageReader(
    viewModel: SajdahViewModel,
    initialPage: Int,
    recitersList: List<QuranReciter>,
    userFontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    isDarkMode: Boolean,
    embeddedMode: Boolean = false,
    onClose: () -> Unit
) {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val amiriFontFamily = getQuranFontFamily()
    val coroutineScope = rememberCoroutineScope()

    val currentPageData by viewModel.currentQuranPageData.collectAsStateWithLifecycle()
    val currentPageNumber by viewModel.currentMushafPageNumber.collectAsStateWithLifecycle()
    val isLoading by viewModel.isQuranPageLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.quranPageError.collectAsStateWithLifecycle()
    val selectedReciterId by viewModel.selectedReciterId.collectAsStateWithLifecycle()
    val pageAudioPlayingIndex by viewModel.pageAudioPlayingIndex.collectAsStateWithLifecycle()
    val activeAudioPageNumber by viewModel.activeAudioPageNumber.collectAsStateWithLifecycle()
    val isPageAudioPlaying by viewModel.isPageAudioPlaying.collectAsStateWithLifecycle()
    val autoAdvancePage by viewModel.autoAdvanceQuranPage.collectAsStateWithLifecycle()
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()

    val accentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val primaryTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val secondaryTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val highlightGold = Color(0xFFE2A62C)

    var showReciterPicker by rememberSaveable { mutableStateOf(false) }
    var reciterQuery by rememberSaveable { mutableStateOf("") }
    var showJumpDialog by rememberSaveable { mutableStateOf(false) }

    val startPage = remember(initialPage) { QuranPageHelper.clampPage(initialPage) }
    val pagerState = rememberPagerState(
        initialPage = startPage - 1,
        pageCount = { QuranPageHelper.TOTAL_PAGES }
    )

    BackHandler(enabled = !embeddedMode) {
        viewModel.stopQuranPageAudio()
        onClose()
    }

    // Load page whenever user swipes or switches reciter
    LaunchedEffect(pagerState.currentPage, selectedReciterId) {
        viewModel.fetchQuranPage(pagerState.currentPage + 1)
    }

    // Follow audio auto-advance seamlessly when moving to next/previous page
    LaunchedEffect(activeAudioPageNumber) {
        if (activeAudioPageNumber in QuranPageHelper.MIN_PAGE..QuranPageHelper.TOTAL_PAGES &&
            pagerState.currentPage != activeAudioPageNumber - 1
        ) {
            pagerState.animateScrollToPage(activeAudioPageNumber - 1)
        }
    }

    val currentReciterName = remember(recitersList, selectedReciterId, language) {
        val found = recitersList.find { it.id == selectedReciterId }
        if (found != null) viewModel.trans(found.nameAr, found.nameEn)
        else viewModel.trans("العفاسي", "Alafasy")
    }

    val displayedPageNum = pagerState.currentPage + 1
    val displayedJuz = remember(currentPageData, displayedPageNum) {
        currentPageData?.takeIf { it.pageNumber == displayedPageNum }?.juz
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Pinned Top Bar (Back, Page/Juz Pill, Font Controls) — skipped when embedded inside Surah header
        if (!embeddedMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        viewModel.stopQuranPageAudio()
                        onClose()
                    },
                    modifier = Modifier.testTag("mushaf_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = viewModel.trans("رجوع", "Back"),
                        tint = accentColor
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showJumpDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("mushaf_jump_page_button"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = viewModel.trans(
                            "صفحة ${QuranPageHelper.toArabicIndicDigits(displayedPageNum)} / ٦٠٤",
                            "Page $displayedPageNum / 604"
                        ),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val juzText = if (displayedJuz != null) {
                        viewModel.trans(
                            "الجزء ${QuranPageHelper.toArabicIndicDigits(displayedJuz)} • اضغط للانتقال",
                            "Juz $displayedJuz • Tap to jump"
                        )
                    } else {
                        viewModel.trans("اضغط للانتقال لأي صفحة", "Tap to jump to any page")
                    }
                    Text(
                        text = juzText,
                        fontSize = 10.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { if (userFontSize > 14) onFontSizeChange(userFontSize - 2) },
                    modifier = Modifier.testTag("mushaf_font_decrease")
                ) {
                    Text("أ-", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accentColor)
                }
                IconButton(
                    onClick = { if (userFontSize < 34) onFontSizeChange(userFontSize + 2) },
                    modifier = Modifier.testTag("mushaf_font_increase")
                ) {
                    Text("أ+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accentColor)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        }

        // 2. Compact Action Strip (Reciter selector toggle, optional Page Jump pill, Play Page)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (embeddedMode) {
                Surface(
                    onClick = { showJumpDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mushaf_jump_page_button")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = viewModel.trans(
                                "ص ${QuranPageHelper.toArabicIndicDigits(displayedPageNum)}/٦٠٤",
                                "p. $displayedPageNum/604"
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1
                        )
                        if (displayedJuz != null) {
                            Text(
                                text = viewModel.trans(
                                    "ج ${QuranPageHelper.toArabicIndicDigits(displayedJuz)}",
                                    "Juz $displayedJuz"
                                ),
                                fontSize = 9.sp,
                                color = secondaryTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = { showReciterPicker = !showReciterPicker },
                shape = RoundedCornerShape(12.dp),
                color = if (isDarkMode) Color(0x14FFFFFF) else Color(0x120284C7),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("mushaf_reciter_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReciterAvatar(
                        reciterId = selectedReciterId,
                        nameAr = currentReciterName,
                        nameEn = currentReciterName,
                        size = 24.dp,
                        isSelected = true,
                        isDarkMode = isDarkMode
                    )
                    Text(
                        text = currentReciterName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Button(
                onClick = {
                    val isThisPageActive = activeAudioPageNumber == displayedPageNum
                    when {
                        isThisPageActive && isPageAudioPlaying -> viewModel.pauseQuranPageAudio()
                        isThisPageActive && !isPageAudioPlaying -> viewModel.resumeQuranPageAudio()
                        else -> viewModel.playQuranPageAudio(startIndex = 0, targetPage = displayedPageNum)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = themeSpec.onAccent
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mushaf_play_page_button")
            ) {
                val isPlayingHere = activeAudioPageNumber == displayedPageNum && isPageAudioPlaying
                Icon(
                    if (isPlayingHere) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlayingHere) "Pause page" else "Play page",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isPlayingHere) {
                        viewModel.trans("إيقاف مؤقت", "Pause")
                    } else {
                        viewModel.trans("استماع للصفحة", "Listen Page")
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Expandable Reciter Picker
        if (showReciterPicker) {
            val filtered = remember(recitersList, reciterQuery) {
                if (reciterQuery.isBlank()) recitersList
                else recitersList.filter {
                    it.nameAr.contains(reciterQuery, ignoreCase = true) ||
                        it.nameEn.contains(reciterQuery, ignoreCase = true)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                OutlinedTextField(
                    value = reciterQuery,
                    onValueChange = { reciterQuery = it },
                    placeholder = {
                        Text(viewModel.trans("ابحث عن القارئ...", "Search reciter..."), fontSize = 12.sp)
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (reciterQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { reciterQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = viewModel.trans("مسح", "Clear"))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filtered, key = { it.id }) { reciter ->
                        val isSelected = reciter.id == selectedReciterId
                        Surface(
                            onClick = {
                                viewModel.selectReciter(reciter.id)
                                showReciterPicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.2f) else (if (isDarkMode) Color(0x14FFFFFF) else Color(0x0D0F172A)),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) accentColor else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ReciterAvatar(
                                    reciterId = reciter.id,
                                    nameAr = reciter.nameAr,
                                    nameEn = reciter.nameEn,
                                    size = 28.dp,
                                    isSelected = isSelected,
                                    isDarkMode = isDarkMode
                                )
                                Text(
                                    text = viewModel.trans(reciter.nameAr, reciter.nameEn),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accentColor else primaryTextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // 3. Swipeable 604-Page Mushaf Pager (beyondViewportPageCount = 0 for low-memory smoothness)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("mushaf_horizontal_pager")
        ) { pageIndex ->
            val pageNum = pageIndex + 1
            val pageData = remember(pageNum, currentPageData, selectedReciterId) {
                viewModel.getCachedPageForUi(pageNum, selectedReciterId)
                    ?: currentPageData?.takeIf { it.pageNumber == pageNum }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .mushafPageTransition(
                        pagerState = pagerState,
                        pageIndex = pageIndex,
                        isLiteMode = isLiteMode,
                        isRtl = language != "en"
                    )
                    .padding(horizontal = 10.dp, vertical = if (embeddedMode) 2.dp else 4.dp)
            ) {
                when {
                    pageData != null -> {
                        MushafSinglePageCard(
                            pageData = pageData,
                            amiriFontFamily = amiriFontFamily,
                            userFontSize = userFontSize,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            highlightGold = highlightGold,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor,
                            playingIndex = if (activeAudioPageNumber == pageNum) pageAudioPlayingIndex else -1,
                            isAudioPlaying = isPageAudioPlaying && activeAudioPageNumber == pageNum,
                            isArabic = language != "en",
                            onAyahTap = { ayahIdx ->
                                viewModel.playQuranPageAudio(startIndex = ayahIdx, targetPage = pageNum)
                            },
                            onBookmarkTap = { ayah ->
                                viewModel.updateLastReadMushafPage(pageNum)
                                viewModel.updateQuranBookmark(ayah.surahNameAr, "${ayah.verseNumber}")
                            }
                        )
                    }
                    errorMsg != null && currentPageNumber == pageNum -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = Color(0xFFEF4444),
                                textAlign = TextAlign.Center,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { viewModel.fetchQuranPage(pageNum) }) {
                                Text(viewModel.trans("إعادة المحاولة", "Retry"))
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = accentColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = viewModel.trans(
                                    "جاري تحميل صفحة ${QuranPageHelper.toArabicIndicDigits(pageNum)}...",
                                    "Loading page $pageNum..."
                                ),
                                color = secondaryTextColor,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (isLoading && pageData != null && currentPageNumber == pageNum) {
                    LinearProgressIndicator(
                        color = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    )
                }
            }
        }

        // 4. Bottom Navigation + Sticky Page Audio Bar (clears floating bottom navigation bar!)
        val isAudioSessionActive = activeAudioPageNumber > 0 && pageAudioPlayingIndex >= 0
        val navClearance = LocalBottomNavClearance.current
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navClearance)
                .glacierCard(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), isDarkMode = isDarkMode)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isAudioSessionActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = viewModel.trans(
                                    "تلاوة صفحة ${QuranPageHelper.toArabicIndicDigits(activeAudioPageNumber)} • آية ${QuranPageHelper.toArabicIndicDigits(pageAudioPlayingIndex + 1)}",
                                    "Page $activeAudioPageNumber • Ayah #${pageAudioPlayingIndex + 1}"
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentReciterName,
                                fontSize = 10.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = { viewModel.playPreviousPageAyah() }) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = viewModel.trans("الآية السابقة", "Previous ayah"),
                                tint = accentColor
                            )
                        }

                        FloatingActionButton(
                            onClick = {
                                if (isPageAudioPlaying) viewModel.pauseQuranPageAudio()
                                else viewModel.resumeQuranPageAudio()
                            },
                            containerColor = accentColor,
                            contentColor = themeSpec.onAccent,
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                if (isPageAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPageAudioPlaying) "Pause" else "Play"
                            )
                        }

                        IconButton(onClick = { viewModel.playNextPageAyah() }) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = viewModel.trans("الآية التالية", "Next ayah"),
                                tint = accentColor
                            )
                        }

                        IconButton(onClick = { viewModel.stopQuranPageAudio() }) {
                            Icon(
                                Icons.Filled.Stop,
                                contentDescription = viewModel.trans("إيقاف", "Stop"),
                                tint = Color(0xFFEF4444)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier.testTag("mushaf_prev_page_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.trans("السابقة", "Prev"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FilterChip(
                        selected = autoAdvancePage,
                        onClick = { viewModel.toggleAutoAdvanceQuranPage(!autoAdvancePage) },
                        label = {
                            Text(
                                text = viewModel.trans("تلقائي للصفحة التالية", "Auto-next page"),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        modifier = Modifier.testTag("mushaf_auto_advance_chip")
                    )

                    TextButton(
                        enabled = pagerState.currentPage < QuranPageHelper.TOTAL_PAGES - 1,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        modifier = Modifier.testTag("mushaf_next_page_button")
                    ) {
                        Text(viewModel.trans("التالية", "Next"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        var pageInput by remember(displayedPageNum) { mutableStateOf(displayedPageNum.toString()) }
        var sliderValue by remember(displayedPageNum) { mutableFloatStateOf(displayedPageNum.toFloat()) }

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = {
                Text(
                    viewModel.trans("الانتقال إلى صفحة", "Jump to Page"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(3)
                            pageInput = filtered
                            filtered.toIntOrNull()?.let {
                                sliderValue = QuranPageHelper.clampPage(it).toFloat()
                            }
                        },
                        label = { Text(viewModel.trans("رقم الصفحة (1 - 604)", "Page Number (1 - 604)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mushaf_jump_page_input")
                    )
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = it
                            pageInput = it.toInt().coerceIn(1, 604).toString()
                        },
                        valueRange = 1f..604f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = QuranPageHelper.clampPage(pageInput.toIntOrNull() ?: displayedPageNum)
                        showJumpDialog = false
                        coroutineScope.launch {
                            pagerState.scrollToPage(target - 1)
                        }
                    },
                    modifier = Modifier.testTag("mushaf_jump_confirm_button")
                ) {
                    Text(viewModel.trans("انتقال", "Go"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text(viewModel.trans("إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun MushafSinglePageCard(
    pageData: QuranPageData,
    amiriFontFamily: androidx.compose.ui.text.font.FontFamily,
    userFontSize: Int,
    isDarkMode: Boolean,
    accentColor: Color,
    highlightGold: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    playingIndex: Int,
    isAudioPlaying: Boolean,
    isArabic: Boolean,
    onAyahTap: (Int) -> Unit,
    onBookmarkTap: (QuranPageAyah) -> Unit
) {
    val pageShape = RoundedCornerShape(20.dp)
    val frameColor = if (isDarkMode) highlightGold.copy(alpha = 0.28f) else Color(0xFFB45309).copy(alpha = 0.30f)

    // Group consecutive ayahs by Surah so any Surah starting on this page displays its header inline
    val surahSections = remember(pageData) {
        val grouped = mutableListOf<Pair<QuranPageAyah, MutableList<QuranPageAyah>>>()
        pageData.ayahs.forEach { ayah ->
            if (grouped.isEmpty() || grouped.last().first.surahNumber != ayah.surahNumber) {
                grouped.add(ayah to mutableListOf(ayah))
            } else {
                grouped.last().second.add(ayah)
            }
        }
        grouped
    }

    // Build ONE continuous flowing Mushaf paragraph — no per-ayah hover/highlight, no scrolling
    val (pageAnnotatedText, visibleCharCount) = remember(surahSections, isDarkMode) {
        var visibleCount = 0
        val built = buildAnnotatedString {
            surahSections.forEachIndexed { sectionIdx, (firstAyah, ayahs) ->
                if (firstAyah.verseNumber == 1) {
                    if (sectionIdx > 0) append("\n")
                    pushStyle(SpanStyle(color = highlightGold, fontWeight = FontWeight.Bold))
                    append("﴿ ${firstAyah.surahNameAr} ﴾\n")
                    pop()
                    visibleCount += 18
                    if (QuranPageHelper.shouldShowBismillah(firstAyah.surahNumber, 1)) {
                        pushStyle(SpanStyle(color = primaryTextColor))
                        append("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\n")
                        pop()
                        visibleCount += 22
                    }
                }
                ayahs.forEachIndexed { idx, ayah ->
                    if (ayah.text.isNotBlank()) {
                        val parsed = parseTajweedText(ayah.text, isDarkMode)
                        append(parsed)
                        visibleCount += QuranPageHelper.countVisibleChars(parsed.text)
                        append(" ")
                    }
                    val marker = "﴿${QuranPageHelper.toArabicIndicDigits(ayah.verseNumber)}﴾"
                    pushStyle(SpanStyle(color = highlightGold, fontWeight = FontWeight.Bold))
                    append(marker)
                    pop()
                    visibleCount += marker.length + 1
                    if (idx < ayahs.lastIndex) append(" ")
                }
            }
        }
        built to visibleCount
    }

    val isShortPage = visibleCharCount < 320

    Column(
        modifier = Modifier
            .fillMaxSize()
            .glacierCard(pageShape, isDarkMode = isDarkMode)
            .border(width = 1.dp, color = frameColor, shape = pageShape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Subtle Mushaf page header with single page bookmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isArabic) {
                    "الجزء ${QuranPageHelper.toArabicIndicDigits(pageData.juz)}"
                } else {
                    "Juz ${pageData.juz}"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryTextColor
            )
            Text(
                text = if (isArabic) pageData.primarySurahNameAr else pageData.primarySurahNameEn,
                fontFamily = amiriFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = { pageData.ayahs.firstOrNull()?.let(onBookmarkTap) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = if (isArabic) "حفظ علامة الصفحة" else "Bookmark page",
                    tint = highlightGold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(color = frameColor.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.height(4.dp))

        // Full non-scrolling auto-fit Mushaf page text
        AutoFitMushafParagraph(
            pageKey = "${pageData.pageNumber}_${pageData.ayahs.size}_$isDarkMode",
            annotatedText = pageAnnotatedText,
            visibleCharCount = visibleCharCount,
            amiriFontFamily = amiriFontFamily,
            primaryTextColor = primaryTextColor,
            isShortPageCentered = isShortPage,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "— ${QuranPageHelper.toArabicIndicDigits(pageData.pageNumber)} —",
            fontFamily = amiriFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = highlightGold,
            maxLines = 1
        )
    }
}
