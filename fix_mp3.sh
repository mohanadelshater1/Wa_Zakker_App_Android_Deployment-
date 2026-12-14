#!/bin/bash
cd app/src/main/res/raw/ || exit 1
rm -f adhan_makkah.mp3 adhan_madinah.mp3 adhan_egypt.mp3

curl -L -o adhan_makkah.mp3 "https://raw.githubusercontent.com/mohsalvi/adhan-audio/main/general/makkah-haram-02.mp3"
curl -L -o adhan_madinah.mp3 "https://raw.githubusercontent.com/mohsalvi/adhan-audio/main/general/madinah-02.mp3"
curl -L -o adhan_egypt.mp3 "https://raw.githubusercontent.com/mohsalvi/adhan-audio/main/general/abdul-basit-abdul-samad-01.mp3"
