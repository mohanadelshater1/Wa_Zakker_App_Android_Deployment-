#!/bin/bash
sed -i 's/val destMakkah.*//g' app/build.gradle.kts
sed -i 's/val destMadinah.*//g' app/build.gradle.kts
sed -i 's/val destEgypt.*//g' app/build.gradle.kts
sed -i '/^    }}$/d' app/build.gradle.kts
