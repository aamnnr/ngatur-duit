"""
Generator gambar portfolio Duitku (SVG -> PNG via resvg).

Semua layar adalah mockup vektor yang digambar ulang mengikuti desain v4 di DESIGN.md
(permukaan pejal netral, maskot Koko), dengan data contoh — bukan tangkapan layar.

Jalankan dari folder ini:
    python generate.py          # menulis svg/id/*.svg dan svg/en/*.svg
lalu render dengan render.sh (resvg + font Plus Jakarta Sans dari aplikasi).
"""
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
FONT = "Plus Jakarta Sans"

LIGHT = dict(bg="#F2F2F5", ink="#1C1C1E", muted="#66666B", inc="#2B7450", exp="#B83E34", warn="#8A5A0C",
             card="#FFFFFF", track="#E5E5EA",
             primary="#1C1C1E", on_primary="#FFFFFF", sel="#000000", sel_a=0.06)
DARK = dict(bg="#0A0A0B", ink="#F5F5F7", muted="#B4B4B9", inc="#7ED3A0", exp="#FF8A80", warn="#F5C26B",
            card="#1C1C1E", track="#3A3A3C",
            primary="#F5F5F7", on_primary="#000000", sel="#FFFFFF", sel_a=0.14)

_uid = [0]

# Bahasa teks anotasi (judul, diagram, label). Teks di dalam mockup layar tetap bahasa Indonesia,
# karena memang itulah bahasa antarmuka aplikasinya.
LANG = "id"


def tr(id_text, en_text):
    return en_text if LANG == "en" else id_text


def uid(p="id"):
    _uid[0] += 1
    return f"{p}{_uid[0]}"


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def t(x, y, s, size=14, w=500, fill="#1C1C1E", anchor="start", op=1.0, ls=0):
    return (f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{w}" fill="{fill}" '
            f'text-anchor="{anchor}" fill-opacity="{op}" letter-spacing="{ls}">{esc(s)}</text>')


def defs_common():
    return f'''
    <filter id="shadowDark" x="-20%" y="-20%" width="140%" height="160%">
      <feDropShadow dx="0" dy="3" stdDeviation="5" flood-color="#000" flood-opacity="0.18"/>
    </filter>
    <filter id="phoneShadow" x="-30%" y="-20%" width="160%" height="150%">
      <feDropShadow dx="0" dy="18" stdDeviation="22" flood-color="#000" flood-opacity="0.16"/>
    </filter>
    <linearGradient id="silver" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFFFFF"/><stop offset="0.55" stop-color="#C7C7CC"/><stop offset="1" stop-color="#8E8E93"/>
    </linearGradient>
    <linearGradient id="silverDark" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#6E6E73"/><stop offset="1" stop-color="#2C2C2E"/>
    </linearGradient>
    <linearGradient id="walletCard" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#2E2E31"/><stop offset="1" stop-color="#1C1C1E"/>
    </linearGradient>
    <linearGradient id="relief" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFF" stop-opacity="0.13"/><stop offset="1" stop-color="#FFF" stop-opacity="0.02"/>
    </linearGradient>
    <linearGradient id="ring" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFF" stop-opacity="0.30"/><stop offset="1" stop-color="#FFF" stop-opacity="0.05"/>
    </linearGradient>
    <linearGradient id="iconBg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#3A3A3C"/><stop offset="1" stop-color="#0B0B0C"/>
    </linearGradient>
    '''


def card(x, y, w, h, r, c):
    """Permukaan pejal dengan garis tepi tipis (cardSurface di aplikasi)."""
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{c["card"]}"/>'
            f'<rect x="{x + 0.5}" y="{y + 0.5}" width="{w - 1}" height="{h - 1}" rx="{r}" fill="none" stroke="{c["ink"]}" '
            f'stroke-opacity="0.08" stroke-width="1"/>')


def backdrop(w, h, c):
    return f'<rect width="{w}" height="{h}" fill="{c["bg"]}"/>'


