#!/usr/bin/env python3
"""逐屏比对 Android 实机渲染与 web 原型。

两边都要产出「同尺寸、无动画、无外壳」的图，否则没法逐像素比：

- 设备侧固定成正好 360×800dp：wm size 1080x2400 + wm density 480，截图即 1080×2400。
- web 侧 headless Chrome 用 --window-size=360,800 --force-device-scale-factor=3，同样 1080×2400。
- 两边都关动画。web 走 --force-prefers-reduced-motion，Android 走启动参数 nn_reduce_motion。
  这一步不能省：GranaryRing 的数字是 count-up 出来的，跑到一半截图会被误判成算错。

系统状态栏与手势条区域不参与比对 —— 那是系统画的，两边本来就不一样。

用法：
    tools/.venv/bin/python tools/compare_screens.py                  # 全部四屏四态
    tools/.venv/bin/python tools/compare_screens.py --screens P-05   # 只比一屏
    tools/.venv/bin/python tools/compare_screens.py --states dark-zh
"""

from __future__ import annotations

import argparse
import functools
import http.server
import re
import socketserver
import subprocess
import sys
import threading
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
WEB_DIST = ROOT / "web" / "dist"
OUT = ROOT / "build" / "screencompare"

CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PACKAGE = "com.nuttynest.storage"
ACTIVITY = f"{PACKAGE}/com.nuttynest.storage.MainActivity"

DENSITY = 3
WIDTH, HEIGHT = 360 * DENSITY, 800 * DENSITY

SCREENS = [f"P-{i:02d}" for i in range(1, 27)]

# 结构差异的验收线：低于 2% 视为还原到位
THRESHOLD = 0.02
# 单通道差值超过这个数才算「这个像素不一样」，压掉抗锯齿的灰阶抖动
CHANNEL_TOLERANCE = 32

# 逐像素比对时，两端的正文字体本来就不是同一套：
# web 原型跑在 macOS 上，中文 PingFang、西文 SF Pro；Android 是思源黑体 + Roboto。
# 同一句话的字形天生差几个像素，光看原始差异率会被字形淹没，看不出真正的布局偏差。
#
# 所以主指标取「结构差异」：允许每个像素在 1dp 邻域内找匹配，找得到就不算差异。
# 字形描边的错位、抗锯齿灰阶会被吸收掉，而错位 2dp 以上、颜色错、尺寸错这些
# 真问题一个都跑不掉。
SHIFT_TOLERANCE = DENSITY  # 1dp


@dataclass(frozen=True)
class State:
    key: str
    theme: str
    lang: str

    @property
    def web_query(self) -> str:
        return f"theme={self.theme}&lang={'en' if self.lang == 'en' else 'zh-CN'}"


STATES = [
    State("light-zh", "light", "zh"),
    State("light-en", "light", "en"),
    State("dark-zh", "dark", "zh"),
    State("dark-en", "dark", "en"),
]


# ---------------------------------------------------------------- 采集


class QuietHandler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *_args) -> None:
        pass


