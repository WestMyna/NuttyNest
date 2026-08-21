#!/usr/bin/env python3
"""把 web 原型的 i18n 字典生成成 Android 的 strings.xml。

两端的键名本来就按 UI_DESIGN §12.7 对齐，占位符也都是 %1$s 这种带位置的写法，
所以是纯机械转换。手抄 281 条 × 2 语言必然出错，而且以后文案改了还要再抄一遍，
所以固化成脚本：改完 web 的字典重跑一次即可。

用法：python3 tools/gen_strings.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WEB_I18N = ROOT / "web" / "src" / "i18n"
RES = ROOT / "app" / "src" / "main" / "res"

# 框架期自己加的键，web 字典里没有，生成时原样保留在末尾
EXTRA = {
    "zh": {
        "app_name": "松果小窝",
        "burrow_skeleton_title": "骨架自检",
        "burrow_theme_label": "主题",
        "burrow_theme_system": "跟随系统",
        "burrow_theme_light": "浅色",
        "burrow_theme_dark": "深色",
        "burrow_language_label": "语言",
        "burrow_language_system": "跟随系统",
        "burrow_language_zh": "简体中文",
        "burrow_language_en": "English",
        "burrow_motion_label": "减弱动效",
        "burrow_capability_label": "当前包的能力",
        "burrow_capability_market": "发行渠道：%1$s",
        "burrow_capability_arbitrary_dir": "可浏览任意目录",
        "burrow_capability_android_data": "可读 Android/data",
        "burrow_capability_silent_delete": "删除无需系统弹窗",
        "burrow_capacity_sample": "容量排版示例",
        "tidy_placeholder_title": "还没开始整理",
        "tidy_placeholder_desc": "巨型松果、双胞胎松果都会挂在这里",
        "pantry_placeholder_title": "储藏室是空的",
        "pantry_placeholder_desc": "分类、目录浏览和搜索会放在这一层",
        "burrow_placeholder_title": "树洞还没挖好",
        "burrow_placeholder_desc": "回收站、秘密树洞和设置都在这里",
    },
    "en": {
        "app_name": "NuttyNest",
        "burrow_skeleton_title": "Skeleton check",
        "burrow_theme_label": "Theme",
        "burrow_theme_system": "Follow system",
        "burrow_theme_light": "Light",
        "burrow_theme_dark": "Dark",
        "burrow_language_label": "Language",
        "burrow_language_system": "Follow system",
        "burrow_language_zh": "简体中文",
        "burrow_language_en": "English",
        "burrow_motion_label": "Reduce motion",
        "burrow_capability_label": "What this build can do",
        "burrow_capability_market": "Channel: %1$s",
        "burrow_capability_arbitrary_dir": "Can browse any folder",
        "burrow_capability_android_data": "Can read Android/data",
        "burrow_capability_silent_delete": "Deletes without a system prompt",
        "burrow_capacity_sample": "Capacity layout sample",
        "tidy_placeholder_title": "Nothing tidied yet",
        "tidy_placeholder_desc": "Big Nuts and Twin Nuts will live here",
        "pantry_placeholder_title": "The pantry is empty",
        "pantry_placeholder_desc": "Categories, folders and search go on this shelf",
        "burrow_placeholder_title": "The burrow is still being dug",
        "burrow_placeholder_desc": "Tree Hollow, Secret Hollow and settings live here",
    },
}

HEADER_ZH = """<!--
  本文件由 tools/gen_strings.py 从 web/src/i18n/zh-CN.ts 生成，不要手改。
  改文案请改 web 侧字典再重跑脚本，否则原型与 App 会漂。

  简体中文同时是兜底语言（§12.1 刻意放在 values/ 而不是 values-zh/，
  这样任何没覆盖到的 locale 回落成中文而不是空串）。

  §12.7 命名规范：{page}_{element}_{semantic}，全小写下划线。
  跨页复用的走 common_ 前缀，contentDescription 走 a11y_ 前缀。
