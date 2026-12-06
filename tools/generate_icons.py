# -*- coding: utf-8 -*-
"""从 docs/icon-source.png（或 tools/logo_src.jpg）生成 App 图标资源。

用法:
    python tools/generate_icons.py [源图片路径]

产物:
    docs/icon.png                                    README / 关于页使用
    androidApp/src/main/res/mipmap-*/ic_launcher.png      各密度启动图标
    androidApp/src/main/res/mipmap-*/ic_launcher_round.png 圆形图标
    androidApp/src/main/res/drawable-xxxhdpi/ic_launcher_source.png 自适应图标前景位图
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC_CANDIDATES = [
    os.path.join(ROOT, "docs", "icon-source.png"),
    os.path.join(ROOT, "tools", "logo_src.jpg"),
]
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def find_logo_bbox(im: Image.Image):
    """找出浅蓝色圆角方形 logo 的包围盒（棋盘格背景是灰白）。"""
    w, h = im.size
    scale = 4
    px = im.load()
    xs, ys = [], []
    for y in range(0, h, scale):
        for x in range(0, w, scale):
            r, g, b = px[x, y]
            if b > 150 and b - r > 40 and b - g > 10:
                xs.append(x)
                ys.append(y)
    if not xs:
        return (0, 0, w, h)
    return (min(xs), min(ys), max(xs) + scale, max(ys) + scale)


def crop_square(im: Image.Image, bbox, pad_ratio: float = 0.015) -> Image.Image:
    x0, y0, x1, y1 = bbox
    w, h = x1 - x0, y1 - y0
    size = max(w, h)
    pad = int(size * pad_ratio)
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    half = size // 2 + pad
    left = max(0, cx - half)
    top = max(0, cy - half)
    right = min(im.size[0], left + half * 2)
    bottom = min(im.size[1], top + half * 2)
    return im.crop((left, top, right, bottom))


def bg_color(cropped: Image.Image):
    """采样 logo 底板主色（取左上角内边一小块的中位色）。"""
    w, h = cropped.size
    sample = cropped.crop((int(w * 0.06), int(h * 0.06), int(w * 0.14), int(h * 0.14)))
    pixels = list(sample.getdata())
    pixels.sort(key=lambda c: c[0] + c[1] + c[2])
    return pixels[len(pixels) // 2]


def rounded(im: Image.Image, size: int, radius_ratio: float, bg) -> Image.Image:
    art = im.resize((size, size), Image.LANCZOS).convert("RGB")
    canvas = Image.new("RGB", (size, size), bg)
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    draw.rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * radius_ratio), fill=255)
    canvas.paste(art, (0, 0), mask)
    return canvas


def circle(im: Image.Image, size: int, bg) -> Image.Image:
    art = im.resize((size, size), Image.LANCZOS).convert("RGB")
    canvas = Image.new("RGB", (size, size), bg)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    canvas.paste(art, (0, 0), mask)
    return canvas


def main():
    src = sys.argv[1] if len(sys.argv) > 1 else next((p for p in SRC_CANDIDATES if os.path.exists(p)), "")
    if not src or not os.path.exists(src):
        sys.exit("找不到源图片：docs/icon-source.png 或 tools/logo_src.jpg")
    im = Image.open(src).convert("RGB")
    bbox = find_logo_bbox(im)
    cropped = crop_square(im, bbox)
    bg = bg_color(cropped)
    hex_bg = "#{:02X}{:02X}{:02X}".format(*bg)
    print(f"logo bbox={bbox} crop={cropped.size} bg={hex_bg}")

    os.makedirs(os.path.join(ROOT, "docs"), exist_ok=True)
    rounded(cropped, 1024, 0.22, bg).save(os.path.join(ROOT, "docs", "icon.png"), "PNG")
    # 保留裁切后的源图，便于以后重新生成
    cropped.save(os.path.join(ROOT, "docs", "icon-source-cropped.png"), "PNG")

    for density, size in DENSITIES.items():
        res_dir = os.path.join(ROOT, "androidApp", "src", "main", "res", f"mipmap-{density}")
        os.makedirs(res_dir, exist_ok=True)
        rounded(cropped, size, 0.22, bg).save(os.path.join(res_dir, "ic_launcher.png"), "PNG")
        circle(cropped, size, bg).save(os.path.join(res_dir, "ic_launcher_round.png"), "PNG")

    drawable_dir = os.path.join(ROOT, "androidApp", "src", "main", "res", "drawable-xxxhdpi")
    os.makedirs(drawable_dir, exist_ok=True)
    rounded(cropped, 432, 0.22, bg).save(os.path.join(drawable_dir, "ic_launcher_source.png"), "PNG")
    print("图标生成完成，主色:", hex_bg)


if __name__ == "__main__":
    main()
