from PIL import Image, ImageDraw, ImageFont
import os

sizes = {
    'mipmap-mdpi': 48,
    'mipmap-hdpi': 72,
    'mipmap-xhdpi': 96,
    'mipmap-xxhdpi': 144,
    'mipmap-xxxhdpi': 192,
}

base_dir = os.path.join(os.path.dirname(__file__), 'app', 'src', 'main', 'res')

for folder, size in sizes.items():
    img = Image.new('RGBA', (size, size), (99, 102, 241, 255))
    draw = ImageDraw.Draw(img)
    # 画一个白色的“账”字简笔画（用矩形模拟账本）
    margin = size // 6
    line_h = (size - 2 * margin) // 4
    for i in range(4):
        y = margin + i * line_h + line_h // 4
        w = size - 2 * margin - (size // 10 if i == 1 else 0)
        draw.rounded_rectangle([margin, y, margin + w, y + line_h // 3], radius=2, fill=(255, 255, 255, 230))
    # 右上角小圆点
    r = size // 12
    draw.ellipse([size - margin - r, margin, size - margin, margin + r], fill=(255, 255, 255, 230))
    out_dir = os.path.join(base_dir, folder)
    os.makedirs(out_dir, exist_ok=True)
    img.save(os.path.join(out_dir, 'ic_launcher.png'))
    img.save(os.path.join(out_dir, 'ic_launcher_round.png'))
    print(f'Generated {folder}/{size}px icons')
