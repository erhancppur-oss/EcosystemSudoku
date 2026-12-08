# -*- coding: utf-8 -*-
"""Builds the Google Play art in store/: icon-512.png, feature-1024x500.png and screenshots/.

Run:  python tools/make_store_art.py
Sources are emulator captures (1080x2220) in store/raw. Screenshots drop the status bar, the
navigation bar and the (test) ad banner, and get an English caption on a moss header.
"""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
STORE = os.path.join(HERE, '..', 'store')
RAW = os.path.join(STORE, 'raw')
SERIF = 'C:/Windows/Fonts/georgiab.ttf'
SANS = 'C:/Windows/Fonts/segoeui.ttf'
SANS_B = 'C:/Windows/Fonts/segoeuib.ttf'

MOSS_TOP = (46, 94, 60)
MOSS_BOT = (18, 40, 27)
PARCH = (248, 238, 212)
GOLD = (242, 196, 90)

CAPTIONS = {
    '1_board': ('Sudoku with a living twist', 'Nine species instead of numbers'),
    '2_whisper': ('Nature\'s Whisper', 'Smart hints that explain why'),
    '3_predator_alert': ('Predators can\'t touch prey', 'A Fox may never sit next to a Rabbit'),
    '4_victory': ('Balance the ecosystem', 'Score time, streaks and balance'),
    '5_food_chain': ('Food Chain Wheel', 'Check every predator-prey pair'),
    '6_night_forest': ('Night Forest theme', 'Calm dark mode with fireflies'),
    '7_tutorial': ('Learn in 15 seconds', 'A playable 4x4 tutorial'),
}


def vgrad(w, h, top, bot):
    img = Image.new('RGB', (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        d.line([(0, y), (w, y)], fill=tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)))
    return img


def raw(name):
    return Image.open(os.path.join(RAW, name + '.png')).convert('RGB')


def rounded(img, r):
    m = Image.new('L', img.size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, img.size[0] - 1, img.size[1] - 1], r, fill=255)
    out = img.convert('RGBA')
    out.putalpha(m)
    return out


def paste_shadow(base, img, xy, r=40, blur=18):
    sh = Image.new('RGBA', (img.size[0] + blur * 4, img.size[1] + blur * 4), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([blur * 2, blur * 2 + 10, blur * 2 + img.size[0], blur * 2 + img.size[1] + 10], r, fill=(0, 0, 0, 120))
    sh = sh.filter(ImageFilter.GaussianBlur(blur))
    base.paste(sh, (xy[0] - blur * 2, xy[1] - blur * 2), sh)
    base.paste(img, xy, img)


def screenshots():
    out = os.path.join(STORE, 'screenshots')
    os.makedirs(out, exist_ok=True)
    W, H = 1080, 1920
    for name, (title, sub) in CAPTIONS.items():
        src = raw(name)
        body = src.crop((0, 72, 1080, 1915))  # no status bar, no banner, no nav bar
        canvas = vgrad(W, H, MOSS_TOP, MOSS_BOT)
        d = ImageDraw.Draw(canvas)
        d.text((W / 2, 120), title, font=ImageFont.truetype(SERIF, 66), fill=PARCH, anchor='mm')
        d.text((W / 2, 200), sub, font=ImageFont.truetype(SANS, 40), fill=GOLD, anchor='mm')
        scale = (H - 290) / body.size[1]
        shot = body.resize((int(body.size[0] * scale), int(body.size[1] * scale)), Image.LANCZOS)
        paste_shadow(canvas, rounded(shot, 36), ((W - shot.size[0]) // 2, 262))
        canvas.save(os.path.join(out, name + '.png'))


def icon():
    S = 512
    img = Image.new('RGB', (S, S))
    d = ImageDraw.Draw(img)
    for r in range(S, 0, -2):  # radial moss
        t = r / S
        c = tuple(int(78 + (23 - 78) * t) if i == 0 else int(138 + (51 - 138) * t) if i == 1 else int(79 + (35 - 79) * t) for i in range(3))
        d.ellipse([S / 2 - r, S * 0.38 - r, S / 2 + r, S * 0.38 + r], fill=c)
    # parchment board with a 3x3 grid, cut from the tutorial capture's species
    board = 380
    x0 = y0 = (S - board) // 2
    d.rounded_rectangle([x0 - 14, y0 - 14, x0 + board + 14, y0 + board + 14], 34, fill=(122, 90, 52))
    d.rounded_rectangle([x0, y0, x0 + board, y0 + board], 22, fill=PARCH)
    cell = board / 3
    for k in (1, 2):
        d.line([(x0 + k * cell, y0), (x0 + k * cell, y0 + board)], fill=(140, 110, 70), width=5)
        d.line([(x0, y0 + k * cell), (x0 + board, y0 + k * cell)], fill=(140, 110, 70), width=5)
    tut = raw('7_tutorial')  # 4x4 board: tiles are ~203px from (134, 668)
    def tile(r, c):
        t = tut.crop((134 + c * 203 + 16, 668 + r * 203 + 16, 134 + (c + 1) * 203 - 16, 668 + (r + 1) * 203 - 16))
        return t.resize((int(cell - 14), int(cell - 14)), Image.LANCZOS)
    picks = {(0, 0): (0, 1), (1, 1): (0, 0), (2, 2): (1, 1), (0, 2): (0, 3), (2, 0): (3, 0)}
    for (r, c), src in picks.items():
        t = tile(*src)
        img.paste(t, (int(x0 + c * cell + 7), int(y0 + r * cell + 7)))
    img.save(os.path.join(STORE, 'icon-512.png'))


def feature():
    W, H = 1024, 500
    img = vgrad(W, H, MOSS_TOP, MOSS_BOT)
    d = ImageDraw.Draw(img)
    d.ellipse([-200, -260, 520, 300], fill=(64, 118, 72))
    d.text((60, 150), 'EcoSystem', font=ImageFont.truetype(SERIF, 78), fill=PARCH, anchor='ls')
    d.text((60, 240), 'Sudoku', font=ImageFont.truetype(SERIF, 78), fill=PARCH, anchor='ls')
    d.text((62, 305), 'Nine species. One balance.', font=ImageFont.truetype(SANS_B, 32), fill=GOLD, anchor='ls')
    d.text((62, 352), 'Keep every predator away from its prey.', font=ImageFont.truetype(SANS, 26), fill=(220, 232, 210), anchor='ls')
    rot = raw('1_board').crop((28, 198, 1052, 1222)).resize((420, 420), Image.LANCZOS).convert('RGBA')
    rot = rot.rotate(-6, resample=Image.BICUBIC, expand=True)
    paste_shadow(img, rot, (W - rot.size[0] - 40, (H - rot.size[1]) // 2), r=30)
    img.save(os.path.join(STORE, 'feature-1024x500.png'))


if __name__ == '__main__':
    screenshots()
    icon()
    feature()
    print('store art written to', os.path.abspath(STORE))
