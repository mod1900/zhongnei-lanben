#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
中内蓝本 · 应用图标生成器
设计：墨绿对角渐变圆角底 + 衬线「内」字 + 底部摊开书本线稿（呼应「蓝本」教材）
采用 4x 超采样绘制后 LANCZOS 缩小，保证各密度下边缘平滑。
用法：python3 make_icon.py
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "res")
FONT = "/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc"

SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

SS = 4  # 超采样倍数

TOP = np.array([46, 139, 87])    # 亮青绿 #2E8B57
BOT = np.array([16, 66, 50])     # 深墨绿 #104232
INK = (255, 255, 255, 255)       # 主文字白
BOOK = (206, 232, 218, 255)      # 书本线稿浅绿


def draw(px):
    S = px * SS

    # 1) 对角渐变背景
    xx, yy = np.meshgrid(np.linspace(0, 1, S), np.linspace(0, 1, S))
    t = (xx + yy) / 2.0
    rgb = (TOP[None, None, :] * (1 - t[..., None]) + BOT[None, None, :] * t[..., None]).astype(np.uint8)
    alpha = np.full((S, S, 1), 255, np.uint8)
    grad = Image.fromarray(np.concatenate([rgb, alpha], axis=2), "RGBA")

    # 2) 圆角遮罩
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.22), fill=255)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    img.paste(grad, (0, 0), mask)

    d = ImageDraw.Draw(img)

    # 3) 顶部柔和高光，增加质感
    hl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(hl).ellipse([-S * 0.3, -S * 0.55, S * 1.1, S * 0.45], fill=(255, 255, 255, 26))
    img = Image.alpha_composite(img, hl)
    d = ImageDraw.Draw(img)

    # 4) 中央衬线「内」字（偏上）
    font = ImageFont.truetype(FONT, int(S * 0.46))
    text = "内"
    bbox = d.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    x = (S - tw) / 2 - bbox[0]
    y = S * 0.13 - bbox[1]
    d.text((x, y), text, font=font, fill=INK)

    # 5) 底部摊开书本线稿
    cx = S / 2
    top_y = S * 0.70     # 书脊顶
    bot_y = S * 0.86     # 书脊底
    half_w = S * 0.26    # 半宽
    lift = S * 0.05      # 书页外翻上扬
    lw = max(2, int(S * 0.014))  # 线宽

    left = [(cx, top_y), (cx - half_w, top_y - lift),
            (cx - half_w, bot_y - lift), (cx, bot_y)]
    right = [(cx, top_y), (cx + half_w, top_y - lift),
             (cx + half_w, bot_y - lift), (cx, bot_y)]
    d.line(left, fill=BOOK, width=lw, joint="curve")
    d.line(right, fill=BOOK, width=lw, joint="curve")
    # 书页内横线
    for i, frac in enumerate([0.32, 0.58]):
        ly = top_y + (bot_y - top_y) * frac
        # 左页线
        d.line([(cx - half_w * 0.16, ly - lift * 0.4),
                (cx - half_w * 0.80, ly - lift * 0.9)], fill=BOOK, width=max(1, lw - 1))
        # 右页线
        d.line([(cx + half_w * 0.16, ly - lift * 0.4),
                (cx + half_w * 0.80, ly - lift * 0.9)], fill=BOOK, width=max(1, lw - 1))

    return img.resize((px, px), Image.LANCZOS)


def main():
    for folder, px in SIZES.items():
        d = os.path.join(RES, folder)
        os.makedirs(d, exist_ok=True)
        img = draw(px)
        img.save(os.path.join(d, "ic_launcher.png"))
        print(f"{folder}: {px}px OK")
    # 额外导出一张大图用于 README 展示
    preview = draw(512)
    preview.save(os.path.join(HERE, "..", "docs", "icon.png")) if os.path.isdir(os.path.join(HERE, "..", "docs")) else preview.save(os.path.join(HERE, "icon-preview.png"))
    print("预览图已导出")


if __name__ == "__main__":
    main()
