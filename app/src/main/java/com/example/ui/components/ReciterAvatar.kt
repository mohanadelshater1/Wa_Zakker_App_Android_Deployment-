package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import kotlin.math.abs

object ReciterImageRegistry {

    private data class ReciterPhotoEntry(
        val idTokens: List<String>,
        val nameTokens: List<String>,
        @DrawableRes val drawableRes: Int
    )

    private val entries: List<ReciterPhotoEntry> = listOf(
        ReciterPhotoEntry(
            idTokens = listOf("ar.alafasy", "alafasy"),
            nameTokens = listOf("العفاسي", "مشاري راشد", "alafasy", "afasy"),
            drawableRes = R.drawable.reciter_alafasy
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.abdulbasitmurattal", "abdul_basit"),
            nameTokens = listOf("عبد الباسط", "عبدالباسط", "abdul basit", "abdulbasit"),
            drawableRes = R.drawable.reciter_abdulbasit
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.minshawi", "ar.minshawimujawwad"),
            nameTokens = listOf("المنشاوي", "minshawi"),
            drawableRes = R.drawable.reciter_minshawi
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.husary", "ar.husarymujawwad"),
            nameTokens = listOf("الحصري", "husary", "hussary"),
            drawableRes = R.drawable.reciter_husary
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.ahmedajamy"),
            nameTokens = listOf("العجمي", "ajamy", "ajmi"),
            drawableRes = R.drawable.reciter_ajamy
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.abdurrahmaansudais"),
            nameTokens = listOf("السديس", "sudais"),
            drawableRes = R.drawable.reciter_sudais
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.saoodshuraym"),
            nameTokens = listOf("الشريم", "shuraym", "shuraim"),
            drawableRes = R.drawable.reciter_shuraym
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.mahermuaiqly", "maher_al_muaiqly"),
            nameTokens = listOf("المعيقلي", "muaiqly", "mueaqly"),
            drawableRes = R.drawable.reciter_muaiqly
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.muhammadayyoub"),
            nameTokens = listOf("محمد ايوب", "ayyoub", "ayyub"),
            drawableRes = R.drawable.reciter_ayyoub
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.hudhaify"),
            nameTokens = listOf("الحذيفي", "hudhaify", "huthaify"),
            drawableRes = R.drawable.reciter_hudhaify
        ),
        ReciterPhotoEntry(
            idTokens = listOf("ar.aymanswoaid"),
            nameTokens = listOf("ايمن سويد", "سويد", "swaid", "swoaid"),
            drawableRes = R.drawable.reciter_swoaid
        ),
        ReciterPhotoEntry(
            idTokens = listOf("islam_sobhy"),
            nameTokens = listOf("اسلام صبحي", "islam sobhy", "islam sobhi"),
            drawableRes = R.drawable.reciter_islam_sobhy
        ),
        ReciterPhotoEntry(
            idTokens = listOf("mohammad_refat"),
            nameTokens = listOf("محمد رفعت", "refat", "rifat"),
            drawableRes = R.drawable.reciter_refat
        ),
        ReciterPhotoEntry(
            idTokens = listOf("yasser_al_dosari"),
            nameTokens = listOf("ياسر الدوسري", "الدوسري", "dosari"),
            drawableRes = R.drawable.reciter_dosari
        ),
        ReciterPhotoEntry(
            idTokens = listOf("saad_al_ghamdi"),
            nameTokens = listOf("سعد الغامدي", "الغامدي", "ghamdi", "ghamidi"),
            drawableRes = R.drawable.reciter_ghamdi
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("ناصر القطامي", "القطامي", "qatami"),
            drawableRes = R.drawable.reciter_qatami
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("محمود علي البنا", "البنا", "al-banna"),
            drawableRes = R.drawable.reciter_banna
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("مصطفي اسماعيل", "mustafa ismail"),
            drawableRes = R.drawable.reciter_mustafa_ismail
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("الطبلاوي", "tablawi"),
            drawableRes = R.drawable.reciter_tablawi
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("محمد جبريل", "jibreel", "jebril"),
            drawableRes = R.drawable.reciter_jibreel
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("عبد الله الجهني", "عبدالله الجهني", "الجهني", "juhany"),
            drawableRes = R.drawable.reciter_juhany
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("بندر بليله", "بليله", "baleela"),
            drawableRes = R.drawable.reciter_baleela
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("صلاح البدير", "البدير", "budair"),
            drawableRes = R.drawable.reciter_budair
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("علي جابر", "ali jaber"),
            drawableRes = R.drawable.reciter_ali_jaber
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("هزاع البلوشي", "البلوشي", "balushi"),
            drawableRes = R.drawable.reciter_hazza
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("محمود الشحات", "el-shahat"),
            drawableRes = R.drawable.reciter_mahmoud_shahat
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("الشحات محمد انور", "الشحات انور"),
            drawableRes = R.drawable.reciter_shahat_anwar
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("احمد نعينع", "نعينع", "neinaa", "naina"),
            drawableRes = R.drawable.reciter_naina
        ),
        ReciterPhotoEntry(
            idTokens = emptyList(),
            nameTokens = listOf("عبد الله كامل", "عبدالله كامل", "abdullah kamel"),
            drawableRes = R.drawable.reciter_kamel
        )
    )

