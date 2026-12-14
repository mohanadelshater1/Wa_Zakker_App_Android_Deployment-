import re

file_path = 'app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt'
with open(file_path, 'r') as f:
    text = f.read()

pattern = re.compile(r'                            prepare\(\)\n                            start\(\)\n                        \}')

replacement = """                            prepare()
                            start()
                            _isTestAdhanPlaying.value = true
                        }"""

text = pattern.sub(replacement, text)

with open(file_path, 'w') as f:
    f.write(text)

