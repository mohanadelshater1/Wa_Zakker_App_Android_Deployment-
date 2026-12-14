import re

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'r') as f:
    content = f.read()

orig_state = """    val isAutoLocationEnabled by viewModel.isAutoLocationEnabled.collectAsStateWithLifecycle()"""
new_state = """    val isAutoLocationEnabled by viewModel.isAutoLocationEnabled.collectAsStateWithLifecycle()
    val quranCacheSizeBytes by viewModel.quranCacheSizeBytes.collectAsStateWithLifecycle()"""

content = content.replace(orig_state, new_state)

orig_ui = """                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val textContent = @Composable {
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalAlignment = settingsAlign
                        ) {
                            Text(viewModel.trans("مسح تلاوات القرآن المحملة", "Clear Downloaded Quran Audio"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
                            Text(viewModel.trans("حذف جميع الملفات الصوتية التي تم تنزيلها مسبقاً للاستماع بدون إنترنت وتوفير مساحة التخزين.", "Delete all downloaded audio files used for offline listening to free up storage space."), fontSize = 11.sp, color = Color(0xFFCBD5E1), textAlign = settingsTextAlign)
                        }
                    }
                    val buttonContent = @Composable {
                        IconButton(
                            onClick = { viewModel.clearQuranAudioCache() },
                            modifier = Modifier.background(Color(0x22EF4444), CircleShape)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Clear Cache", tint = Color(0xFFEF4444))
                        }
                    }
                    if (language == "en") {
                        textContent()
                        Spacer(modifier = Modifier.width(16.dp))
                        buttonContent()
                    } else {
                        buttonContent()
                        Spacer(modifier = Modifier.width(16.dp))
                        textContent()
                    }
                }"""

new_ui = """                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val textContent = @Composable {
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalAlignment = settingsAlign
                        ) {
                            Text(viewModel.trans("مسح تلاوات القرآن المحملة", "Clear Downloaded Quran Audio"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
                            Text(viewModel.trans("حذف جميع الملفات الصوتية التي تم تنزيلها مسبقاً للاستماع بدون إنترنت وتوفير مساحة التخزين.", "Delete all downloaded audio files used for offline listening to free up storage space."), fontSize = 11.sp, color = Color(0xFFCBD5E1), textAlign = settingsTextAlign)
                        }
                    }
                    val buttonContent = @Composable {
                        IconButton(
                            onClick = { viewModel.clearQuranAudioCache() },
                            modifier = Modifier.background(Color(0x22EF4444), CircleShape)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Clear Cache", tint = Color(0xFFEF4444))
                        }
                    }
                    if (language == "en") {
                        textContent()
                        Spacer(modifier = Modifier.width(16.dp))
                        buttonContent()
                    } else {
                        buttonContent()
                        Spacer(modifier = Modifier.width(16.dp))
                        textContent()
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                val cacheMb = quranCacheSizeBytes / (1024.0 * 1024.0)
                val formatMb = String.format(java.util.Locale.US, "%.1f MB", cacheMb)
                val maxMb = 500.0 // arbitrary visualization scale
                val progress = (cacheMb / maxMb).toFloat().coerceIn(0f, 1f)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        viewModel.trans("المساحة المستخدمة:", "Storage Used:"),
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatMb,
                        fontSize = 12.sp,
                        color = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    trackColor = Color(0x33FFFFFF)
                )"""

content = content.replace(orig_ui, new_ui)

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'w') as f:
    f.write(content)