    private fun normalize(text: String): String {
        return text.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace("عبد الله", "عبدالله")
            .trim()
    }

    @DrawableRes
    fun resolveDrawableRes(reciterId: String? = null, nameAr: String = "", nameEn: String = ""): Int? {
        val cleanId = reciterId?.lowercase()?.trim().orEmpty()
        if (cleanId.isNotEmpty()) {
            entries.firstOrNull { entry -> entry.idTokens.any { it == cleanId } }?.let {
                return it.drawableRes
            }
        }
        val normAr = normalize(nameAr)
        val normEn = normalize(nameEn)
        return entries.firstOrNull { entry ->
            entry.nameTokens.any { token ->
                val normToken = normalize(token)
                (normAr.isNotEmpty() && normAr.contains(normToken)) ||
                    (normEn.isNotEmpty() && normEn.contains(normToken))
            }
        }?.drawableRes
    }

    fun initialsFor(nameAr: String, nameEn: String): String {
        val source = nameAr.ifBlank { nameEn }.trim()
        if (source.isBlank()) return "ق"
        val words = source.split(Regex("\\s+")).filter { it.isNotBlank() && it != "الشيخ" && it != "القارئ" }
        return when {
            words.size >= 2 -> "${words.first().first()}${words.last().first()}"
            words.size == 1 -> words.first().take(2)
            else -> source.take(1)
        }
    }

    private val fallbackGradients = listOf(
        listOf(Color(0xFF0EA5E9), Color(0xFF0369A1)),
        listOf(Color(0xFF10B981), Color(0xFF047857)),
        listOf(Color(0xFFF59E0B), Color(0xFFB45309)),
        listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
        listOf(Color(0xFF14B8A6), Color(0xFF0F766E)),
        listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))
    )

    fun fallbackColorsFor(key: String): List<Color> {
        val idx = abs(key.hashCode()) % fallbackGradients.size
        return fallbackGradients[idx]
    }
}

@Composable
fun ReciterAvatar(
    reciterId: String? = null,
    nameAr: String,
    nameEn: String = "",
    size: Dp = 48.dp,
    isSelected: Boolean = false,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawableRes = remember(reciterId, nameAr, nameEn) {
        ReciterImageRegistry.resolveDrawableRes(reciterId, nameAr, nameEn)
    }
    val initials = remember(nameAr, nameEn) {
        ReciterImageRegistry.initialsFor(nameAr, nameEn)
    }
    val fallbackGradient = remember(reciterId, nameAr) {
        ReciterImageRegistry.fallbackColorsFor(reciterId ?: nameAr)
    }
    val borderColor = if (isSelected) {
        if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)
    } else {
        if (isDarkMode) Color(0x33FFFFFF) else Color(0x260F172A)
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp

    val fallbackContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(fallbackGradient)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.34f).coerceIn(9f, 20f).sp,
                maxLines = 1
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (drawableRes != null) {
            val request = remember(drawableRes, context) {
                ImageRequest.Builder(context)
                    .data(drawableRes)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = nameAr.ifBlank { nameEn },
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                loading = { fallbackContent() },
                error = { fallbackContent() }
            )
        } else {
            fallbackContent()
        }
    }
}
