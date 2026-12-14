import re

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'r') as f:
    text = f.read()

text = text.replace("silenceAzan() // stop any previous playing Adhan sound first", "silenceAzan(context) // stop any previous playing Adhan sound first")
text = text.replace("setOnCompletionListener {\n                    silenceAzan()\n                }", "setOnCompletionListener {\n                    silenceAzan(context)\n                }")

with open('app/src/main/java/com/example/receiver/AlarmReceiver.kt', 'w') as f:
    f.write(text)
