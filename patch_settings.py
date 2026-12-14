import re

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'r') as f:
    content = f.read()

orig = """
        Spacer(modifier = Modifier.height(24.dp))

        // Quick informational footer
"""

new_card = """
        // Storage & Cache
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    viewModel.trans("مساحة التخزين والكاش", "Storage & Cache"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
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
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))

        // Quick informational footer
"""

content = content.replace(orig.strip(), new_card.strip())

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'w') as f:
    f.write(content)