# ---------------------------------------------------------------- ikon garis 24x24
ICONS = {
    "home": '<path d="M4 11 L12 4 L20 11 V20 H14.5 V14 H9.5 V20 H4 Z" fill="none" stroke-linejoin="round"/>',
    "wallet": '<path d="M3.5 7.5 H18.5 A2 2 0 0 1 20.5 9.5 V18 A2 2 0 0 1 18.5 20 H5.5 A2 2 0 0 1 3.5 18 Z" fill="none"/><path d="M15 12 H20.5 V16 H15 A2 2 0 0 1 15 12 Z" fill="none"/><path d="M5 7.5 L15 4 L16.5 7.5" fill="none"/>',
    "insight": '<path d="M3 17 L9 11 L13 15 L21 7" fill="none" stroke-linecap="round" stroke-linejoin="round"/><circle cx="21" cy="7" r="1.6"/>',
    "flag": '<path d="M5.5 21 V4 H17 L15 8 L17 12 H5.5" fill="none" stroke-linejoin="round" stroke-linecap="round"/>',
    "bell": '<path d="M6 17 V11 A6 6 0 0 1 18 11 V17 L19.5 18.5 H4.5 Z" fill="none" stroke-linejoin="round"/><path d="M10 21 H14" stroke-linecap="round"/>',
    "eye": '<path d="M2.5 12 C5 7 9 5 12 5 C15 5 19 7 21.5 12 C19 17 15 19 12 19 C9 19 5 17 2.5 12 Z" fill="none"/><circle cx="12" cy="12" r="3" fill="none"/>',
    "send": '<path d="M3 20 L21 12 L3 4 L5.5 12 Z M5.5 12 H12" fill="none" stroke-linejoin="round"/>',
    "scan": '<path d="M4 8 V5 A1 1 0 0 1 5 4 H8 M16 4 H19 A1 1 0 0 1 20 5 V8 M20 16 V19 A1 1 0 0 1 19 20 H16 M8 20 H5 A1 1 0 0 1 4 19 V16 M8 12 H16" fill="none" stroke-linecap="round"/>',
    "bolt": '<path d="M13 3 L5 13 H11 L10 21 L19 10 H13 Z" fill="none" stroke-linejoin="round"/>',
    "chart": '<path d="M5 20 V11 M10 20 V5 M15 20 V13 M20 20 V8" fill="none" stroke-linecap="round"/>',
    "plus": '<path d="M12 5 V19 M5 12 H19" stroke-linecap="round"/>',
    "tune": '<path d="M4 7 H14 M18 7 H20 M4 17 H8 M12 17 H20 M14 4 V10 M8 14 V20" fill="none" stroke-linecap="round"/>',
    "edit": '<path d="M4 20 L5 15 L16 4 L20 8 L9 19 Z M14 6 L18 10" fill="none" stroke-linejoin="round"/>',
    "receipt": '<path d="M6 3 H18 V21 L15 19 L12 21 L9 19 L6 21 Z M9 8 H15 M9 12 H15 M9 16 H12" fill="none" stroke-linejoin="round" stroke-linecap="round"/>',
    "food": '<path d="M7 3 V21 M4.5 3 V8 A2.5 2.5 0 0 0 9.5 8 V3 M16 21 V3 C18.5 4 19.5 7 19.5 11 H16" fill="none" stroke-linecap="round"/>',
    "car": '<path d="M4 16 V12 L6 7 H18 L20 12 V16 Z M4 16 V19 H7 V16 M17 16 V19 H20 V16" fill="none" stroke-linejoin="round"/><circle cx="8" cy="13" r="1.2"/><circle cx="16" cy="13" r="1.2"/>',
    "bag": '<path d="M5 8 H19 L18 21 H6 Z M9 8 V6 A3 3 0 0 1 15 6 V8" fill="none" stroke-linejoin="round"/>',
    "salary": '<rect x="3" y="6" width="18" height="12" rx="2" fill="none"/><circle cx="12" cy="12" r="2.6" fill="none"/>',
    "bell2": '<path d="M12 3 V5" stroke-linecap="round"/>',
    "chat": '<path d="M4 5 H20 V16 H10 L5 20 V16 H4 Z" fill="none" stroke-linejoin="round"/>',
    "mic": '<rect x="9" y="3" width="6" height="11" rx="3" fill="none"/><path d="M5.5 11 A6.5 6.5 0 0 0 18.5 11 M12 17.5 V21" fill="none" stroke-linecap="round"/>',
    "camera": '<path d="M4 8 H8 L9.5 5.5 H14.5 L16 8 H20 V19 H4 Z" fill="none" stroke-linejoin="round"/><circle cx="12" cy="13" r="3.4" fill="none"/>',
    "notif": '<rect x="6" y="2.5" width="12" height="19" rx="2.5" fill="none"/><path d="M10 18.5 H14" stroke-linecap="round"/><circle cx="16.5" cy="5.5" r="2.4"/>',
    "send2": '<path d="M21 3 L10 14 M21 3 L14.5 21 L10 14 L3 9.5 Z" fill="none" stroke-linejoin="round"/>',
    "db": '<ellipse cx="12" cy="5.5" rx="7.5" ry="2.8" fill="none"/><path d="M4.5 5.5 V18.5 C4.5 20 7.8 21.3 12 21.3 C16.2 21.3 19.5 20 19.5 18.5 V5.5 M4.5 12 C4.5 13.5 7.8 14.8 12 14.8 C16.2 14.8 19.5 13.5 19.5 12" fill="none"/>',
    "cloud": '<path d="M7 18 H17.5 A4 4 0 0 0 17.5 10 A5.5 5.5 0 0 0 7 9.5 A4.3 4.3 0 0 0 7 18 Z" fill="none" stroke-linejoin="round"/>',
    "inbox": '<path d="M3.5 13 L6 5 H18 L20.5 13 V19 H3.5 Z M3.5 13 H8.5 L10 15.5 H14 L15.5 13 H20.5" fill="none" stroke-linejoin="round"/>',
    "lock": '<rect x="5" y="10.5" width="14" height="10" rx="2" fill="none"/><path d="M8 10.5 V7.5 A4 4 0 0 1 16 7.5 V10.5" fill="none"/>',
    "sparkle": '<path d="M12 3 L13.8 10.2 L21 12 L13.8 13.8 L12 21 L10.2 13.8 L3 12 L10.2 10.2 Z" fill="none" stroke-linejoin="round"/>',
    "target": '<circle cx="12" cy="12" r="8.5" fill="none"/><circle cx="12" cy="12" r="4.5" fill="none"/><circle cx="12" cy="12" r="1.2"/>',
    "calendar": '<rect x="3.5" y="5" width="17" height="15.5" rx="2" fill="none"/><path d="M3.5 10 H20.5 M8 3 V7 M16 3 V7" fill="none" stroke-linecap="round"/>',
}


def icon(name, x, y, size, color, sw=1.8):
    s = size / 24
    return (f'<g transform="translate({x} {y}) scale({s})" stroke="{color}" fill="{color}" stroke-width="{sw / s * s / s if False else sw}">'
            f'{ICONS[name]}</g>')


def icon_badge(name, x, y, size, c, tint=None):
    col = tint or c["ink"]
    return (f'<rect x="{x}" y="{y}" width="{size}" height="{size}" rx="{size * 0.3}" fill="{col}" fill-opacity="0.08"/>'
            + icon(name, x + size * 0.22, y + size * 0.22, size * 0.56, col))


