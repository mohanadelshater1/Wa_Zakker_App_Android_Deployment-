with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    text = f.read()

text = text.replace("""            } else {
                null
            }
            
            testMediaPlayer?.apply {""", "            testMediaPlayer?.apply {")

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(text)
