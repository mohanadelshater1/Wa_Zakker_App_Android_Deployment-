import re

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'r') as f:
    content = f.read()

# Add state flows
state_flows = """
    val quranFontName by viewModel.quranFontName.collectAsStateWithLifecycle()
    val downloadedSurahs by viewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val downloadingSurahs by viewModel.downloadingSurahs.collectAsStateWithLifecycle()
"""
content = content.replace("    val quranFontName by viewModel.quranFontName.collectAsStateWithLifecycle()", state_flows)

# Modify the Row with Play/Open icons
orig_row = """
                            Icon(
                                imageVector = if (quranSubTab == 1) Icons.Filled.PlayArrow else Icons.Filled.ChevronRight,
                                contentDescription = if (quranSubTab == 1) "Play" else "Open",
                                tint = if (quranSubTab == 1) Color(0xFF38BDF8) else Color(0xFF475569)
                            )
"""

new_row = """
                            if (quranSubTab == 1) {
                                val selectedReciter = selectedStreamReciter
                                if (selectedReciter != null) {
                                    val cacheFileName = viewModel.getCacheFileName(selectedReciter.nameAr, surah.number)
                                    val isDownloaded = downloadedSurahs.contains(cacheFileName)
                                    val isDownloading = downloadingSurahs.contains(cacheFileName)

                                    if (isDownloading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                            strokeWidth = 2.dp
                                        )
                                    } else if (!isDownloaded) {
                                        IconButton(
                                            onClick = { 
                                                viewModel.downloadSurahAudio(selectedReciter.serverUrl, selectedReciter.nameAr, surah.number) 
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = "Download",
                                                tint = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = "Downloaded",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(20.dp).padding(end = 4.dp)
                                        )
                                    }
                                }
                            }
                            
                            Icon(
                                imageVector = if (quranSubTab == 1) Icons.Filled.PlayArrow else Icons.Filled.ChevronRight,
                                contentDescription = if (quranSubTab == 1) "Play" else "Open",
                                tint = if (quranSubTab == 1) Color(0xFF38BDF8) else Color(0xFF475569)
                            )
"""
content = content.replace(orig_row.strip(), new_row.strip())

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'w') as f:
    f.write(content)
