package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuranPageHelper
import com.example.data.model.SurahMetadata
import com.example.ui.screens.getQuranFontFamily
import com.example.ui.screens.glacierCard
import com.example.ui.screens.parseTajweedText
import com.example.ui.theme.LocalAppThemeSpec
import com.example.ui.viewmodel.QuranVerse
import kotlinx.coroutines.launch

/**
 * Subtle, lightweight book-page turn effect powered purely by GPU graphicsLayer.
 * Automatically disabled in Lite Performance Mode so older phones stay silky smooth.
 */
internal fun Modifier.mushafPageTransition(
    pagerState: androidx.compose.foundation.pager.PagerState,
    pageIndex: Int,
    isLiteMode: Boolean,
    isRtl: Boolean = true
): Modifier {
    if (isLiteMode) return this
    return this.then(
        Modifier.graphicsLayer {
            val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
            val absOffset = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
            alpha = 1f - (absOffset * 0.35f)
            val scale = 1f - (absOffset * 0.045f)
            scaleX = scale
            scaleY = scale
            val directionSign = if (isRtl) 1f else -1f
            rotationY = (-12f * pageOffset * directionSign).coerceIn(-14f, 14f)
            cameraDistance = 16f * density
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                pivotFractionX = if (pageOffset >= 0f) {
                    if (isRtl) 1f else 0f
                } else {
                    if (isRtl) 0f else 1f
                },
                pivotFractionY = 0.5f
            )
        }
    )
}

/**
 * Shared full-page Mushaf renderer: displays an entire flowing AnnotatedString
 * with NO scrolling and NO per-ayah hover/highlight box. Uses a fast memoized
 * TextMeasurer binary search to pick the largest crisp font size that fits, then
 * evenly distributes lineHeight across the card height so there are no empty gaps.
 */
@Composable
internal fun AutoFitMushafParagraph(
    pageKey: Any,
    annotatedText: AnnotatedString,
    visibleCharCount: Int,
    amiriFontFamily: FontFamily,
    primaryTextColor: Color,
    isShortPageCentered: Boolean = false,
    modifier: Modifier = Modifier
) {
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = if (isShortPageCentered) Alignment.Center else Alignment.TopCenter
    ) {
        val maxWidthPx = constraints.maxWidth
        val maxHeightPx = constraints.maxHeight
        val maxHeightSp = with(density) { maxHeightPx.toSp().value }
        val baseLineMult = 1.56f

        val (fittedFontSizeSp, fittedLineHeightSp) = remember(pageKey, maxWidthPx, maxHeightPx, maxHeightSp, isShortPageCentered) {
            if (maxWidthPx <= 0 || maxHeightPx <= 0 || annotatedText.isEmpty()) {
                16f to (16f * baseLineMult)
            } else {
                val maxConstraints = androidx.compose.ui.unit.Constraints(
                    maxWidth = maxWidthPx,
                    maxHeight = maxHeightPx
                )
                val targetAlign = if (isShortPageCentered) TextAlign.Center else TextAlign.Justify

                fun fits(fontSizeSp: Float, lineHeightSp: Float): Boolean {
                    val res = textMeasurer.measure(
                        text = annotatedText,
                        style = TextStyle(
                            fontFamily = amiriFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            textAlign = targetAlign,
                            textDirection = TextDirection.Rtl
                        ),
                        constraints = maxConstraints,
                        softWrap = true,
                        overflow = TextOverflow.Clip
                    )
                    return !res.hasVisualOverflow && res.size.height <= maxHeightPx
                }

                // Fast 8-step binary search for the exact largest font size filling the page
                var low = 11f
                var high = if (isShortPageCentered) 29f else 27f
                var best = low
                repeat(8) {
                    val mid = (low + high) * 0.5f
                    if (fits(mid, mid * baseLineMult)) {
                        best = mid
                        low = mid
                    } else {
                        high = mid
                    }
                }

                val baseMeasured = textMeasurer.measure(
                    text = annotatedText,
                    style = TextStyle(
                        fontFamily = amiriFontFamily,
                        fontSize = best.sp,
                        lineHeight = (best * baseLineMult).sp,
                        textAlign = targetAlign,
                        textDirection = TextDirection.Rtl
                    ),
                    constraints = maxConstraints,
                    softWrap = true,
                    overflow = TextOverflow.Clip
                )

                val lineCount = baseMeasured.lineCount.coerceAtLeast(1)
                var finalLineHeightSp = best * baseLineMult

                // Distribute vertical spacing evenly so standard Mushaf pages fill top-to-bottom cleanly
                if (!isShortPageCentered && lineCount >= 4) {
                    val minLh = best * baseLineMult
                    val maxLh = (maxHeightSp / lineCount.toFloat())
                        .coerceIn(minLh, best * 2.65f)
                    if (fits(best, maxLh)) {
                        finalLineHeightSp = maxLh
                    } else {
                        // Binary search for the tallest safe lineHeight that never clips
                        var lhLow = minLh
                        var lhHigh = maxLh
                        repeat(5) {
                            val lhMid = (lhLow + lhHigh) * 0.5f
                            if (fits(best, lhMid)) {
                                finalLineHeightSp = lhMid
                                lhLow = lhMid
                            } else {
                                lhHigh = lhMid
                            }
                        }
                    }
                }

                best to finalLineHeightSp
            }
        }

        var renderFontSize by remember(pageKey, fittedFontSizeSp) {
            mutableFloatStateOf(fittedFontSizeSp)
        }
        var renderLineHeight by remember(pageKey, fittedLineHeightSp) {
            mutableFloatStateOf(fittedLineHeightSp)
        }

        Text(
            text = annotatedText,
            fontFamily = amiriFontFamily,
            fontSize = renderFontSize.sp,
            lineHeight = renderLineHeight.sp,
            color = primaryTextColor,
            textAlign = if (isShortPageCentered) TextAlign.Center else TextAlign.Justify,
            style = TextStyle(textDirection = TextDirection.Rtl),
            overflow = TextOverflow.Clip,
            onTextLayout = { result ->
                if (result.didOverflowHeight && renderFontSize > 10.5f) {
                    renderFontSize = (renderFontSize - 0.5f).coerceAtLeast(10.5f)
                    renderLineHeight = (renderLineHeight * 0.96f).coerceAtLeast(renderFontSize * 1.48f)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isShortPageCentered) Modifier else Modifier.fillMaxHeight())
        )
    }
}