# ---------------------------------------------------------------- Koko
def koko(cx, cy, r, mood="happy", dark=False):
    face = "#F5F5F7" if dark else "#1C1C1E"
    body = "url(#silverDark)" if dark else "url(#silver)"
    rim = "#8E8E93" if dark else "#9A9AA0"
    out = [f'<ellipse cx="{cx}" cy="{cy + r * 1.18}" rx="{r * 0.62}" ry="{r * 0.09}" fill="#000" fill-opacity="{0.35 if dark else 0.10}"/>',
           f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{body}" stroke="{rim}" stroke-width="{r * 0.065}"/>',
           f'<circle cx="{cx}" cy="{cy}" r="{r * 0.8}" fill="none" stroke="{rim}" stroke-opacity="0.35" stroke-width="{r * 0.03}"/>',
           f'<ellipse cx="{cx - r * 0.41}" cy="{cy - r * 0.6}" rx="{r * 0.21}" ry="{r * 0.12}" fill="#FFF" fill-opacity="{0.25 if dark else 0.85}"/>']
    ey = cy - r * 0.08
    for side in (-1, 1):
        ex = cx + side * r * 0.36
        if mood == "sleepy":
            out.append(f'<path d="M{ex - r * 0.11},{ey} Q{ex},{ey + r * 0.1} {ex + r * 0.11},{ey}" fill="none" stroke="{face}" stroke-width="{r * 0.075}" stroke-linecap="round"/>')
        else:
            out.append(f'<ellipse cx="{ex}" cy="{ey}" rx="{r * 0.085}" ry="{r * 0.12}" fill="{face}"/>')
            out.append(f'<circle cx="{ex + r * 0.03}" cy="{ey - r * 0.05}" r="{r * 0.035}" fill="#FFF"/>')
        if mood in ("worried", "sad"):
            inner = -r * 0.06 if mood == "sad" else -r * 0.02
            out.append(f'<line x1="{ex - side * r * 0.12}" y1="{ey - r * 0.26 + inner}" x2="{ex + side * r * 0.1}" y2="{ey - r * 0.3 - inner}" stroke="{face}" stroke-width="{r * 0.063}" stroke-linecap="round"/>')
    if mood == "happy":
        for side in (-1, 1):
            out.append(f'<ellipse cx="{cx + side * r * 0.55}" cy="{cy + r * 0.17}" rx="{r * 0.1}" ry="{r * 0.05}" fill="{face}" fill-opacity="0.12"/>')
    my = cy + r * 0.28
    sw = r * 0.09
    if mood == "happy":
        out.append(f'<path d="M{cx - r * 0.22},{my - r * 0.06} Q{cx},{my + r * 0.2} {cx + r * 0.22},{my - r * 0.06}" fill="none" stroke="{face}" stroke-width="{sw}" stroke-linecap="round"/>')
    elif mood == "calm":
        out.append(f'<path d="M{cx - r * 0.15},{my - r * 0.03} Q{cx},{my + r * 0.08} {cx + r * 0.15},{my - r * 0.03}" fill="none" stroke="{face}" stroke-width="{sw}" stroke-linecap="round"/>')
    elif mood == "worried":
        out.append(f'<path d="M{cx - r * 0.2},{my} Q{cx - r * 0.1},{my - r * 0.07} {cx},{my} Q{cx + r * 0.1},{my + r * 0.07} {cx + r * 0.2},{my}" fill="none" stroke="{face}" stroke-width="{sw}" stroke-linecap="round"/>')
    elif mood == "sad":
        out.append(f'<path d="M{cx - r * 0.18},{my + r * 0.08} Q{cx},{my - r * 0.1} {cx + r * 0.18},{my + r * 0.08}" fill="none" stroke="{face}" stroke-width="{sw}" stroke-linecap="round"/>')
    elif mood == "sleepy":
        out.append(f'<circle cx="{cx}" cy="{my}" r="{r * 0.07}" fill="none" stroke="{face}" stroke-width="{sw * 0.8}"/>')
        for i, (dx, dy, s, op) in enumerate([(0.85, -0.85, 0.16, 0.8), (1.12, -1.25, 0.12, 0.5)]):
            zx, zy, zs = cx + r * dx, cy + r * dy, r * s
            out.append(f'<path d="M{zx},{zy} H{zx + zs} L{zx},{zy + zs} H{zx + zs}" fill="none" stroke="{face}" stroke-opacity="{op}" stroke-width="{r * 0.045}" stroke-linecap="round" stroke-linejoin="round"/>')
    return "".join(out)


def app_icon(x, y, size):
    s = size / 108
    cid = uid("ic")
    return f'''<g transform="translate({x} {y}) scale({s})">
      <defs><clipPath id="{cid}"><rect width="108" height="108" rx="30"/></clipPath></defs>
      <rect width="108" height="108" rx="30" fill="url(#iconBg)"/>
      <circle cx="30" cy="20" r="50" fill="#FFF" fill-opacity="0.06" clip-path="url(#{cid})"/>
      <g transform="translate(-27 -27) scale(1.5)">{koko(54, 53, 25.2, "happy")}</g>
    </g>'''


# ---------------------------------------------------------------- bagian layar
W, H = 390, 844


def status_bar(c):
    return (t(28, 34, "9:41", 15, 500, c["ink"])
            + f'<rect x="318" y="24" width="24" height="11" rx="3" fill="none" stroke="{c["ink"]}" stroke-width="1.2"/>'
            + f'<rect x="320" y="26" width="17" height="7" rx="1.5" fill="{c["ink"]}"/>'
            + "".join(f'<rect x="{292 + i * 5}" y="{33 - (i + 1) * 2.5}" width="3" height="{(i + 1) * 2.5}" rx="1" fill="{c["ink"]}"/>' for i in range(4)))


def circle_btn(cx, cy, r, name, c, badge=False, tint=None):
    out = card(cx - r, cy - r, 2 * r, 2 * r, r, c) + icon(name, cx - r * 0.48, cy - r * 0.48, r * 0.96, tint or c["ink"])
    if badge:
        out += f'<circle cx="{cx + r * 0.42}" cy="{cy - r * 0.42}" r="5" fill="{c["bg"]}"/><circle cx="{cx + r * 0.42}" cy="{cy - r * 0.42}" r="3.6" fill="{c["exp"]}"/>'
    return out


