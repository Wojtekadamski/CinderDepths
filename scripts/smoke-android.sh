#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell am start -W -n pl.cinderdepths.game.debug/pl.cinderdepths.game.MainActivity
sleep 3
adb exec-out screencap -p > smoke-results/01-menu.png
# Fixed coordinate transform from the screenshot resolution to the canvas.
python3 - <<'PY'
import struct,subprocess,time
s=open('smoke-results/01-menu.png','rb').read(24)
w,h=struct.unpack('>II',s[16:24])
assert w>h,(w,h)
scale=min(w/1000,h/600);ox=(w-1000*scale)/2;oy=(h-600*scale)/2
def tap(x,y):
 subprocess.run(['adb','shell','input','tap',str(round(x*scale+ox)),str(round(y*scale+oy))],check=True)
 time.sleep(1)
def shot(name):
 with open('smoke-results/'+name+'.png','wb') as f:subprocess.run(['adb','exec-out','screencap','-p'],stdout=f,check=True)
tap(850,52);shot('00a-profile');tap(490,85);shot('00b-bestiary');tap(687,85);shot('00c-chronicle');tap(880,85);shot('00d-daily');tap(500,571);tap(500,521);shot('01b-settings');tap(410,170);shot('01c-auto-enabled');tap(890,308);shot('01d-music-settings');tap(500,556);tap(500,350);shot('02-classes');tap(640,36);shot('02b-endless-mode');tap(200,350);tap(840,550);shot('03-tutorial')
tap(800,538);shot('04-tutorial-attack');tap(500,538);shot('04b-story');tap(500,535);shot('05-dungeon')
tap(919,234);subprocess.run(['adb','shell','input','keyevent','103'],check=True);shot('05b-ability-control');tap(80,205);shot('06-leveling');tap(765,145);shot('07-class-talents');tap(500,136);shot('07b-common-talents');tap(800,136);shot('07c-class-talents');tap(500,550);tap(940,34);shot('08-pause');tap(500,356);shot('09-checkpoint-menu');tap(680,350);shot('10-resumed-run')
PY
adb shell pidof pl.cinderdepths.game.debug
if adb logcat -d -s AndroidRuntime:E | grep -q 'FATAL EXCEPTION'; then adb logcat -d -s AndroidRuntime:E; exit 1; fi
