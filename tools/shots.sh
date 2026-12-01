#!/usr/bin/env bash
# Every screen of the demo build to art/shots/*.png (no taps: demo deep links only).
#   tools/shots.sh [names...]
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
mkdir -p art/shots
adb shell svc power stayon usb
list=${*:-"glade lair:0 lair:4 find read search:хлеб search fair guests keeper more ravine bundles bundle add move help:find"}
for s in $list; do
  adb shell am start -n app.stashling.demo/app.stashling.MainActivity --es open "$s" >/dev/null
  sleep 3.5
  f="art/shots/$(echo "$s" | tr ':' '-').png"
  adb exec-out screencap -p > "$f"
  python -c "from PIL import Image;im=Image.open('$f');im.thumbnail((540,1170));im.save('$f')"
done
adb shell svc power stayon false