def embossed_coin(x, y, w, h):
    """Koin Koko timbul di kartu dompet; ukurannya sama dengan embossedCoin() di Cards.kt."""
    r = h * 0.54
    cx, cy = x + w - r * 0.60, y + h * 0.34
    out = [f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="url(#relief)"/>']
    for i in range(96):
        a = 2 * math.pi * i / 96
        dx, dy = math.cos(a), math.sin(a)
        lit = min(1, max(0.2, (-dx - dy) / 2 + 0.7))
        out.append(f'<line x1="{cx + dx * r * 0.94:.2f}" y1="{cy + dy * r * 0.94:.2f}" x2="{cx + dx * r * 0.99:.2f}" y2="{cy + dy * r * 0.99:.2f}" '
                   f'stroke="#FFF" stroke-opacity="{0.20 * lit:.3f}" stroke-width="1.2"/>')
    out.append(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="url(#ring)" stroke-width="1"/>')
    out.append(f'<circle cx="{cx}" cy="{cy}" r="{r * 0.86}" fill="none" stroke="url(#ring)" stroke-width="1.5"/>')
    for d, col, op in ((1, "#FFF", 0.16), (0, "#161618", 1)):
        ox, oy = cx + d, cy + d
        for sd in (-1, 1):
            out.append(f'<ellipse cx="{ox + sd * r * 0.30}" cy="{oy - r * 0.07}" rx="{r * 0.055}" ry="{r * 0.09}" fill="{col}" fill-opacity="{op}"/>')
        ax, ay = r * 0.26, r * 0.24
        a1, a2 = math.radians(25), math.radians(155)
        my = oy + r * 0.08
        out.append(f'<path d="M{ox + ax * math.cos(a1):.2f},{my + ay * math.sin(a1):.2f} A{ax},{ay} 0 0 1 {ox + ax * math.cos(a2):.2f},{my + ay * math.sin(a2):.2f}" '
                   f'fill="none" stroke="{col}" stroke-opacity="{op}" stroke-width="{r * 0.05}" stroke-linecap="round"/>')
    return "".join(out)


def wallet_card(x, y, w, name, balance, suffix, owner, inst, hidden=False):
    h = 200
    cid = uid("clip")
    ink = "#F5F5F7"
    out = [f'<defs><clipPath id="{cid}"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="20"/></clipPath></defs>',
           f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="20" fill="url(#walletCard)"/>',
           f'<g clip-path="url(#{cid})">{embossed_coin(x, y, w, h)}</g>',
           f'<rect x="{x + 0.5}" y="{y + 0.5}" width="{w - 1}" height="{h - 1}" rx="20" fill="none" stroke="#FFF" stroke-opacity="0.10"/>',
           t(x + 20, y + 37, name, 17, 500, ink), t(x + 20, y + 57, inst, 12, 400, ink, op=0.68),
           t(x + 20, y + 118, "Saldo tersedia", 12, 400, ink, op=0.68),
           t(x + 20, y + 147, "Rp ••••••" if hidden else balance, 26, 600, ink),
           t(x + 20, y + 179, owner, 12, 400, ink, op=0.68)]
    if suffix:
        out.append(t(x + w - 20, y + 179, f"•••• {suffix}", 12, 400, ink, "end", 0.68))
    return "".join(out)


def progress_card(x, y, w, c, title, spent, limit, ratio, status, status_col, foot):
    return "".join([card(x, y, w, 122, 16, c),
                    t(x + 16, y + 30, title, 14, 400, c["muted"]),
                    t(x + 16, y + 58, spent, 20, 500, c["ink"]),
                    t(x + 24 + len(spent) * 11.1, y + 58, f"dari {limit}", 14, 400, c["muted"]),
                    f'<rect x="{x + 16}" y="{y + 74}" width="{w - 32}" height="8" rx="4" fill="{c["track"]}"/>',
                    f'<rect x="{x + 16}" y="{y + 74}" width="{(w - 32) * ratio}" height="8" rx="4" fill="{status_col}"/>',
                    t(x + 16, y + 104, status, 12, 400, status_col),
                    t(x + w - 16, y + 104, foot, 12, 400, c["muted"], "end")])


def koko_card(x, y, w, c, mood, msg):
    lines = wrap(msg, 40)
    h = 84
    out = [card(x, y, w, h, 16, c), koko(x + 42, y + 40, 22, mood, c is DARK),
           t(x + 80, y + 30, "Koko", 12, 500, c["muted"])]
    for i, line in enumerate(lines[:2]):
        out.append(t(x + 80, y + 50 + i * 18, line, 14, 400, c["ink"]))
    return "".join(out)


def wrap(s, n):
    words, lines, cur = s.split(), [], ""
    for wd in words:
        if len(cur) + len(wd) + 1 > n and cur:
            lines.append(cur)
            cur = wd
        else:
            cur = (cur + " " + wd).strip()
    if cur:
        lines.append(cur)
    return lines


def quick_card(x, y, w, c, name, title, sub):
    return (card(x, y, w, 116, 16, c) + icon_badge(name, x + 16, y + 16, 40, c)
            + t(x + 16, y + 84, title, 15, 500, c["ink"]) + t(x + 16, y + 102, sub, 12, 400, c["muted"]))


def tx_row(x, y, w, c, name, title, sub, amount, kind):
    col = c["inc"] if kind == "in" else (c["exp"] if kind == "out" else c["muted"])
    return (card(x, y, w, 68, 16, c) + icon_badge(name, x + 12, y + 12, 44, c)
            + t(x + 68, y + 31, title, 16, 500, c["ink"]) + t(x + 68, y + 50, sub, 12, 400, c["muted"])
            + t(x + w - 12, y + 39, amount, 16, 500, col, "end"))


def bottom_bar(c, selected):
    y = 762
    # Satu-satunya kaca: di aplikasi latarnya diburamkan, di sini cukup dibuat hampir pejal.
    out = [f'<rect x="16" y="{y}" width="358" height="64" rx="32" fill="{c["card"]}" fill-opacity="0.96" filter="url(#shadowDark)"/>',
           f'<rect x="16.5" y="{y + 0.5}" width="357" height="63" rx="32" fill="none" stroke="{c["ink"]}" stroke-opacity="0.08"/>']
    slots = 5
    sw = (358 - 12) / slots
    sx = 22 + sw * selected
    out.append(f'<rect x="{sx}" y="{y + 6}" width="{sw}" height="52" rx="26" fill="{c["sel"]}" fill-opacity="{c["sel_a"]}"/>')
    tabs = [("home", "Beranda"), ("wallet", "Dompet"), None, ("insight", "Insight"), ("flag", "Rencana")]
    for i, tab in enumerate(tabs):
        if not tab:
            continue
        cx = 22 + sw * i + sw / 2
        col = c["ink"] if i == selected else c["muted"]
        out.append(icon(tab[0], cx - 11, y + 13, 22, col))
        out.append(t(cx, y + 50, tab[1], 10.5, 500 if i == selected else 400, col, "middle"))
    out.append(f'<circle cx="195" cy="{y + 2}" r="30" fill="{c["primary"]}" filter="url(#shadowDark)"/>')
    out.append(icon("plus", 180, y - 13, 30, c["on_primary"], 2.4))
    return "".join(out)


def home_indicator(c):
    return f'<rect x="130" y="832" width="130" height="5" rx="2.5" fill="{c["ink"]}" fill-opacity="0.35"/>'


# ---------------------------------------------------------------- layar
def screen_home(c, hidden=False):
    o = [backdrop(W, H, c), status_bar(c)]
    # header
    o.append(card(16, 64, 44, 44, 22, c) + t(38, 91, "A", 15, 500, c["ink"], "middle"))
    o.append(t(72, 80, "Aamiin", 12, 400, c["muted"]) + t(72, 101, "Desember 2026", 17, 500, c["ink"]))
    o.append(circle_btn(352, 86, 22, "bell", c, badge=True))
    # saldo
    o.append(t(20, 150, "Total saldo aktif", 14, 400, c["muted"]))
    o.append(t(20, 186, "Rp ••••••" if hidden else "Rp 4.850.000", 30, 600, c["ink"]))
    o.append(circle_btn(352, 176, 22, "eye", c, tint=c["muted"]))
    o.append(t(20, 212, "Backup terakhir 2 jam lalu", 12, 400, c["muted"]))
    o.append(wallet_card(16, 232, 358, "BCA", "Rp 3.250.000", "2038", "Aamiin", "BCA Digital · Utama", hidden))
    o.append(f'<rect x="164" y="442" width="20" height="6" rx="3" fill="{c["primary"]}"/>'
             + "".join(f'<circle cx="{c2}" cy="445" r="3" fill="{c["muted"]}" fill-opacity="0.4"/>' for c2 in (195, 209, 223)))
    o.append(progress_card(16, 462, 358, c, "Kebutuhan dan keinginan", "Rp 2.180.000", "Rp 4.960.000", 0.44, "Terkontrol rapi", c["inc"], "43% dari batas"))
    o.append(koko_card(16, 596, 358, c, "happy", "Masih aman, sisa Rp 2,78 jt bulan ini."))
    o.append(t(20, 712, "Aksi cepat", 17, 500, c["ink"]) + t(370, 712, "Lainnya", 14, 500, c["muted"], "end"))
    o.append(quick_card(16, 728, 173, c, "send", "Transfer", "Antar dompet"))
    o.append(quick_card(201, 728, 173, c, "scan", "Scan struk", "Otomatis dibaca AI"))
    o.append(bottom_bar(c, 0) + home_indicator(c))
    return "".join(o)


def screen_wallets(c):
    o = [backdrop(W, H, c), status_bar(c)]
    o.append(t(20, 92, "Dompet saya", 22, 500, c["ink"]) + t(20, 114, "4 dompet · total Rp 4.850.000", 12, 400, c["muted"]))
    o.append(circle_btn(300, 96, 22, "eye", c, tint=c["muted"]) + circle_btn(352, 96, 22, "plus", c))
    o.append(wallet_card(16, 146, 358, "GoPay", "Rp 640.000", "8812", "Aamiin", "GoPay"))
    o.append("".join(f'<circle cx="{cx}" cy="361" r="3" fill="{c["muted"]}" fill-opacity="0.5"/>' for cx in (176, 188, 212))
             + f'<rect x="195" y="358" width="18" height="6" rx="3" fill="{c["primary"]}"/>')
    for i, (ic, lb) in enumerate([("tune", "Sesuaikan"), ("edit", "Ubah"), ("receipt", "Riwayat"), ("send", "Transfer")]):
        cx = 52 + i * 95.3
        o.append(circle_btn(cx, 408, 26, ic, c))
        o.append(t(cx, 454, lb, 12, 500, c["muted"], "middle"))
    o.append(card(16, 474, 358, 112, 16, c))
    o.append(t(34, 504, "Arus Desember 2026", 15, 500, c["ink"]))
    o.append(t(34, 530, "Masuk", 12, 400, c["muted"]) + t(200, 530, "Keluar", 12, 400, c["muted"]))
    o.append(t(34, 552, "Rp 750.000", 16, 600, c["inc"]) + t(200, 552, "Rp 412.000", 16, 600, c["exp"]))
    o.append(f'<rect x="34" y="566" width="{322 * 0.645}" height="8" rx="4" fill="{c["inc"]}"/>'
             f'<rect x="{34 + 322 * 0.645}" y="566" width="{322 * 0.355}" height="8" rx="4" fill="{c["exp"]}"/>')
    o.append(t(20, 624, "Transaksi dompet ini", 17, 500, c["ink"]) + t(20, 648, "Hari ini", 13, 400, c["muted"]))
    o.append(tx_row(16, 660, 358, c, "food", "Kopi susu", "Makan & Minum • 08:12", "-Rp 28.000", "out"))
    o.append(tx_row(16, 736, 358, c, "car", "Ojek kantor", "Transportasi • 07:40", "-Rp 18.000", "out"))
    o.append(bottom_bar(c, 1) + home_indicator(c))
    return "".join(o)


def sliding_tabs(x, y, w, c, labels, sel):
    out = [card(x, y, w, 44, 12, c)]
    sw = (w - 8) / len(labels)
    out.append(f'<rect x="{x + 4 + sw * sel}" y="{y + 4}" width="{sw}" height="36" rx="8" fill="{c["primary"]}"/>')
    for i, lb in enumerate(labels):
        out.append(t(x + 4 + sw * i + sw / 2, y + 27, lb, 13.5, 500 if i == sel else 400, c["on_primary"] if i == sel else c["muted"], "middle"))
    return "".join(out)


def screen_insight(c):
    o = [backdrop(W, H, c), status_bar(c)]
    o.append(t(20, 92, "Insight", 22, 600, c["ink"]) + t(370, 92, "Pola belanja dan target", 12, 400, c["muted"], "end"))
    o.append(sliding_tabs(16, 110, 358, c, ["Bulan", "Kuartal", "Tahun"], 0))
    o.append(card(105, 168, 180, 36, 18, c) + t(195, 191, "‹    Desember 2026    ›", 13.5, 500, c["ink"], "middle"))
    o.append(card(16, 220, 358, 230, 16, c))
    o.append(t(34, 260, "Rp 2.180.000", 26, 600, c["ink"]))
    o.append(t(34, 282, "Pengeluaran Desember 2026", 12, 400, c["muted"]))
    o.append(t(356, 282, "-12% vs bulan sebelumnya", 12, 500, c["inc"], "end"))
    for gy in (324, 380, 436):
        o.append(f'<line x1="34" y1="{gy}" x2="356" y2="{gy}" stroke="{c["track"]}"/>')
    pts = [12, 30, 18, 26, 40, 22, 35, 58, 28, 44, 36, 70, 30, 52, 46, 38, 62, 41, 55, 48, 36, 66, 50, 42, 57, 40]
    xs = [34 + i * (322 / (len(pts) - 1)) for i in range(len(pts))]
    ys = [430 - p * 1.6 for p in pts]
    line = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in zip(xs, ys))
    gid = uid("area")
    o.append(f'<defs><linearGradient id="{gid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{c["ink"]}" stop-opacity="0.18"/><stop offset="1" stop-color="{c["ink"]}" stop-opacity="0"/></linearGradient></defs>')
    o.append(f'<path d="{line} L{xs[-1]:.1f},436 L{xs[0]:.1f},436 Z" fill="url(#{gid})"/>')
    o.append(f'<path d="{line}" fill="none" stroke="{c["ink"]}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>')
    o.append(f'<line x1="{xs[11]}" y1="306" x2="{xs[11]}" y2="436" stroke="{c["ink"]}" stroke-opacity="0.35"/><circle cx="{xs[11]}" cy="{ys[11]}" r="5" fill="{c["bg"]}" stroke="{c["ink"]}" stroke-width="2.5"/>')
    for i, (lb, val, col) in enumerate([("Masuk", "Rp 6,2 jt", c["inc"]), ("Keluar", "Rp 2,18 jt", c["exp"]), ("Selisih", "Rp 4,02 jt", c["inc"])]):
        x = 16 + i * 122
        o.append(card(x, 464, 114, 64, 16, c) + t(x + 14, 488, lb, 11.5, 400, c["muted"]) + t(x + 14, 512, val, 14.5, 600, col))
    o.append(card(16, 542, 358, 210, 16, c) + t(34, 572, "Rincian kategori", 15, 500, c["ink"]))
    cats = [("food", "Makan & Minum", "Rp 820.000", 1.0), ("car", "Transportasi", "Rp 460.000", 0.56), ("bag", "Belanja", "Rp 390.000", 0.48), ("bolt", "Tagihan", "Rp 310.000", 0.38)]
    for i, (ic, nm, val, r) in enumerate(cats):
        y = 590 + i * 40
        o.append(icon_badge(ic, 34, y, 30, c) + t(74, y + 13, nm, 13, 500, c["ink"]) + t(356, y + 13, val, 13, 600, c["ink"], "end"))
        o.append(f'<rect x="74" y="{y + 21}" width="282" height="5" rx="2.5" fill="{c["track"]}"/><rect x="74" y="{y + 21}" width="{282 * r}" height="5" rx="2.5" fill="{c["ink"]}" fill-opacity="0.75"/>')
    o.append(bottom_bar(c, 3) + home_indicator(c))
    return "".join(o)


def screen_plan(c):
    o = [backdrop(W, H, c), status_bar(c), t(20, 92, "Rencana", 22, 500, c["ink"])]
    # Dasar pembagian gaji 50/30/20.
    o.append(card(16, 112, 358, 176, 16, c) + icon("edit", 338, 126, 20, c["muted"], 1.6))
    o.append(t(32, 140, "Dasar pembagian Desember 2026", 14, 500, c["muted"]) + t(32, 170, "Rp 6.200.000", 22, 600, c["ink"]))
    o.append(t(32, 196, "• Gaji", 12, 400, c["muted"]) + t(358, 196, "Rp 6.200.000", 12, 600, c["ink"], "end"))
    o.append(t(32, 218, "Sisa 12 hari sampai gajian berikutnya", 12, 400, c["muted"]))
    cid = uid("alloc")
    o.append(f'<defs><clipPath id="{cid}"><rect x="32" y="236" width="326" height="8" rx="4"/></clipPath></defs><g clip-path="url(#{cid})">'
             f'<rect x="32" y="236" width="163" height="8" fill="{c["ink"]}"/><rect x="195" y="236" width="98" height="8" fill="{c["muted"]}"/>'
             f'<rect x="293" y="236" width="65" height="8" fill="{c["inc"]}"/></g>')
    o.append(t(32, 266, "Kebutuhan 50%  ·  Keinginan 30%  ·  Tabungan 20%", 11.5, 500, c["muted"]))
    groups = [("Kebutuhan", "Rp 1,59 jt / Rp 3,1 jt", 0.51, c["ink"], "Sisa Rp 1.510.000 · aman Rp 126rb/hari", c["inc"], "Rincian · 3 tagihan · 2 batas"),
              ("Keinginan", "Rp 590rb / Rp 1,86 jt", 0.32, c["ink"], "Sisa Rp 1.270.000 · aman Rp 106rb/hari", c["inc"], "Rincian · 1 batas"),
              ("Dana darurat & tabungan", "Rp 800rb / Rp 1,24 jt", 0.65, c["inc"], "Kurang Rp 440.000 · sisihkan di awal periode", c["warn"], "Dana darurat & 2 target")]
    for i, (nm, val, r, bar, status, scol, more) in enumerate(groups):
        y = 300 + i * 138
        o.append(card(16, y, 358, 126, 16, c) + t(32, y + 32, nm, 15, 500, c["ink"]) + t(358, y + 32, val, 13.5, 600, c["ink"], "end"))
        o.append(f'<rect x="32" y="{y + 48}" width="326" height="8" rx="4" fill="{c["track"]}"/><rect x="32" y="{y + 48}" width="{326 * r}" height="8" rx="4" fill="{bar}"/>')
        o.append(t(32, y + 78, status, 12, 500, scol) + t(32, y + 106, more, 12, 500, c["muted"]))
        o.append(f'<path d="M344,{y + 99} L350,{y + 105} L356,{y + 99}" fill="none" stroke="{c["muted"]}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>')
    o.append(card(16, 714, 358, 76, 16, c) + t(32, 744, "Utang & cicilan", 15, 500, c["ink"]))
    o.append(bottom_bar(c, 4) + home_indicator(c))
    return "".join(o)


def phone(x, y, scale, screen_svg, dark_frame=True, tilt=0):
    cid = uid("scr")
    frame = "#0B0B0C" if dark_frame else "#D1D1D6"
    return f'''<g transform="translate({x} {y}) rotate({tilt}) scale({scale})">
      <g filter="url(#phoneShadow)"><rect x="-12" y="-12" width="{W + 24}" height="{H + 24}" rx="62" fill="{frame}"/></g>
      <rect x="-12" y="-12" width="{W + 24}" height="{H + 24}" rx="62" fill="none" stroke="#FFF" stroke-opacity="0.18" stroke-width="2"/>
      <defs><clipPath id="{cid}"><rect width="{W}" height="{H}" rx="50"/></clipPath></defs>
      <g clip-path="url(#{cid})">{screen_svg}</g>
      <rect x="150" y="12" width="90" height="26" rx="13" fill="#000"/>
    </g>'''


def svg(w, h, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">'
            f'<defs>{defs_common()}</defs>{body}</svg>')


def chip(x, y, label, c, w=None):
    w = w or (len(label) * 8.2 + 28)
    return (card(x, y, w, 36, 18, c) + t(x + w / 2, y + 23, label, 14, 500, c["ink"], "middle"), w)


# ---------------------------------------------------------------- 1. sampul 1600x900
def cover():
    w, h = 1600, 900
    b = [backdrop(w, h, LIGHT)]
    b.append(app_icon(120, 170, 120))
    b.append(t(120, 380, "Duitku", 84, 600, LIGHT["ink"], ls=-2))
    b.append(t(124, 432, tr("Pencatat keuangan offline-first untuk Android", "Offline-first money tracker for Android"), 26, 500, LIGHT["muted"]))
    lines = [tr("Catat dalam tiga ketukan, atau biarkan notifikasi bank,", "Log it in three taps, or let bank notifications,"), tr("foto struk, dan suara menjadi draf untuk disetujui.", "receipt photos and voice become drafts to approve.")]
    for i, line in enumerate(lines):
        b.append(t(124, 490 + i * 32, line, 20, 400, LIGHT["ink"], op=0.8))
    x = 124
    for lb in ["Kotlin + Compose", "Room offline-first", "Cloudflare Workers", "Gemini AI"]:
        s, cw = chip(x, 586 if x < 700 else 586, lb, LIGHT)
        b.append(s)
        x += cw + 10
    b.append(t(124, 676, tr("Desain v4 · permukaan tenang · maskot Koko", "Design v4 · quiet surfaces · Koko mascot"), 15, 500, LIGHT["muted"]))
    b.append(phone(1040, 150, 0.78, screen_wallets(DARK), tilt=-6))
    b.append(phone(1240, 175, 0.78, screen_insight(LIGHT), dark_frame=False, tilt=6))
    b.append(phone(1100, 95, 0.86, screen_home(LIGHT)))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 2. alur pencatatan 1200x1200
def node(x, y, w, h, c, ic, title, sub, dark=False):
    out = card(x, y, w, h, 16, c) + icon_badge(ic, x + 18, y + (h - 48) / 2, 48, c)
    out += t(x + 80, y + h / 2 - 4, title, 19, 600, c["ink"])
    out += t(x + 80, y + h / 2 + 20, sub, 14, 400, c["muted"])
    return out


def arrow(x1, y1, x2, y2, c, dashed=False):
    d = ' stroke-dasharray="6 6"' if dashed else ""
    return (f'<path d="M{x1},{y1} C{(x1 + x2) / 2},{y1} {(x1 + x2) / 2},{y2} {x2 - 8},{y2}" fill="none" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2"{d}/>'
            f'<path d="M{x2 - 10},{y2 - 6} L{x2},{y2} L{x2 - 10},{y2 + 6}" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>')


def capture_flow():
    w, h = 1200, 1200
    c = LIGHT
    b = [backdrop(w, h, c)]
    b.append(t(70, 110, tr("Lima jalan masuk, semua ditinjau dulu", "Five ways in, all reviewed first"), 44, 600, c["ink"], ls=-1))
    b.append(t(72, 152, tr("Setiap sumber menjadi draf yang kamu setujui, tidak ada yang tercatat diam-diam.", "Every source becomes a draft you approve; nothing is recorded silently."), 19, 400, c["muted"]))
    srcs = [("notif", tr("Notifikasi bank", "Bank notifications"), "BCA, BRI, GoPay, DANA, OVO"), ("camera", tr("Foto struk", "Receipt photo"), tr("Gemini → JSON terstruktur", "Gemini → structured JSON")),
            ("chat", tr("Asisten AI", "AI assistant"), "“makan siang 35rb”"), ("edit", tr("Ketik cepat", "Quick type"), tr("“bakso 25rb gopay”, dibaca di HP", "“bakso 25rb gopay”, parsed on the phone")),
            ("mic", tr("Suara", "Voice"), tr("“kopi 25 ribu”, diurai di HP", "“kopi 25 ribu”, parsed on the phone"))]
    for i, (ic, ti, su) in enumerate(srcs):
        y = 220 + i * 128
        b.append(node(70, y, 420, 100, c, ic, ti, su))
        b.append(arrow(490, y + 50, 640, 540, c))
    b.append(card(640, 440, 300, 200, 20, c))
    b.append(icon_badge("inbox", 668, 470, 56, c))
    b.append(t(668, 562, tr("Draf untuk ditinjau", "Drafts to review"), 23, 600, c["ink"]))
    b.append(t(668, 588, tr("Inbox: notifikasi bank", "Inbox: bank notifications"), 14, 400, c["muted"]))
    b.append(t(668, 608, tr("Form terisi: struk, AI, ketik, suara", "Prefilled form: receipt, AI, text, voice"), 14, 400, c["muted"]))
    b.append(koko(890, 486, 26, "happy"))
    b.append(arrow(790, 640, 790, 760, c) if False else
             f'<path d="M790,640 V748" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2"/><path d="M784,740 L790,750 L796,740" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2" stroke-linecap="round"/>')
    b.append(card(560, 760, 460, 130, 20, c) + icon_badge("db", 588, 797, 56, c))
    b.append(t(664, 816, tr("Semua data di HP (Room)", "All data on the phone (Room)"), 20, 600, c["ink"]))
    b.append(t(664, 842, tr("Saldo dihitung dari transaksi · soft delete", "Balances derived from transactions · soft delete"), 14, 400, c["muted"]))
    b.append(t(664, 862, tr("Nominal Long rupiah penuh", "Amounts stored as Long whole rupiah"), 14, 400, c["muted"]))
    b.append(f'<path d="M790,890 V990" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2" stroke-dasharray="6 6"/>'
             f'<path d="M784,982 L790,992 L796,982" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2"/>')
    b.append(t(806, 945, tr("backup otomatis harian", "automatic daily backup"), 14, 500, c["muted"]))
    b.append(card(560, 1000, 460, 130, 20, c) + icon_badge("cloud", 588, 1037, 56, c))
    b.append(t(664, 1056, tr("Folder pilihanmu", "A folder you choose"), 20, 600, c["ink"]))
    b.append(t(664, 1082, tr("Di HP atau Google Drive · file JSON", "On the phone or Google Drive · JSON files"), 14, 400, c["muted"]))
    b.append(t(664, 1102, tr("14 backup terakhir disimpan", "Keeps the last 14 backups"), 14, 400, c["muted"]))
    b.append(card(70, 900, 420, 230, 20, c) + icon_badge("lock", 98, 930, 48, c))
    b.append(t(162, 962, tr("Tetap jalan tanpa sinyal", "Works without signal"), 20, 600, c["ink"]))
    for i, line in enumerate([tr("Catat manual & auto-import jalan offline.", "Manual entry & auto-import work offline."), tr("Internet hanya untuk Asisten AI dan scan.", "Internet only for the AI assistant and scans."),
                              tr("Biaya operasional: Rp 0 (paket gratis", "Running cost: Rp 0 (Cloudflare and"), tr("Cloudflare dan Gemini).", "Gemini free tiers).")]):
        b.append(t(98, 1010 + i * 28, line, 16, 400, c["ink"], op=0.8))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 3. terang & gelap 1200x1200
def light_dark():
    w, h = 1200, 1200
    b = [f'<rect width="{w}" height="{h}" fill="#F2F2F5"/>',
         f'<rect x="{w / 2}" width="{w / 2}" height="{h}" fill="#0A0A0B"/>']
    b.append(t(300, 96, tr("Terang", "Light"), 34, 600, LIGHT["ink"], "middle"))
    b.append(t(300, 130, tr("kartu putih di atas abu polos", "white cards on plain grey"), 17, 400, LIGHT["muted"], "middle"))
    b.append(t(900, 96, tr("Gelap", "Dark"), 34, 600, DARK["ink"], "middle"))
    b.append(t(900, 130, tr("kartu grafit di atas hitam", "graphite cards on black"), 17, 400, DARK["muted"], "middle"))
    b.append(phone(300 - 390 * 0.6 + 0, 180, 1.2, screen_home(LIGHT), dark_frame=False))
    b.append(phone(900 - 390 * 0.6, 180, 1.2, screen_home(DARK)))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 4. insight & rencana 1200x1200
def insight_plan():
    w, h = 1200, 1200
    c = LIGHT
    b = [backdrop(w, h, c)]
    b.append(t(70, 104, tr("Pantau belanja, bagi gaji", "Track spending, split your salary"), 40, 600, c["ink"], ls=-0.6))
    b.append(t(72, 142, tr("Tren per bulan, kuartal, dan tahun; gaji dibagi 50/30/20 sampai gajian berikutnya.", "Trends by month, quarter and year; salary split 50/30/20 until the next payday."), 18, 400, c["muted"]))
    b.append(phone(90, 210, 1.08, screen_insight(c), dark_frame=False))
    b.append(phone(640, 210, 1.08, screen_plan(c), dark_frame=False))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 5. Koko & widget 1200x1200
def widget_card(x, y, w, h, period=0):
    out = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="34" fill="#1C1C1E" filter="url(#shadowDark)"/>',
           f'<rect x="{x + 0.5}" y="{y + 0.5}" width="{w - 1}" height="{h - 1}" rx="34" fill="none" stroke="#FFF" stroke-opacity="0.12"/>',
           t(x + 26, y + 44, "Duitku", 17, 500, "#F5F5F7", op=0.65)]
    labels = ["Hari", "Minggu", "Bulan"]
    cx = x + w - 26
    for i in reversed(range(3)):
        lw = len(labels[i]) * 9 + 26
        cx -= lw
        sel = i == period
        out.append(f'<rect x="{cx}" y="{y + 24}" width="{lw}" height="28" rx="14" fill="{"#F2F2F7" if sel else "#FFFFFF"}" fill-opacity="{1 if sel else 0.13}"/>')
        out.append(t(cx + lw / 2, y + 43, labels[i], 14, 600, "#1C1C1E" if sel else "#F5F5F7", "middle"))
        cx -= 6
    out.append(t(x + 26, y + 92, "Pengeluaran hari ini", 16, 400, "#F5F5F7", op=0.65))
    out.append(t(x + 26, y + 132, "Rp 46.000", 36, 600, "#F5F5F7"))
    out.append(t(x + 26, y + 160, "3 transaksi", 16, 400, "#F5F5F7", op=0.65))
    bw = (w - 52 - 12) / 2
    for i, lb in enumerate(["Minggu: Rp 412rb", "Bulan: Rp 2,18 jt"]):
        bx = x + 26 + i * (bw + 12)
        out.append(f'<rect x="{bx}" y="{y + 178}" width="{bw}" height="36" rx="16" fill="#FFF" fill-opacity="0.12"/>')
        out.append(t(bx + bw / 2, y + 202, lb, 15, 500, "#F5F5F7", "middle"))
    return "".join(out)


