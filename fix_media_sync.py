import re

files = [
    'app/src/main/java/com/example/receiver/AlarmReceiver.kt',
    'app/src/main/java/com/example/service/PrayerPersistentService.kt',
    'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        text = f.read()

    # We will replace the try-catch block for mediaPlayer setting data source
    pattern = re.compile(r'                try \{\n                    if \(resId != null\) \{\n                        val afd = .*?openRawResourceFd\(resId\)\n                        if \(afd != null\) \{\n                            setDataSource\(afd\.fileDescriptor, afd\.startOffset, afd\.length\)\n                            afd\.close\(\)\n                        \}\n                    \} else if \(uri != null\) \{\n                        setDataSource\([^,]+, uri\)\n                    \}\n                    prepareAsync\(\)\n                \} catch \(e: Exception\) \{\n                    android\.util\.Log\.e\("[^"]+", "Failed to set data source", e\)\n                \}', re.DOTALL)
    
    def repl(m):
        log_tag = "AlarmReceiver" if "AlarmReceiver" in file_path else ("PrayerPersistentService" if "PrayerPersistent" in file_path else "SajdahViewModel")
        ctx = "context" if "PrayerPersistent" not in file_path else "this@PrayerPersistentService"
        return f"""                try {{
                    if (resId != null) {{
                        val afd = {ctx}.resources.openRawResourceFd(resId)
                        if (afd != null) {{
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                            prepare()
                            start()
                        }}
                    }} else if (uri != null) {{
                        setDataSource({ctx}, uri)
                        prepareAsync()
                    }}
                }} catch (e: Exception) {{
                    android.util.Log.e("{log_tag}", "Failed to set data source or prepare", e)
                }}"""

    text = pattern.sub(repl, text)
    
    # Also remove setOnPreparedListener for the local raw files, but since we have `prepareAsync` for `uri` we should keep it.
    # Actually if we call `start()` in `setOnPreparedListener`, calling `start()` after `prepare()` will just start it again or be ignored, which is fine, but maybe it throws?
    # No, start() on prepared state is fine. But wait, if we call prepare(), it reaches Prepared state. Then we call start(). Then setOnPreparedListener is NOT called for synchronous prepare!
    # Wait, setOnPreparedListener is ONLY called for prepareAsync().
    # So we don't need to change setOnPreparedListener, it will handle the `uri` case automatically.
    
    with open(file_path, 'w') as f:
        f.write(text)

