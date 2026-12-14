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
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalAlignment = settingsAlign
                        ) {
                            Text(viewModel.trans("تشغيل الخلفية دون قيود", "Background Running Limits"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
                            Text(viewModel.trans("يمنع نظام تشغيل أندرويد من غلق التطبيق تلقائيا لضمان وصول الأذان في الوقت الدقيق", "Prevents Android from killing the app in background to guarantee precise on-time alerts"), fontSize = 11.sp, color = Color(0xFFCBD5E1), textAlign = settingsTextAlign)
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
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0x1AFFFFFF))
                Spacer(modifier = Modifier.height(16.dp))

                // AutoStart Settings Button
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
                                Text(viewModel.trans("تفعيل", "Enable"), fontWeight = FontWeight.Bold)
                            }
                        }
                        val autoStartText = @Composable {
                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                horizontalAlignment = settingsAlign
                            ) {
                                Text(viewModel.trans("التشغيل التلقائي (لشاومي وغيرها)", "AutoStart (Xiaomi, etc)"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, textAlign = settingsTextAlign)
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
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0x1AFFFFFF))
                    Spacer(modifier = Modifier.height(16.dp))
                }"""

# I need to match exactly from the FIRST occurrence of '// Battery Optimization Ignore Row/Card' 
# down to the Exact Alarm Permission Card.

pattern = re.compile(r'                // Battery Optimization Ignore Row/Card.*?                // Exact Alarm Scheduler Permission Card', re.DOTALL)
text = pattern.sub(correct_ui + '\n                // Exact Alarm Scheduler Permission Card', text)

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'w') as f:
    f.write(text)