def koko_widget():
    w, h = 1200, 1200
    c = LIGHT
    b = [backdrop(w, h, c)]
    b.append(t(70, 104, tr("Koko & widget layar utama", "Koko & home-screen widgets"), 40, 600, c["ink"], ls=-0.6))
    b.append(t(72, 142, tr("Maskot berekspresi sesuai kondisi anggaran; diketuk melompat dan memberi tips.", "The mascot reacts to your budget; tap it and it jumps and shares a tip."), 18, 400, c["muted"]))
    moods = [("happy", tr("Senang", "Happy"), tr("< 75% batas", "< 75% of limit")), ("worried", tr("Cemas", "Worried"), "75–99%"), ("sad", tr("Sedih", "Sad"), tr("lewat batas", "over the limit")),
             ("calm", tr("Tenang", "Calm"), tr("belum ada batas", "no limit set")), ("sleepy", tr("Tidur", "Asleep"), tr("23.00–05.00", "11 pm – 5 am"))]
    for i, (m, nm, cond) in enumerate(moods):
        cx = 150 + i * 225
        b.append(card(cx - 95, 200, 190, 250, 20, c))
        b.append(koko(cx, 300, 58, m))
        b.append(t(cx, 410, nm, 20, 600, c["ink"], "middle"))
        b.append(t(cx, 434, cond, 14, 400, c["muted"], "middle"))
    # wallpaper + widget + ikon
    b.append(f'<rect x="70" y="500" width="1060" height="630" rx="36" fill="#5F6B78"/>')
    b.append(t(110, 556, tr("Layar utama", "Home screen"), 16, 500, "#FFFFFF"))
    b.append(widget_card(110, 586, 560, 238, 0))
    b.append(t(110, 866, tr("Widget pengeluaran · ketuk chip untuk ganti periode", "Spending widget · tap a chip to switch period"), 15, 500, "#FFFFFF", op=0.9))
    # widget saldo
    b.append(f'<rect x="710" y="586" width="380" height="238" rx="34" fill="#1C1C1E" filter="url(#shadowDark)"/>')
    b.append(t(736, 630, "Duitku · Total saldo", 15, 400, "#F5F5F7", op=0.65))
    b.append(t(736, 670, "Rp 4.850.000", 30, 600, "#F5F5F7"))
    b.append(t(736, 698, "Pengeluaran bulan ini Rp 2.180.000", 14, 400, "#F5F5F7", op=0.65))
    b.append(f'<rect x="736" y="742" width="116" height="40" rx="20" fill="#F2F2F7"/>' + t(794, 768, "+  Catat", 15, 600, "#1C1C1E", "middle"))
    b.append(f'<rect x="864" y="742" width="128" height="40" rx="20" fill="#FFF" fill-opacity="0.2"/>' + t(928, 768, "Scan struk", 15, 600, "#F5F5F7", "middle"))
    b.append(t(710, 866, tr("Widget saldo & catat cepat", "Balance & quick-add widget"), 15, 500, "#FFFFFF", op=0.9))
    for i, (nm, kind) in enumerate([("Duitku", "icon"), ("", ""), ("", ""), ("", "")]):
        x = 150 + i * 140
        if kind == "icon":
            b.append(app_icon(x, 930, 96) + t(x + 48, 1060, nm, 15, 500, "#FFFFFF", "middle"))
        else:
            b.append(f'<rect x="{x}" y="930" width="96" height="96" rx="28" fill="#FFF" fill-opacity="0.28"/>')
    b.append(t(720, 980, tr("Ikon launcher v4: Koko", "Launcher icon v4: Koko"), 22, 600, "#FFFFFF"))
    b.append(t(720, 1010, tr("Adaptif + versi monokrom Android 13+", "Adaptive + Android 13+ monochrome"), 16, 400, "#FFFFFF", op=0.85))
    return svg(w, h, "".join(b))


if __name__ == "__main__":
    for lang in ("id", "en"):
        LANG = lang
        out = os.path.join(HERE, "svg", lang)
        os.makedirs(out, exist_ok=True)
        for name, fn in [("01-cover", cover), ("02-capture-flow", capture_flow), ("03-light-dark", light_dark),
                         ("04-insight-plan", insight_plan), ("05-koko-widget", koko_widget)]:
            with open(os.path.join(out, f"{name}.svg"), "w", encoding="utf-8") as f:
                f.write(fn())
            print("wrote", lang, name)