/**
 * In-Surah Page-by-Page (Mushaf) reader view:
 * - Zero vertical scrolling: the full page fits neatly on one screen.
 * - Zero per-ayah hover/highlight box during recitation: pure, calm Mushaf page.
 * - Swipe left/right between Medina Mushaf pages, with Listen Page & Auto-next controls.
 */
@Composable
fun SurahPageView(
    surah: SurahMetadata,
    verses: List<QuranVerse>,
    userFontSize: Int,
    isDarkMode: Boolean,
    isArabic: Boolean,
    audioPlayingIndex: Int,
    isAudioPlaying: Boolean,
    autoAdvancePage: Boolean,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onPlayVerseIndex: (Int) -> Unit,
    onPauseAudio: () -> Unit,
    onResumeAudio: () -> Unit,
    onBookmarkVerse: (QuranVerse) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val amiriFontFamily = getQuranFontFamily()
    val coroutineScope = rememberCoroutineScope()
    val bottomClearance = LocalBottomNavClearance.current

    val accentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val primaryTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val secondaryTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val highlightGold = Color(0xFFE2A62C)

    val pages = remember(verses) {
        QuranPageHelper.groupIndexedByPage(verses, fallbackChunkSize = 10) { it.page }
    }

    if (pages.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isArabic) "لا توجد آيات محملة بعد" else "No verses loaded yet",
                color = secondaryTextColor,
                fontSize = 14.sp
            )
        }
        return
    }

    val initialPageIdx = remember(surah.number, pages.size) {
        if (audioPlayingIndex >= 0) {
            pages.indexOfFirst { (_, list) -> list.any { it.first == audioPlayingIndex } }
                .takeIf { it >= 0 } ?: 0
        } else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialPageIdx.coerceIn(0, pages.lastIndex),
        pageCount = { pages.size }
    )

    // Keep pager aligned with the current page being recited during auto-advance
    LaunchedEffect(audioPlayingIndex, pages) {
        if (audioPlayingIndex >= 0) {
            val targetIdx = pages.indexOfFirst { (_, list) -> list.any { it.first == audioPlayingIndex } }
            if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetIdx)
            }
        }
    }

    val currentSlice = pages.getOrNull(pagerState.currentPage) ?: pages.first()
    val currentPageNumber = currentSlice.first
    val currentPageVerses = currentSlice.second
    val isPlayingOnCurrentPage = audioPlayingIndex >= 0 &&
        currentPageVerses.any { it.first == audioPlayingIndex }
    val firstVerseOnPage = currentPageVerses.firstOrNull()
    val isRealMushafPage = currentPageNumber > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = bottomClearance)
    ) {
        // Compact Top Strip: Page Badge + Page Bookmark + Listen Page
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRealMushafPage) {
                        if (isArabic) {
                            "صفحة ${QuranPageHelper.toArabicIndicDigits(currentPageNumber)} (${QuranPageHelper.toArabicIndicDigits(pagerState.currentPage + 1)}/${QuranPageHelper.toArabicIndicDigits(pages.size)})"
                        } else {
                            "p. $currentPageNumber (${pagerState.currentPage + 1}/${pages.size})"
                        }
                    } else {
                        if (isArabic) {
                            "صفحة ${QuranPageHelper.toArabicIndicDigits(pagerState.currentPage + 1)} من ${QuranPageHelper.toArabicIndicDigits(pages.size)}"
                        } else {
                            "Page ${pagerState.currentPage + 1} of ${pages.size}"
                        }
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val juz = firstVerseOnPage?.second?.juz ?: 1
                Text(
                    text = if (isArabic) {
                        "الجزء ${QuranPageHelper.toArabicIndicDigits(juz)}"
                    } else {
                        "Juz $juz"
                    },
                    fontSize = 10.sp,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = { firstVerseOnPage?.second?.let(onBookmarkVerse) },
                modifier = Modifier.testTag("surah_page_bookmark_button")
            ) {
                Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = if (isArabic) "حفظ علامة الصفحة" else "Bookmark page",
                    tint = highlightGold
                )
            }

            Button(
                onClick = {
                    when {
                        isPlayingOnCurrentPage && isAudioPlaying -> onPauseAudio()
                        isPlayingOnCurrentPage && !isAudioPlaying -> onResumeAudio()
                        else -> onPlayVerseIndex(firstVerseOnPage?.first ?: 0)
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
                    .testTag("surah_page_listen_button")
            ) {
                Icon(
                    imageVector = if (isPlayingOnCurrentPage && isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isArabic) "استماع للصفحة" else "Listen page",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isPlayingOnCurrentPage && isAudioPlaying) {
                        if (isArabic) "إيقاف مؤقت" else "Pause"
                    } else {
                        if (isArabic) "استماع" else "Listen"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Non-scrolling Full-Page Mushaf Pager (beyondViewportPageCount = 0 for low-RAM devices)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("surah_page_horizontal_pager")
        ) { pageIdx ->
            val slice = pages[pageIdx]
            val pageNum = slice.first
            val indexedVerses = slice.second
            val pageShape = RoundedCornerShape(20.dp)
            val frameColor = if (isDarkMode) highlightGold.copy(alpha = 0.28f) else Color(0xFFB45309).copy(alpha = 0.30f)
            val showBanner = indexedVerses.firstOrNull()?.second?.verseNumber == 1

            // Build a single continuous flowing Mushaf paragraph (no hover, no per-ayah boxes)
            val (pageAnnotatedText, visibleCharCount) = remember(indexedVerses, isDarkMode) {
                var visibleCount = 0
                val built = buildAnnotatedString {
                    indexedVerses.forEachIndexed { idx, (_, verse) ->
                        if (verse.text.isNotBlank()) {
                            val parsed = parseTajweedText(verse.text, isDarkMode)
                            append(parsed)
                            visibleCount += QuranPageHelper.countVisibleChars(parsed.text)
                            append(" ")
                        }
                        val marker = "﴿${QuranPageHelper.toArabicIndicDigits(verse.verseNumber)}﴾"
                        pushStyle(SpanStyle(color = highlightGold, fontWeight = FontWeight.Bold))
                        append(marker)
                        pop()
                        visibleCount += marker.length + 1
                        if (idx < indexedVerses.lastIndex) {
                            append(" ")
                        }
                    }
                }
                built to visibleCount
            }

            val isShortPage = visibleCharCount < 320

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .mushafPageTransition(
                        pagerState = pagerState,
                        pageIndex = pageIdx,
                        isLiteMode = isLiteMode,
                        isRtl = isArabic
                    )
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .glacierCard(pageShape, isDarkMode = isDarkMode)
                    .border(1.dp, frameColor, pageShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showBanner) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = if (isDarkMode) 0.14f else 0.10f))
                            .border(1.dp, frameColor, RoundedCornerShape(12.dp))
                            .padding(vertical = 5.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = surah.nameAr,
                            fontFamily = amiriFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) highlightGold else Color(0xFF92400E),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    if (QuranPageHelper.shouldShowBismillah(surah.number, 1)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                            fontFamily = amiriFontFamily,
                            fontSize = 16.sp,
                            color = primaryTextColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Full page text auto-fits available space — zero scrolling!
                AutoFitMushafParagraph(
                    pageKey = "${surah.number}_${pageIdx}_${indexedVerses.size}_$isDarkMode",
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
                val labelNum = if (pageNum > 0) pageNum else (pageIdx + 1)
                Text(
                    text = "— ${QuranPageHelper.toArabicIndicDigits(labelNum)} —",
                    fontFamily = amiriFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = highlightGold,
                    maxLines = 1
                )
            }
        }

        // Page Turn + Auto-Advance Strip (always sits cleanly ABOVE bottom navigation bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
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
                modifier = Modifier.testTag("surah_page_prev_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isArabic) "السابقة" else "Prev", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            FilterChip(
                selected = autoAdvancePage,
                onClick = { onToggleAutoAdvance(!autoAdvancePage) },
                label = {
                    Text(
                        text = if (isArabic) "تلقائي للتالية" else "Auto-next",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(14.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.22f),
                    selectedLabelColor = accentColor
                ),
                border = if (autoAdvancePage) BorderStroke(1.dp, accentColor) else null,
                modifier = Modifier.testTag("surah_page_auto_advance_chip")
            )

            TextButton(
                enabled = pagerState.currentPage < pages.lastIndex,
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                },
                modifier = Modifier.testTag("surah_page_next_button")
            ) {
                Text(if (isArabic) "التالية" else "Next", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
