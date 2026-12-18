"""锅巴商城 favicon 生成脚本（红 + 黄，轴对称，田字格锅巴）。

改动颜色后直接重跑：python make_favicon.py
输出：
  favicon.ico      16x16
  favicon-256.png  256x256
"""

import math
import os
from PIL import Image, ImageDraw

OUT_DIR = os.path.dirname(os.path.abspath(__file__))

BASE = 256          # 目标大图尺寸
SCALE = 4           # 超采样倍率，先画大再缩，边缘更平滑
SIZE = BASE * SCALE

# 配色（RGBA）
RED = (214, 48, 49, 255)        # 主红 #D63031
RED_DARK = (155, 20, 20, 255)   # 深红 #9B1414，描边与缝隙
YELLOW = (255, 193, 7, 255)     # 金黄锅巴 #FFC107
PALE_GOLD = (255, 224, 130, 255)  # 浅金：数学纹样点缀 #FFE082

# 数学纹样参数
CENTER = 128.0
ROSE_A = 92.0          # 玫瑰线振幅
ROSE_K = 4             # k=4 -> 八瓣玫瑰线 r = a·cos(4θ)
RING_R = 112.0         # 同心圆半径
PETAL_COUNT = 12       # 极坐标等分点缀数


def s(v):
    """基准坐标 -> 超采样坐标"""
    return int(round(v * SCALE))


img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# 1) 红色圆角徽章底
d.rounded_rectangle(
    [s(6), s(6), s(250), s(250)],
    radius=s(58),
    fill=RED,
    outline=RED_DARK,
    width=s(6),
)

# 2) 数学纹样层：八瓣玫瑰线 + 同心圆 + 等分点缀（浅金细线，衬在锅巴后面）
def polar(r, theta):
    return s(CENTER + r * math.cos(theta)), s(CENTER + r * math.sin(theta))


# 玫瑰线 r = A·cos(kθ)，k=4 得八瓣；采样成闭合曲线
rose = [
    polar(ROSE_A * math.cos(ROSE_K * t), t)
    for t in (2 * math.pi * i / 720 for i in range(721))
]
d.line(rose, fill=PALE_GOLD, width=s(3), joint="curve")

# 同心细圆环
d.ellipse(
    [s(CENTER - RING_R), s(CENTER - RING_R), s(CENTER + RING_R), s(CENTER + RING_R)],
    outline=PALE_GOLD,
    width=s(2),
)

# 极坐标等分点缀（小圆点），绕圆均布
for j in range(PETAL_COUNT):
    t = 2 * math.pi * j / PETAL_COUNT
    cx, cy = polar(RING_R, t)
    r = s(4)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=PALE_GOLD)

# 3) 金黄锅巴方块（覆盖在纹样中心，田字格主体）
d.rounded_rectangle(
    [s(84), s(84), s(172), s(172)],
    radius=s(14),
    fill=YELLOW,
)

# 4) 十字缝隙 -> 田字格锅巴
bar = s(14)
d.rectangle([s(128) - bar // 2, s(84), s(128) + bar // 2, s(172)], fill=RED_DARK)
d.rectangle([s(84), s(128) - bar // 2, s(172), s(128) + bar // 2], fill=RED_DARK)

# 5) 四格气孔，位置中心对称
for cx, cy in [(104, 104), (152, 104), (104, 152), (152, 152)]:
    r = s(5)
    d.ellipse([s(cx) - r, s(cy) - r, s(cx) + r, s(cy) + r], fill=RED_DARK)

# 强制像素级轴对称：以左上象限为模板镜像填充另外三个象限
half = SIZE // 2
quadrant = img.crop((0, 0, half, half))
sym = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
sym.paste(quadrant, (0, 0))
sym.paste(quadrant.transpose(Image.FLIP_LEFT_RIGHT), (half, 0))
sym.paste(quadrant.transpose(Image.FLIP_TOP_BOTTOM), (0, half))
sym.paste(
    quadrant.transpose(Image.FLIP_LEFT_RIGHT).transpose(Image.FLIP_TOP_BOTTOM),
    (half, half),
)
img = sym

# 输出 256 PNG
png = img.resize((BASE, BASE), Image.LANCZOS)
png_path = os.path.join(OUT_DIR, "favicon-256.png")
png.save(png_path)

# 输出 16x16 ICO：小尺寸单独简化绘制（加粗十字、省略气孔），保证可辨识
ICO_BASE = 16
ICO_SCALE = 8               # 16*8 = 128 超采样
ICO_SIZE = ICO_BASE * ICO_SCALE
ico_img = Image.new("RGBA", (ICO_SIZE, ICO_SIZE), (0, 0, 0, 0))
idraw = ImageDraw.Draw(ico_img)


def is_(v):
    return v * ICO_SCALE


# 红底圆角徽章（满幅）
idraw.rounded_rectangle(
    [0, 0, ICO_SIZE - 1, ICO_SIZE - 1],
    radius=is_(3),
    fill=RED,
    outline=RED_DARK,
    width=is_(1),
)
# 金黄锅巴方块
idraw.rounded_rectangle(
    [is_(4), is_(4), is_(11), is_(11)],
    radius=is_(1),
    fill=YELLOW,
)
# 加粗十字缝（2px），把锅巴分成田字四格
idraw.rectangle([is_(7), is_(4), is_(8), is_(11)], fill=RED_DARK)
idraw.rectangle([is_(4), is_(7), is_(11), is_(8)], fill=RED_DARK)

# 镜像强制对称
ih = ICO_SIZE // 2
iq = ico_img.crop((0, 0, ih, ih))
isym = Image.new("RGBA", (ICO_SIZE, ICO_SIZE), (0, 0, 0, 0))
isym.paste(iq, (0, 0))
isym.paste(iq.transpose(Image.FLIP_LEFT_RIGHT), (ih, 0))
isym.paste(iq.transpose(Image.FLIP_TOP_BOTTOM), (0, ih))
isym.paste(iq.transpose(Image.FLIP_LEFT_RIGHT).transpose(Image.FLIP_TOP_BOTTOM), (ih, ih))

ico = isym.resize((ICO_BASE, ICO_BASE), Image.LANCZOS)
ico_path = os.path.join(OUT_DIR, "favicon.ico")
ico.save(ico_path, format="ICO", sizes=[(ICO_BASE, ICO_BASE)])

print("PNG:", png_path, png.size)
print("ICO:", ico_path, ico.size)
