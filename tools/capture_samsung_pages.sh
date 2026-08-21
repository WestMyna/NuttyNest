#!/usr/bin/env bash
set -euo pipefail

# Samsung 真机 P-01～P-26 全页面截图。
# 只允许运行国内 cn 渠道包，默认按主题保存到 screenshot/light 或 screenshot/dark。
# 保留设备真实分辨率、状态栏和导航栏。

NUTTY_SERIAL="${NUTTY_SERIAL:-RFCW91677VY}"
NUTTY_THEME="${NUTTY_THEME:-dark}"
NUTTY_OUTPUT="${NUTTY_OUTPUT:-screenshot/$NUTTY_THEME}"
NUTTY_LANG="${NUTTY_LANG:-zh-CN}"
# 国内 cn flavor 没有 applicationIdSuffix；禁止把截图流程切回 gp 包。
NUTTY_PACKAGE="com.nuttynest.storage"
NUTTY_ACTIVITY="com.nuttynest.storage.MainActivity"
NUTTY_REMOTE_SHOT="/sdcard/nuttynest-page-capture.png"
NUTTY_REMOTE_A="/sdcard/nuttynest-stability-a.png"
NUTTY_REMOTE_B="/sdcard/nuttynest-stability-b.png"
NUTTY_LOCAL_A="/tmp/nuttynest-stability-a.png"
NUTTY_LOCAL_B="/tmp/nuttynest-stability-b.png"

case "$NUTTY_THEME" in
  light|dark) ;;
  *)
    echo "NUTTY_THEME must be light or dark" >&2
    exit 1
    ;;
esac

page_slug() {
  case "$1" in
    P-01) echo "nest" ;;
    P-02) echo "scanning" ;;
    P-03) echo "result" ;;
    P-04) echo "granary" ;;
    P-05) echo "big-files" ;;
    P-06) echo "category" ;;
    P-07) echo "browse" ;;
    P-08) echo "search" ;;
    P-09) echo "move-target" ;;
    P-10) echo "apk" ;;
    P-11) echo "hibernate" ;;
    P-12) echo "duplicates" ;;
    P-13) echo "similar" ;;
    P-14) echo "empty-items" ;;
    P-15) echo "downloads" ;;
    P-16) echo "hollow" ;;
    P-17) echo "picks" ;;
    P-18) echo "trend" ;;
    P-19) echo "app-usage" ;;
    P-20) echo "archives" ;;
    P-21) echo "secret" ;;
    P-22) echo "permission" ;;
    P-23) echo "onboarding" ;;
    P-24) echo "tidy" ;;
    P-25) echo "pantry" ;;
    P-26) echo "burrow" ;;
    *) echo "page" ;;
  esac
}

wait_for_stable_frame() {
  sleep 1.2
  for _ in 1 2 3 4 5 6; do
    adb -s "$NUTTY_SERIAL" shell screencap -p "$NUTTY_REMOTE_A"
    adb -s "$NUTTY_SERIAL" pull "$NUTTY_REMOTE_A" "$NUTTY_LOCAL_A" >/dev/null
    sleep 0.6
    adb -s "$NUTTY_SERIAL" shell screencap -p "$NUTTY_REMOTE_B"
    adb -s "$NUTTY_SERIAL" pull "$NUTTY_REMOTE_B" "$NUTTY_LOCAL_B" >/dev/null
    if cmp -s "$NUTTY_LOCAL_A" "$NUTTY_LOCAL_B"; then
      return
    fi
  done
}

capture_page() {
  local page="$1"
  local slug
  local output
  slug="$(page_slug "$page")"
  output="$NUTTY_OUTPUT/${page}_${slug}.png"

  adb -s "$NUTTY_SERIAL" shell am force-stop "$NUTTY_PACKAGE"
  adb -s "$NUTTY_SERIAL" shell am start \
    -W -S --activity-clear-task \
    -n "$NUTTY_PACKAGE/$NUTTY_ACTIVITY" \
    --es nn_screen "$page" \
    --es nn_theme "$NUTTY_THEME" \
    --es nn_lang "$NUTTY_LANG" \
    --es nn_variant filled \
    --ez nn_reduce_motion true >/dev/null

  wait_for_stable_frame
  adb -s "$NUTTY_SERIAL" shell screencap -p "$NUTTY_REMOTE_SHOT"
  adb -s "$NUTTY_SERIAL" pull "$NUTTY_REMOTE_SHOT" "$output" >/dev/null
  echo "captured $output"
}

if ! adb devices | awk 'NR > 1 { print $1 }' | grep -qx "$NUTTY_SERIAL"; then
  echo "Samsung device $NUTTY_SERIAL is not connected" >&2
  exit 1
fi

mkdir -p "$NUTTY_OUTPUT"

if [ "$#" -eq 0 ]; then
  set -- \
    P-01 P-02 P-03 P-04 P-05 P-06 P-07 P-08 P-09 P-10 P-11 P-12 P-13 \
    P-14 P-15 P-16 P-17 P-18 P-19 P-20 P-21 P-22 P-23 P-24 P-25 P-26
fi

for page in "$@"; do
  capture_page "$page"
done
