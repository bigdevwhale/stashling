#!/usr/bin/env bash
# Safe tap on the test phone: only when no call is active and the demo app is in front.
#   tools/tap.sh X Y [out.png]
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
adb shell dumpsys window | grep -m1 mCurrentFocus | grep -q "app.stashling.demo/" || { echo "demo not in front, abort"; exit 1; }
adb shell input tap "$1" "$2"
sleep 1.8
if [ -n "${3:-}" ]; then adb exec-out screencap -p > "$3"; python -c "from PIL import Image;im=Image.open('$3');im.thumbnail((700,1500));im.save('$3')"; fi
