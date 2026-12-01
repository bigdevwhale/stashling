#!/usr/bin/env bash
# Store screenshots: builds the demo in a language, seeds it afresh and saves eight screens to docs/screenshots/<lang>/.
#   tools/capture.sh ru|en
set -e
lang=${1:-ru}
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
export JAVA_HOME=${JAVA_HOME:-"/c/Program Files/Android/Android Studio/jbr"}
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
./gradlew assembleDebug -Pdemo -Pshots -Pdemolang=$lang -q
bash tools/install.sh app/build/outputs/apk/debug/app-debug.apk | tail -1
adb shell pm clear app.stashling.demo >/dev/null
adb shell svc power stayon usb
adb shell monkey -p app.stashling.demo -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 9
out=docs/screenshots/$lang; mkdir -p $out
q=$([ "$lang" = ru ] && echo хлеб || echo bread)
shot() { adb shell am start -n app.stashling.demo/app.stashling.MainActivity --es open "$1" >/dev/null 2>&1; sleep 4; adb exec-out screencap -p > "$out/$2.png"; }
shot glade 1-glade
shot lair:0 2-lair
shot find 3-find
shot "search:$q" 4-search
shot read 5-read
shot fair 6-fair
shot guests 7-guests
shot glade x
url=$([ "$lang" = ru ] && echo "https://ru.wikipedia.org/wiki/Сорока" || echo "https://en.wikipedia.org/wiki/Eurasian_magpie")
adb shell am start -n app.stashling.demo/app.stashling.share.ShareActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "$url" >/dev/null
sleep 1.6; adb exec-out screencap -p > "$out/8-share.png"
rm -f "$out/x.png"
adb shell am force-stop app.stashling.demo
adb shell svc power stayon false
echo "saved $out"