-->"""

HEADER_EN = """<!--
  本文件由 tools/gen_strings.py 从 web/src/i18n/en.ts 生成，不要手改。

  §12.3 的语气规则：鼓励而非指责，第一人称是 Nutty，句子不超过 12 词。
  禁用词：junk / garbage / trash / boost / speed up / optimize / accelerate /
  warning / danger / critical —— 既跑偏品牌，也是 Play 政策的敏感词。

  键必须与 values/strings.xml 完全一一对应，lint 的 MissingTranslation 会卡这一点。
-->"""


def parse_ts(path: Path):
    """返回 [(kind, payload)]，kind 是 comment / string / plural。"""
    text = path.read_text(encoding="utf-8")
    body = text[text.index("= {") + 3 : text.rindex("}")]

    entries = []
    # 分节注释 /* ---- xxx ---- */ 保留下来，行注释 // 丢掉（那是给写 web 的人看的）
    # 值可能是单引号、双引号（文案里带撇号时），也可能因为过长而换行写在冒号下一行
    pattern = re.compile(
        r"/\*+\s*-*\s*(?P<section>[^*]+?)\s*-*\s*\*+/"
        r"|(?P<key>[A-Za-z_][A-Za-z0-9_]*)\s*:\s*"
        r"(?:'(?P<sq>(?:[^'\\]|\\.)*)'"
        r"|\"(?P<dq>(?:[^\"\\]|\\.)*)\""
        r"|\{(?P<plural>[^}]*)\})",
        re.S,
    )
    for m in pattern.finditer(body):
        if m.group("section"):
            entries.append(("comment", m.group("section").strip()))
        elif m.group("sq") is not None or m.group("dq") is not None:
            raw = m.group("sq") if m.group("sq") is not None else m.group("dq")
            entries.append(("string", (m.group("key"), unescape_ts(raw))))
        else:
            forms = {}
            for fm in re.finditer(r"(one|other)\s*:\s*'((?:[^'\\]|\\.)*)'", m.group("plural")):
                forms[fm.group(1)] = unescape_ts(fm.group(2))
            entries.append(("plural", (m.group("key"), forms)))
    return entries


def unescape_ts(s: str) -> str:
    return s.replace("\\'", "'").replace("\\\\", "\\").replace("\\n", "\n")


def xml_escape(s: str) -> str:
    """Android 的转义规则：& < > 走实体，单双引号走反斜杠。"""
    s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    s = s.replace("'", "\\'").replace('"', '\\"')
    s = s.replace("\n", "\\n")
    return s


def render(entries, extra: dict[str, str], header: str) -> str:
    out = ['<?xml version="1.0" encoding="utf-8"?>', header, "<resources>"]
    first = True
    for kind, payload in entries:
        if kind == "comment":
            if not first:
                out.append("")
            out.append(f"    <!-- {payload} -->")
        elif kind == "string":
            key, value = payload
            out.append(f'    <string name="{key}">{xml_escape(value)}</string>')
        else:
            key, forms = payload
            out.append(f'    <plurals name="{key}">')
            for quantity in ("one", "other"):
                if quantity in forms:
                    out.append(
                        f'        <item quantity="{quantity}">'
                        f"{xml_escape(forms[quantity])}</item>"
                    )
            out.append("    </plurals>")
        first = False

    out.append("")
    out.append("    <!-- 以下不来自 web 字典：App 名与骨架期自检面板 -->")
    for key, value in extra.items():
        out.append(f'    <string name="{key}">{xml_escape(value)}</string>')
    out.append("</resources>")
    return "\n".join(out) + "\n"


def main() -> int:
    zh = parse_ts(WEB_I18N / "zh-CN.ts")
    en = parse_ts(WEB_I18N / "en.ts")

    zh_keys = [p[0] for k, p in zh if k != "comment"]
    en_keys = {p[0] for k, p in en if k != "comment"}
    missing = [k for k in zh_keys if k not in en_keys]
    if missing:
        print(f"英文缺 {len(missing)} 条：{missing[:10]}", file=sys.stderr)
        return 1

    (RES / "values" / "strings.xml").write_text(
        render(zh, EXTRA["zh"], HEADER_ZH), encoding="utf-8"
    )
    (RES / "values-en" / "strings.xml").write_text(
        render(en, EXTRA["en"], HEADER_EN), encoding="utf-8"
    )
    print(f"生成 {len(zh_keys)} 条 × 2 语言")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