def serve_dist(port: int) -> socketserver.TCPServer:
    handler = functools.partial(QuietHandler, directory=str(WEB_DIST))
    socketserver.TCPServer.allow_reuse_address = True
    server = socketserver.TCPServer(("127.0.0.1", port), handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server


def shoot_web(port: int, screen: str, state: State, insets: Insets, path: Path, variant: str | None = None) -> None:
    url = (
        f"http://127.0.0.1:{port}/#/p/{screen}?bare=1&{state.web_query}"
        f"&statusbar={insets.status_dp}&navinset={insets.nav_dp}"
        f"{'&v=' + variant if variant else ''}"
    )
    subprocess.run(
        [
            CHROME,
            "--headless=new",
            f"--screenshot={path}",
            f"--window-size={360},{800}",
            f"--force-device-scale-factor={DENSITY}",
            "--force-prefers-reduced-motion",
            "--hide-scrollbars",
            "--disable-gpu",
            "--no-first-run",
            # 等首帧字体与布局稳定；虚拟时间跑完才落盘，比 sleep 稳
            "--virtual-time-budget=5000",
            url,
        ],
        check=True,
        capture_output=True,
    )


def adb(*args: str, **kwargs) -> subprocess.CompletedProcess:
    return subprocess.run(["adb", *args], check=True, capture_output=True, **kwargs)


@dataclass(frozen=True)
class Insets:
    """真机量到的系统栏高度，单位 px。web 侧要按这个改 --dev-status 才对得齐"""

    status: int
    nav: int

    @property
    def status_dp(self) -> int:
        return self.status // DENSITY

    @property
    def nav_dp(self) -> int:
        return self.nav // DENSITY


def read_insets() -> Insets:
    """
    从 dumpsys 里量状态栏与手势条。

    设计稿标称 24dp / 24dp，但真机不一定 —— 手上这台模拟器状态栏 52dp。
    写死会让整屏内容错位 28dp，比对结果全红，却不是还原问题。
    """
    dump = subprocess.run(
        ["adb", "shell", "dumpsys", "window"],
        check=True,
        capture_output=True,
        text=True,
    ).stdout

    def frame_height(kind: str) -> int:
        pattern = re.compile(rf"type={kind} frame=\[\d+,(\d+)\]\[\d+,(\d+)\]")
        match = pattern.search(dump)
        if not match:
            raise SystemExit(f"没能从 dumpsys 里量到 {kind} 的高度")
        return int(match.group(2)) - int(match.group(1))

    return Insets(status=frame_height("statusBars"), nav=frame_height("navigationBars"))


def prepare_device() -> None:
    adb("shell", "wm", "size", f"{WIDTH}x{HEIGHT}")
    adb("shell", "wm", "density", str(160 * DENSITY))
    for scale in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"):
        adb("shell", "settings", "put", "global", scale, "0")


def restore_device() -> None:
    adb("shell", "wm", "size", "reset")
    adb("shell", "wm", "density", "reset")


def screencap() -> bytes:
    return subprocess.run(
        ["adb", "exec-out", "screencap", "-p"],
        check=True,
        capture_output=True,
    ).stdout


def wait_until_drawn(timeout: float = 20.0) -> None:
    """
    等到系统报出首帧。

    不能只靠「连续两帧一样」：启动画面本身就是静止的，
    之前整批跑下来有几屏截到的是那个绿色小机器人。
    """
    deadline = time.time() + timeout
    while time.time() < deadline:
        log = subprocess.run(
            ["adb", "logcat", "-d", "-s", "ActivityTaskManager:I"],
            capture_output=True,
            text=True,
        ).stdout
        if f"Displayed {ACTIVITY.split('/')[0]}/.MainActivity" in log:
            return
        time.sleep(0.4)
    raise SystemExit("等不到首帧，检查设备是否还活着")


def shoot_android(screen: str, state: State, path: Path, variant: str | None = None) -> None:
    tag = "en" if state.lang == "en" else "zh-CN"

    # 语言必须在启动之前就位。留给 App 自己切会触发一次 Activity 重建，
    # 重建那一下会把启动参数指定的目的地丢掉，截出来是首页 —— 踩过一次。
    # 这条命令要 API 33+，老设备上失败也无所谓，App 里的 nn_lang 兜底。
    subprocess.run(
        ["adb", "shell", "cmd", "locale", "set-app-locales", PACKAGE, "--locales", tag],
        capture_output=True,
    )

    adb("shell", "am", "force-stop", PACKAGE)
    adb("logcat", "-c")
    time.sleep(0.5)
    command = [
        # -S 与 --activity-clear-task 都不能省：
        # 前者保证不会把 intent 投给残留实例，后者清掉上一屏留在任务栈里的
        # rememberSaveable 状态，否则重启后会恢复成上一次那一屏
        "shell", "am", "start", "-S", "--activity-clear-task", "-n", ACTIVITY,
        "--es", "nn_screen", screen,
        "--es", "nn_theme", state.theme,
        "--es", "nn_lang", tag,
        "--ez", "nn_reduce_motion", "true",
    ]
    if variant:
        command.extend(["--es", "nn_variant", variant])
    adb(*command)

    wait_until_drawn()

    # 等画面真正稳定：连续两帧完全一致才算落定，
    # 比固定 sleep 稳，也顺带挡住了截到动画中间的情况
    time.sleep(1.0)
    previous = screencap()
    for _ in range(12):
        time.sleep(0.6)
        current = screencap()
        if current == previous:
            path.write_bytes(current)
            return
        previous = current
    path.write_bytes(previous)


# ---------------------------------------------------------------- 比对


def load(path: Path) -> np.ndarray:
    img = Image.open(path).convert("RGB")
    if img.size != (WIDTH, HEIGHT):
        raise SystemExit(f"{path.name} 是 {img.size}，期望 {(WIDTH, HEIGHT)}")
    return np.asarray(img, dtype=np.int16)


def body(arr: np.ndarray, insets: Insets) -> np.ndarray:
    """去掉系统状态栏与手势条，只留 App 自己画的部分"""
    return arr[insets.status : HEIGHT - insets.nav]


def heatmap(diff: np.ndarray, base: np.ndarray) -> Image.Image:
    """差异处标红，其余压成半透明灰底，方便一眼看出偏在哪"""
    gray = base.mean(axis=2)
    out = np.stack([gray, gray, gray], axis=2) * 0.35 + 160
    out[diff] = (230, 60, 60)
    return Image.fromarray(out.astype(np.uint8))


def shift_tolerant_diff(web: np.ndarray, android: np.ndarray) -> np.ndarray:
    """每个像素在 ±1dp 邻域里找最接近的对应像素，返回还是对不上的那些"""
    best = None
    r = SHIFT_TOLERANCE
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            shifted = np.roll(np.roll(android, dy, axis=0), dx, axis=1)
            d = np.abs(web - shifted).max(axis=2)
            best = d if best is None else np.minimum(best, d)
    return best > CHANNEL_TOLERANCE


def compare(web: Path, android: Path, out_dir: Path, name: str, insets: Insets) -> tuple[float, float]:
    a, b = load(web), load(android)
    ab, bb = body(a, insets), body(b, insets)

    raw = float((np.abs(ab - bb).max(axis=2) > CHANNEL_TOLERANCE).mean())

    diff = shift_tolerant_diff(ab, bb)
    structural = float(diff.mean())

    gap = 16
    canvas = Image.new("RGB", (WIDTH * 3 + gap * 2, HEIGHT), (24, 24, 24))
    canvas.paste(Image.open(web), (0, 0))
    canvas.paste(Image.open(android), (WIDTH + gap, 0))
    canvas.paste(heatmap(diff, ab), (WIDTH * 2 + gap * 2, insets.status))
    canvas.save(out_dir / f"{name}.png")
    return structural, raw


# ---------------------------------------------------------------- 主流程


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--screens", nargs="*", default=SCREENS,
                        help="页面编号；可写 P-06:empty 或 P-06:error 比对变体")
    parser.add_argument("--states", nargs="*", default=[s.key for s in STATES])
    parser.add_argument("--port", type=int, default=4321)
    parser.add_argument("--skip-build", action="store_true", help="复用已有的 web/dist")
    parser.add_argument("--keep-size", action="store_true", help="比完不恢复设备分辨率")
    args = parser.parse_args()

    if not Path(CHROME).exists():
        raise SystemExit(f"没找到 Chrome：{CHROME}")

    if not args.skip_build or not WEB_DIST.exists():
        subprocess.run(["npm", "run", "build"], cwd=ROOT / "web", check=True)

    states = [s for s in STATES if s.key in args.states]
    # 不清空目录：只跑其中一屏时，上一轮其它屏的图还留着方便对照
    for sub in ("web", "android", "diff"):
        (OUT / sub).mkdir(parents=True, exist_ok=True)

    server = serve_dist(args.port)
    prepare_device()
    insets = read_insets()
    print(f"系统栏：状态栏 {insets.status_dp}dp，手势条 {insets.nav_dp}dp（web 侧按这个对齐）\n")

    failures = []
    try:
        for screen_arg in args.screens:
            screen, _, variant = screen_arg.partition(":")
            variant = variant or None
            for state in states:
                name = f"{screen}{'-' + variant if variant else ''}-{state.key}"
                web_png = OUT / "web" / f"{name}.png"
                android_png = OUT / "android" / f"{name}.png"

                shoot_web(args.port, screen, state, insets, web_png, variant)
                shoot_android(screen, state, android_png, variant)

                structural, raw = compare(web_png, android_png, OUT / "diff", name, insets)
                ok = structural < THRESHOLD
                print(
                    f"{'  ok' if ok else 'FAIL'}  {name:16s} "
                    f"结构 {structural * 100:5.2f}%   逐像素 {raw * 100:5.2f}%"
                )
                if not ok:
                    failures.append((name, structural))
    finally:
        server.shutdown()
        if not args.keep_size:
            restore_device()

    print(f"\n并排图与热力图：{OUT / 'diff'}")
    if failures:
        print(f"{len(failures)} 屏超出 {THRESHOLD * 100:.0f}% 验收线")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
