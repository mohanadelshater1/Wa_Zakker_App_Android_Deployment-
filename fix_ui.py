import re

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'r') as f:
    text = f.read()

correct_ui = """                // Battery Optimization Ignore Row/Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val actionButton = @Composable {
                        Button(
                            onClick = {
                                try {
                                    val intent = viewModel.getBatteryOptimizationIntent()
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBatteryOptimizationIgnored) Color(0x3334D399) else Color(0xFFF43F5E),
                                contentColor = Color.White
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isBatteryOptimizationIgnored) {
                                    viewModel.trans("محسن ✅", "Optimized ✅")
                                } else {
                                    viewModel.trans("إلغاء القيود ⚠️", "Disable Limits ⚠️")
                                }
                            )
                        }
                    }
                    val textContent = @Composable {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(viewModel.trans("إلغاء قيود البطارية", "Disable Battery Limits"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
                            Text(viewModel.trans("لضمان تشغيل الأذان في الخلفية، يرجى تعطيل تحسينات البطارية للتطبيق.", "To ensure background Adhan triggers, please disable battery optimizations for the app."), fontSize = 11.sp, color = Color(0xFFCBD5E1), textAlign = settingsTextAlign)
                        }
                    }
                    if (language == "en") {
                        textContent()
                        Spacer(modifier = Modifier.width(16.dp))
                        actionButton()
                    } else {
                        actionButton()
                        Spacer(modifier = Modifier.width(16.dp))
                        textContent()
                    }
                }
                
                // ADDED: AutoStart Settings Button
                Spacer(modifier = Modifier.height(16.dp))
                val isSupportedAutoStart = listOf("xiaomi", "oppo", "vivo", "oneplus", "samsung").contains(android.os.Build.MANUFACTURER.lowercase())
                if (isSupportedAutoStart) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val autoStartBtn = @Composable {
                            Button(
                                onClick = {
                                    val intents = viewModel.getAutoStartIntents()
                                    for (intent in intents) {
                                        try {
                                            context.startActivity(intent)
                                            break
                                        } catch (e: Exception) {}
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF020409)),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                            ) {
                                Text(viewModel.trans("تفعيل", "Enable"))
                            }
                        }
                        val autoStartText = @Composable {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(viewModel.trans("التشغيل التلقائي", "AutoStart"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
                                Text(viewModel.trans("لمنع إغلاق التطبيق نهائياً والتأكد من انطلاق الأذان في وقته، يجب تفعيل التشغيل التلقائي.", "To prevent the app from being force-closed and ensure Adhan rings on time, enable AutoStart."), fontSize = 11.sp, color = Color(0xFFCBD5E1), textAlign = settingsTextAlign)
                            }
                        }
                        if (language == "en") {
                            autoStartText()
                            Spacer(modifier = Modifier.width(16.dp))
                            autoStartBtn()
                        } else {
                            autoStartBtn()
                            Spacer(modifier = Modifier.width(16.dp))
                            autoStartText()
                        }
                    }
                }"""

text = re.sub(r'                // Battery Optimization Ignore Row/Card.*?                                    \} else \{\n                                        vibrator\.vibrate\(timings, -1\)\n                                    \}\n                                \}\n                            \},', correct_ui + '\n                            },', text, flags=re.DOTALL)
# Wait, this regex is wrong, it will delete too much.
