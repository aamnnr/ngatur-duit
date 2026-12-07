"""
Generator gambar portfolio Duitku (SVG -> PNG via resvg).

Semua layar adalah mockup vektor yang digambar ulang mengikuti desain v3 di DESIGN.md
(palet netral liquid glass, maskot Koko), dengan data contoh — bukan tangkapan layar.

Jalankan dari folder ini:
    python generate.py          # menulis svg/id/*.svg dan svg/en/*.svg
lalu render dengan render.sh (resvg + font Plus Jakarta Sans dari aplikasi).
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))
FONT = "Plus Jakarta Sans"

LIGHT = dict(bg="#F2F2F5", ink="#1C1C1E", muted="#8E8E93", inc="#2F7D57", exp="#C2453A", warn="#B7791F",
             glass="#FFFFFF", glass_a=0.72, rim="#FFFFFF", rim_a=0.9, track="#E5E5EA", blobs=("#FFFFFF", "#D9D9DF", "#E9E9EE"),
             primary="#1C1C1E", on_primary="#FFFFFF", sel="#000000", sel_a=0.06)
DARK = dict(bg="#0A0A0B", ink="#F5F5F7", muted="#B4B4B9", inc="#7ED3A0", exp="#FF8A80", warn="#F5C26B",
            glass="#FFFFFF", glass_a=0.10, rim="#FFFFFF", rim_a=0.28, track="#3A3A3C", blobs=("#2C2C30", "#1A1A1D", "#232326"),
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
    <filter id="shadow" x="-20%" y="-20%" width="140%" height="160%">
      <feDropShadow dx="0" dy="6" stdDeviation="9" flood-color="#000" flood-opacity="0.10"/>
    </filter>
    <filter id="shadowDark" x="-20%" y="-20%" width="140%" height="160%">
      <feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#000" flood-opacity="0.55"/>
    </filter>
    <filter id="phoneShadow" x="-30%" y="-20%" width="160%" height="150%">
      <feDropShadow dx="0" dy="30" stdDeviation="30" flood-color="#000" flood-opacity="0.28"/>
    </filter>
    <filter id="blur18"><feGaussianBlur stdDeviation="18"/></filter>
    <linearGradient id="silver" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFFFFF"/><stop offset="0.55" stop-color="#C7C7CC"/><stop offset="1" stop-color="#8E8E93"/>
    </linearGradient>
    <linearGradient id="silverDark" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#6E6E73"/><stop offset="1" stop-color="#2C2C2E"/>
    </linearGradient>
    <linearGradient id="walletCard" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#48484A"/><stop offset="0.5" stop-color="#1C1C1E"/><stop offset="1" stop-color="#050505"/>
    </linearGradient>
    <linearGradient id="walletSheen" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFF" stop-opacity="0"/><stop offset="0.38" stop-color="#FFF" stop-opacity="0.10"/><stop offset="0.5" stop-color="#FFF" stop-opacity="0"/>
    </linearGradient>
    <linearGradient id="chip" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#E5E5EA"/><stop offset="1" stop-color="#8E8E93"/>
    </linearGradient>
    <linearGradient id="iconBg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#3A3A3C"/><stop offset="1" stop-color="#0B0B0C"/>
    </linearGradient>
    <linearGradient id="glassSheen" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#FFF" stop-opacity="0.45"/><stop offset="1" stop-color="#FFF" stop-opacity="0"/>
    </linearGradient>
    <linearGradient id="glassSheenDark" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#FFF" stop-opacity="0.05"/><stop offset="1" stop-color="#FFF" stop-opacity="0"/>
    </linearGradient>
    '''


def glass(x, y, w, h, r, c, strong=False, shadow=True):
    a = c["glass_a"]
    if strong:
        a = 0.97 if c is LIGHT else 0.0
    fill = c["glass"] if not (strong and c is DARK) else "#1C1C1E"
    fa = a if not (strong and c is DARK) else 0.97
    sheen = "glassSheen" if c is LIGHT else "glassSheenDark"
    flt = (' filter="url(#shadow)"' if c is LIGHT else ' filter="url(#shadowDark)"') if shadow else ""
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" fill-opacity="{fa}"{flt}/>'
            f'<rect x="{x}" y="{y}" width="{w}" height="{h * 0.5}" rx="{r}" fill="url(#{sheen})"/>'
            f'<rect x="{x + 0.5}" y="{y + 0.5}" width="{w - 1}" height="{h - 1}" rx="{r}" fill="none" stroke="{c["rim"]}" '
            f'stroke-opacity="{c["rim_a"]}" stroke-width="1"/>')


def ambient(w, h, c, rx=0):
    a, b, d = c["blobs"]
    g1, g2, g3 = uid("b"), uid("b"), uid("b")
    return f'''
    <defs>
      <radialGradient id="{g1}"><stop offset="0" stop-color="{a}"/><stop offset="1" stop-color="{a}" stop-opacity="0"/></radialGradient>
      <radialGradient id="{g2}"><stop offset="0" stop-color="{b}"/><stop offset="1" stop-color="{b}" stop-opacity="0"/></radialGradient>
      <radialGradient id="{g3}"><stop offset="0" stop-color="{d}"/><stop offset="1" stop-color="{d}" stop-opacity="0"/></radialGradient>
    </defs>
    <rect width="{w}" height="{h}" rx="{rx}" fill="{c["bg"]}"/>
    <circle cx="{w * 0.18}" cy="{h * 0.12}" r="{w * 0.9}" fill="url(#{g1})"/>
    <circle cx="{w * 0.98}" cy="{h * 0.48}" r="{w * 0.8}" fill="url(#{g2})"/>
    <circle cx="{w * 0.3}" cy="{h * 0.92}" r="{w * 0.85}" fill="url(#{g3})"/>
    '''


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
    return (t(28, 34, "9:41", 15, 600, c["ink"])
            + f'<rect x="318" y="24" width="24" height="11" rx="3" fill="none" stroke="{c["ink"]}" stroke-width="1.2"/>'
            + f'<rect x="320" y="26" width="17" height="7" rx="1.5" fill="{c["ink"]}"/>'
            + "".join(f'<rect x="{292 + i * 5}" y="{33 - (i + 1) * 2.5}" width="3" height="{(i + 1) * 2.5}" rx="1" fill="{c["ink"]}"/>' for i in range(4)))


def circle_btn(cx, cy, r, name, c, badge=False, tint=None):
    out = glass(cx - r, cy - r, 2 * r, 2 * r, r, c) + icon(name, cx - r * 0.48, cy - r * 0.48, r * 0.96, tint or c["ink"])
    if badge:
        out += f'<circle cx="{cx + r * 0.42}" cy="{cy - r * 0.42}" r="5" fill="{c["bg"]}"/><circle cx="{cx + r * 0.42}" cy="{cy - r * 0.42}" r="3.6" fill="{c["exp"]}"/>'
    return out


def wallet_card(x, y, w, name, balance, suffix, owner, inst, hidden=False):
    h = 190
    cid = uid("clip")
    out = [f'<defs><clipPath id="{cid}"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="26"/></clipPath></defs>',
           f'<g filter="url(#shadowDark)"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="26" fill="url(#walletCard)"/></g>',
           f'<g clip-path="url(#{cid})"><rect x="{x}" y="{y}" width="{w}" height="{h}" fill="url(#walletSheen)"/>'
           f'<circle cx="{x}" cy="{y}" r="{w * 0.6}" fill="#FFF" fill-opacity="0.07"/></g>',
           f'<rect x="{x + 0.5}" y="{y + 0.5}" width="{w - 1}" height="{h - 1}" rx="26" fill="none" stroke="#FFF" stroke-opacity="0.18"/>']
    ink, muted = "#F5F5F7", "#F5F5F7"
    out.append(t(x + 20, y + 34, name, 16, 600, ink))
    cw = 92
    out.append(f'<rect x="{x + 28 + len(name) * 8.6}" y="{y + 20}" width="{cw}" height="20" rx="10" fill="#FFF" fill-opacity="0.12"/>')
    out.append(t(x + 28 + len(name) * 8.6 + cw / 2, y + 34, "OFFLINE READY", 9.5, 600, ink, "middle", 0.85, 0.8))
    out.append(f'<rect x="{x + w - 46}" y="{y + 21}" width="26" height="18" rx="4" fill="url(#chip)"/>')
    out.append(t(x + 20, y + 92, "Saldo Tersedia", 13, 400, muted, op=0.62))
    out.append(t(x + 20, y + 118, "Rp ••••••" if hidden else balance, 21, 700, ink))
    if suffix:
        out.append(t(x + w - 20, y + 118, f"••••  {suffix}", 15, 600, muted, "end", 0.62, 2))
    out.append(t(x + 20, y + 156, "NAMA PEMILIK", 9.5, 600, muted, op=0.62, ls=1))
    out.append(t(x + 20, y + 175, owner, 14, 600, ink))
    out.append(t(x + w - 62, y + 174, inst, 12, 400, muted, "end", 0.62))
    out.append(f'<circle cx="{x + w - 42}" cy="{y + 169}" r="11" fill="#FFF" fill-opacity="0.55"/><circle cx="{x + w - 30}" cy="{y + 169}" r="11" fill="#FFF" fill-opacity="0.28"/>')
    return "".join(out)


def progress_card(x, y, w, c, title, spent, limit, ratio, status, status_col, foot):
    out = [glass(x, y, w, 100, 20, c),
           t(x + 18, y + 30, title, 15, 600, c["ink"]),
           t(x + w - 18, y + 30, f"{spent} / {limit}", 14, 700, c["ink"], "end"),
           f'<rect x="{x + 18}" y="{y + 46}" width="{w - 36}" height="10" rx="5" fill="{c["track"]}"/>',
           f'<rect x="{x + 18}" y="{y + 46}" width="{(w - 36) * ratio}" height="10" rx="5" fill="{status_col}"/>',
           t(x + 18, y + 80, f"→ {status}", 11.5, 600, status_col),
           t(x + w - 18, y + 80, foot, 11.5, 500, c["muted"], "end")]
    return "".join(out)


def koko_card(x, y, w, c, mood, msg):
    lines = wrap(msg, 34)
    h = 84
    out = [glass(x, y, w, h, 22, c), koko(x + 42, y + 40, 22, mood, c is DARK),
           t(x + 80, y + 30, "Koko", 12, 700, c["muted"])]
    for i, line in enumerate(lines[:2]):
        out.append(t(x + 80, y + 50 + i * 18, line, 13.5, 500, c["ink"]))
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


def quick_card(x, y, w, c, name, title, sub, badge=None):
    out = [glass(x, y, w, 104, 20, c), icon_badge(name, x + 16, y + 16, 40, c)]
    if badge:
        out.append(f'<rect x="{x + w - 44}" y="{y + 18}" width="28" height="18" rx="9" fill="{c["track"]}"/>')
        out.append(t(x + w - 30, y + 31, badge, 10, 700, c["ink"], "middle"))
    out.append(t(x + 16, y + 78, title, 14.5, 600, c["ink"]))
    out.append(t(x + 16, y + 95, sub, 11.5, 400, c["muted"]))
    return "".join(out)


def tx_row(x, y, w, c, name, title, sub, amount, kind, status):
    col = c["inc"] if kind == "in" else (c["exp"] if kind == "out" else c["muted"])
    return (glass(x, y, w, 68, 18, c) + icon_badge(name, x + 12, y + 12, 44, c)
            + t(x + 68, y + 31, title, 15, 600, c["ink"]) + t(x + 68, y + 50, sub, 11.5, 400, c["muted"])
            + t(x + w - 14, y + 31, amount, 15, 700, col, "end") + t(x + w - 14, y + 50, status, 10.5, 500, c["muted"], "end"))


def bottom_bar(c, selected):
    y = 762
    out = [glass(16, y, 358, 64, 32, c, strong=True)]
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
        out.append(t(cx, y + 50, tab[1], 10.5, 600 if i == selected else 500, col, "middle"))
    out.append(f'<circle cx="195" cy="{y + 2}" r="30" fill="{c["primary"]}" filter="url(#shadowDark)"/>')
    out.append(icon("plus", 180, y - 13, 30, c["on_primary"], 2.4))
    return "".join(out)


def home_indicator(c):
    return f'<rect x="130" y="832" width="130" height="5" rx="2.5" fill="{c["ink"]}" fill-opacity="0.35"/>'


# ---------------------------------------------------------------- layar
def screen_home(c, hidden=False):
    o = [ambient(W, H, c), status_bar(c)]
    # header
    o.append(f'<circle cx="40" cy="86" r="24" fill="{c["track"]}"/>' + t(40, 91, "AA", 14, 700, c["ink"], "middle"))
    o.append(f'<circle cx="57" cy="103" r="7.5" fill="{c["bg"]}"/><circle cx="57" cy="103" r="5.5" fill="{c["inc"]}"/>')
    o.append(t(76, 80, "Selamat Pagi,", 13, 400, c["muted"]) + t(76, 100, "Aamiin", 17, 600, c["ink"]))
    o.append(circle_btn(352, 86, 22, "bell", c, badge=True))
    # saldo
    o.append(t(20, 146, "TOTAL SALDO AKTIF", 11.5, 600, c["muted"], ls=1.2))
    o.append(f'<rect x="170" y="133" width="66" height="18" rx="9" fill="{c["inc"]}" fill-opacity="0.14"/>'
             f'<circle cx="180" cy="142" r="3" fill="{c["inc"]}"/>' + t(187, 146, "Sinkron", 10.5, 600, c["inc"]))
    o.append(t(20, 186, "Rp ••••••" if hidden else "Rp 4.850.000", 30, 700, c["ink"], ls=-0.5))
    o.append(circle_btn(352, 176, 22, "eye", c, tint=c["muted"]))
    o.append(t(20, 212, "Terakhir disinkron 2 menit lalu", 11.5, 400, c["muted"]))
    o.append(wallet_card(16, 236, 358, "BCA", "Rp 3.250.000", "2038", "Aamiin", "BCA Digital • Utama", hidden))
    o.append(f'<rect x="183" y="440" width="18" height="6" rx="3" fill="{c["primary"]}"/>'
             + "".join(f'<circle cx="{c2}" cy="443" r="3" fill="{c["muted"]}" fill-opacity="0.5"/>' for c2 in (210, 222)))
    o.append(progress_card(16, 462, 358, c, "Pengeluaran Bulan Ini", "Rp 2.180.000", "3,5 jt", 0.62, "Terkontrol rapi", c["inc"], "62% dari batas"))
    o.append(koko_card(16, 576, 358, c, "happy", "Masih aman! Sisa Rp 1,32 jt untuk bulan ini."))
    o.append(t(20, 696, "Aksi Cepat", 17, 600, c["ink"]) + t(370, 696, "Lainnya", 13.5, 600, c["muted"], "end"))
    o.append(quick_card(16, 712, 173, c, "send", "Transfer", "Pindah saldo antar dompet"))
    o.append(quick_card(201, 712, 173, c, "scan", "Scan Struk", "Otomatis dibaca AI", "AI"))
    o.append(bottom_bar(c, 0) + home_indicator(c))
    return "".join(o)


def screen_wallets(c):
    o = [ambient(W, H, c), status_bar(c)]
    o.append(t(20, 92, "Dompet Saya", 22, 600, c["ink"]) + t(20, 114, "4 dompet · total Rp 4.850.000", 12, 400, c["muted"]))
    o.append(circle_btn(300, 96, 22, "eye", c, tint=c["muted"]) + circle_btn(352, 96, 22, "plus", c))
    o.append(wallet_card(16, 146, 358, "GoPay", "Rp 640.000", "8812", "Aamiin", "GoPay"))
    o.append("".join(f'<circle cx="{cx}" cy="353" r="3" fill="{c["muted"]}" fill-opacity="0.5"/>' for cx in (176, 188, 212))
             + f'<rect x="195" y="350" width="18" height="6" rx="3" fill="{c["primary"]}"/>')
    for i, (ic, lb) in enumerate([("tune", "Sesuaikan"), ("edit", "Ubah"), ("receipt", "Riwayat"), ("send", "Transfer")]):
        cx = 52 + i * 95.3
        o.append(circle_btn(cx, 404, 26, ic, c))
        o.append(t(cx, 450, lb, 12, 600, c["muted"], "middle"))
    o.append(glass(16, 474, 358, 112, 20, c))
    o.append(t(34, 504, "Arus Oktober 2026", 15, 600, c["ink"]))
    o.append(t(34, 530, "Masuk", 12, 400, c["muted"]) + t(200, 530, "Keluar", 12, 400, c["muted"]))
    o.append(t(34, 552, "Rp 750.000", 16, 700, c["inc"]) + t(200, 552, "Rp 412.000", 16, 700, c["exp"]))
    o.append(f'<rect x="34" y="566" width="{322 * 0.645}" height="8" rx="4" fill="{c["inc"]}"/>'
             f'<rect x="{34 + 322 * 0.645}" y="566" width="{322 * 0.355}" height="8" rx="4" fill="{c["exp"]}"/>')
    o.append(t(20, 624, "Transaksi dompet ini", 17, 600, c["ink"]) + t(20, 648, "Hari ini", 13, 400, c["muted"]))
    o.append(tx_row(16, 660, 358, c, "food", "Kopi susu", "Makan & Minum • 08:12", "-Rp 28.000", "out", "Selesai"))
    o.append(tx_row(16, 736, 358, c, "car", "Ojek kantor", "Transportasi • 07:40", "-Rp 18.000", "out", "Selesai"))
    o.append(bottom_bar(c, 1) + home_indicator(c))
    return "".join(o)


def sliding_tabs(x, y, w, c, labels, sel):
    out = [glass(x, y, w, 44, 14, c, shadow=False)]
    sw = (w - 8) / len(labels)
    out.append(f'<rect x="{x + 4 + sw * sel}" y="{y + 4}" width="{sw}" height="36" rx="10" fill="{"#FFFFFF" if c is LIGHT else "#FFFFFF"}" fill-opacity="{1 if c is LIGHT else 0.16}"/>')
    for i, lb in enumerate(labels):
        out.append(t(x + 4 + sw * i + sw / 2, y + 27, lb, 13.5, 600 if i == sel else 500, c["ink"] if i == sel else c["muted"], "middle"))
    return "".join(out)


def screen_insight(c):
    o = [ambient(W, H, c), status_bar(c)]
    o.append(t(20, 92, "Insight", 22, 700, c["ink"]) + t(370, 92, "Pola belanja dan target", 12, 400, c["muted"], "end"))
    o.append(sliding_tabs(16, 110, 358, c, ["Bulan", "Kuartal", "Tahun"], 0))
    o.append(glass(105, 168, 180, 36, 18, c, shadow=False) + t(195, 191, "‹    Oktober 2026    ›", 13.5, 600, c["ink"], "middle"))
    o.append(glass(16, 220, 358, 230, 20, c))
    o.append(t(34, 260, "Rp 2.180.000", 26, 700, c["ink"]))
    o.append(t(34, 282, "Pengeluaran Oktober 2026", 12, 400, c["muted"]))
    o.append(f'<rect x="232" y="268" width="124" height="20" rx="8" fill="{c["inc"]}" fill-opacity="0.12"/>' + t(294, 282, "-12% vs sebelumnya", 10.5, 600, c["inc"], "middle"))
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
        o.append(glass(x, 464, 114, 64, 16, c) + t(x + 14, 488, lb, 11.5, 400, c["muted"]) + t(x + 14, 512, val, 14.5, 700, col))
    o.append(glass(16, 542, 358, 210, 20, c) + t(34, 572, "Rincian kategori", 15, 600, c["ink"]))
    cats = [("food", "Makan & Minum", "Rp 820.000", 1.0), ("car", "Transportasi", "Rp 460.000", 0.56), ("bag", "Belanja", "Rp 390.000", 0.48), ("bolt", "Tagihan", "Rp 310.000", 0.38)]
    for i, (ic, nm, val, r) in enumerate(cats):
        y = 590 + i * 40
        o.append(icon_badge(ic, 34, y, 30, c) + t(74, y + 13, nm, 13, 600, c["ink"]) + t(356, y + 13, val, 13, 700, c["ink"], "end"))
        o.append(f'<rect x="74" y="{y + 21}" width="282" height="5" rx="2.5" fill="{c["track"]}"/><rect x="74" y="{y + 21}" width="{282 * r}" height="5" rx="2.5" fill="{c["ink"]}" fill-opacity="0.75"/>')
    o.append(bottom_bar(c, 3) + home_indicator(c))
    return "".join(o)


def screen_plan(c):
    o = [ambient(W, H, c), status_bar(c)]
    o.append(t(20, 92, "Rencana", 22, 600, c["ink"]) + circle_btn(352, 86, 22, "plus", c))
    o.append(sliding_tabs(16, 120, 358, c, ["Anggaran", "Tabungan", "Tagihan"], 0))
    o.append(progress_card(16, 180, 358, c, "Batas bulanan", "Rp 2.980.000", "3,5 jt", 0.85, "Mulai waspada", c["warn"], "85% dari batas"))
    o.append(t(20, 304, "Aman dibelanjakan Rp 74.000 per hari selama 7 hari lagi.", 12.5, 400, c["muted"]))
    budgets = [("food", "Makan", "Rp 1.240.000", "1,5 jt", 0.83, c["warn"], "Aman Rp 37.000/hari"),
               ("car", "Transportasi", "Rp 410.000", "600 rb", 0.68, c["inc"], "Aman Rp 27.000/hari"),
               ("bag", "Belanja", "Rp 560.000", "500 rb", 1.0, c["exp"], "Lebih Rp 60.000")]
    for i, (ic, nm, sp, lim, r, col, foot) in enumerate(budgets):
        y = 322 + i * 108
        o.append(glass(16, y, 358, 96, 20, c) + icon_badge(ic, 32, y + 16, 40, c))
        o.append(t(84, y + 34, nm, 15, 600, c["ink"]) + t(84, y + 53, f"{sp} / {lim}", 12, 400, c["muted"]))
        o.append(t(358, y + 34, foot, 11.5, 600, col, "end"))
        o.append(f'<rect x="32" y="{y + 70}" width="326" height="8" rx="4" fill="{c["track"]}"/><rect x="32" y="{y + 70}" width="{326 * r}" height="8" rx="4" fill="{col}"/>')
    o.append(glass(16, 650, 358, 76, 20, c) + icon_badge("target", 32, 668, 40, c)
             + t(84, 684, "Kalkulator realita", 15, 600, c["ink"]) + t(84, 704, "Gaji per detik, umur, rokok, langganan", 11.5, 400, c["muted"]))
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
    return (glass(x, y, w, 36, 18, c, shadow=False) + t(x + w / 2, y + 23, label, 14, 600, c["ink"], "middle"), w)


# ---------------------------------------------------------------- 1. sampul 1600x900
def cover():
    w, h = 1600, 900
    b = [ambient(w, h, LIGHT)]
    b.append(app_icon(120, 170, 120))
    b.append(t(120, 380, "Duitku", 84, 800, LIGHT["ink"], ls=-2))
    b.append(t(124, 432, tr("Pencatat keuangan offline-first untuk Android", "Offline-first money tracker for Android"), 26, 500, LIGHT["muted"]))
    lines = [tr("Catat dalam tiga ketukan — atau biarkan notifikasi bank,", "Log it in three taps — or let bank notifications,"), tr("foto struk, dan bot Telegram menjadi draf untuk disetujui.", "receipt photos and a Telegram bot become drafts to approve.")]
    for i, line in enumerate(lines):
        b.append(t(124, 490 + i * 32, line, 20, 400, LIGHT["ink"], op=0.8))
    x = 124
    for lb in ["Kotlin + Compose", "Room offline-first", "Supabase", "Gemini AI", "Telegram bot"]:
        s, cw = chip(x, 586 if x < 700 else 586, lb, LIGHT)
        b.append(s)
        x += cw + 10
    b.append(t(124, 676, tr("Desain v3 · liquid glass netral · maskot Koko", "Design v3 · neutral liquid glass · Koko mascot"), 15, 600, LIGHT["muted"], ls=0.5))
    b.append(phone(1040, 150, 0.78, screen_wallets(DARK), tilt=-6))
    b.append(phone(1240, 175, 0.78, screen_insight(LIGHT), dark_frame=False, tilt=6))
    b.append(phone(1100, 95, 0.86, screen_home(LIGHT)))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 2. alur pencatatan 1200x1200
def node(x, y, w, h, c, ic, title, sub, dark=False):
    out = glass(x, y, w, h, 22, c) + icon_badge(ic, x + 18, y + (h - 48) / 2, 48, c)
    out += t(x + 80, y + h / 2 - 4, title, 19, 700, c["ink"])
    out += t(x + 80, y + h / 2 + 20, sub, 14, 400, c["muted"])
    return out


def arrow(x1, y1, x2, y2, c, dashed=False):
    d = ' stroke-dasharray="6 6"' if dashed else ""
    return (f'<path d="M{x1},{y1} C{(x1 + x2) / 2},{y1} {(x1 + x2) / 2},{y2} {x2 - 8},{y2}" fill="none" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2"{d}/>'
            f'<path d="M{x2 - 10},{y2 - 6} L{x2},{y2} L{x2 - 10},{y2 + 6}" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>')


def capture_flow():
    w, h = 1200, 1200
    c = LIGHT
    b = [ambient(w, h, c)]
    b.append(t(70, 110, tr("Lima jalan masuk, semua ditinjau dulu", "Five ways in, all reviewed first"), 44, 800, c["ink"], ls=-1))
    b.append(t(72, 152, tr("Setiap sumber menjadi draf yang kamu setujui — tidak ada yang tercatat diam-diam.", "Every source becomes a draft you approve — nothing is recorded silently."), 19, 400, c["muted"]))
    srcs = [("notif", tr("Notifikasi bank", "Bank notifications"), "BCA, BRI, GoPay, DANA, OVO"), ("camera", tr("Foto struk", "Receipt photo"), tr("Gemini → JSON terstruktur", "Gemini → structured JSON")),
            ("chat", tr("Asisten AI", "AI assistant"), "“makan siang 35rb”"), ("send2", tr("Bot Telegram", "Telegram bot"), tr("teks & foto, kode 6 digit", "text & photos, 6-digit pairing")),
            ("mic", tr("Suara", "Voice"), tr("“kopi 25 ribu”, diurai di HP", "“kopi 25 ribu”, parsed on the phone"))]
    for i, (ic, ti, su) in enumerate(srcs):
        y = 220 + i * 128
        b.append(node(70, y, 420, 100, c, ic, ti, su))
        b.append(arrow(490, y + 50, 640, 540, c))
    b.append(glass(640, 440, 300, 200, 26, c))
    b.append(icon_badge("inbox", 668, 470, 56, c))
    b.append(t(668, 562, tr("Draf untuk ditinjau", "Drafts to review"), 23, 800, c["ink"]))
    b.append(t(668, 588, tr("Inbox: notifikasi & bot", "Inbox: notifications & bot"), 14, 400, c["muted"]))
    b.append(t(668, 608, tr("Form terisi: struk, AI, suara", "Prefilled form: receipt, AI, voice"), 14, 400, c["muted"]))
    b.append(koko(890, 486, 26, "happy"))
    b.append(arrow(790, 640, 790, 760, c) if False else
             f'<path d="M790,640 V748" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2"/><path d="M784,740 L790,750 L796,740" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2" stroke-linecap="round"/>')
    b.append(glass(560, 760, 460, 130, 26, c) + icon_badge("db", 588, 797, 56, c))
    b.append(t(664, 816, tr("Room di HP — sumber kebenaran", "Room on device — source of truth"), 20, 700, c["ink"]))
    b.append(t(664, 842, tr("Saldo dihitung dari transaksi · soft delete", "Balances derived from transactions · soft delete"), 14, 400, c["muted"]))
    b.append(t(664, 862, tr("Nominal Long rupiah penuh", "Amounts stored as Long whole rupiah"), 14, 400, c["muted"]))
    b.append(f'<path d="M790,890 V990" stroke="{c["ink"]}" stroke-opacity="0.35" stroke-width="2" stroke-dasharray="6 6"/>'
             f'<path d="M784,982 L790,992 L796,982" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2"/><path d="M784,898 L790,888 L796,898" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2"/>')
    b.append(t(806, 945, tr("sinkron push → pull (opsional)", "push → pull sync (optional)"), 14, 600, c["muted"]))
    b.append(glass(560, 1000, 460, 130, 26, c) + icon_badge("cloud", 588, 1037, 56, c))
    b.append(t(664, 1056, tr("Supabase milik pengguna", "The user’s own Supabase"), 20, 700, c["ink"]))
    b.append(t(664, 1082, tr("RLS per pengguna · Edge Functions", "Per-user RLS · Edge Functions"), 14, 400, c["muted"]))
    b.append(t(664, 1102, tr("Kunci Gemini & token bot hanya di secret", "Gemini key & bot token live only in secrets"), 14, 400, c["muted"]))
    b.append(glass(70, 900, 420, 230, 26, c) + icon_badge("lock", 98, 930, 48, c))
    b.append(t(162, 962, tr("Tetap jalan tanpa sinyal", "Works without signal"), 20, 700, c["ink"]))
    for i, line in enumerate([tr("Catat manual & auto-import jalan offline.", "Manual entry & auto-import work offline."), tr("Internet hanya untuk sinkron, AI, dan bot.", "Internet only for sync, AI and the bot."),
                              tr("Biaya operasional: Rp 0 (paket gratis", "Running cost: Rp 0 (Supabase, Gemini"), tr("Supabase, Gemini, Telegram).", "and Telegram free tiers).")]):
        b.append(t(98, 1010 + i * 28, line, 16, 400, c["ink"], op=0.8))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 3. terang & gelap 1200x1200
def light_dark():
    w, h = 1200, 1200
    b = [f'<rect width="{w}" height="{h}" fill="#F2F2F5"/>',
         f'<rect x="{w / 2}" width="{w / 2}" height="{h}" fill="#0A0A0B"/>']
    b.append(t(300, 96, tr("Terang", "Light"), 34, 800, LIGHT["ink"], "middle"))
    b.append(t(300, 130, tr("kaca putih di atas abu berkabut", "white glass over misty grey"), 17, 400, LIGHT["muted"], "middle"))
    b.append(t(900, 96, tr("Gelap", "Dark"), 34, 800, DARK["ink"], "middle"))
    b.append(t(900, 130, tr("kontras dinaikkan, teks ≥ 4,5 : 1", "raised contrast, text ≥ 4.5 : 1"), 17, 400, DARK["muted"], "middle"))
    b.append(phone(300 - 390 * 0.6 + 0, 180, 1.2, screen_home(LIGHT), dark_frame=False))
    b.append(phone(900 - 390 * 0.6, 180, 1.2, screen_home(DARK)))
    return svg(w, h, "".join(b))


# ---------------------------------------------------------------- 4. insight & rencana 1200x1200
def insight_plan():
    w, h = 1200, 1200
    c = LIGHT
    b = [ambient(w, h, c)]
    b.append(t(70, 104, tr("Submenu yang bisa diusap", "Swipeable sub-tabs"), 40, 800, c["ink"], ls=-1))
    b.append(t(72, 142, tr("Penanda kaca bergeser mengikuti jari; skeleton saat data periode dimuat.", "The glass indicator follows your finger; skeletons while a period loads."), 18, 400, c["muted"]))
    b.append(phone(90, 210, 1.08, screen_insight(c), dark_frame=False))
    b.append(phone(640, 210, 1.08, screen_plan(c), dark_frame=False))
    # panah usap
    b.append(f'<g transform="translate(600 1140)"><path d="M-70,0 H70" stroke="{c["ink"]}" stroke-opacity="0.4" stroke-width="2.5" stroke-linecap="round"/>'
             f'<path d="M-60,-8 L-72,0 L-60,8 M60,-8 L72,0 L60,8" fill="none" stroke="{c["ink"]}" stroke-opacity="0.5" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/></g>')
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
        out.append(t(cx + lw / 2, y + 43, labels[i], 14, 700, "#1C1C1E" if sel else "#F5F5F7", "middle"))
        cx -= 6
    out.append(t(x + 26, y + 92, "Pengeluaran hari ini", 16, 400, "#F5F5F7", op=0.65))
    out.append(t(x + 26, y + 132, "Rp 46.000", 36, 700, "#F5F5F7"))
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
    b = [ambient(w, h, c)]
    b.append(t(70, 104, tr("Koko & widget layar utama", "Koko & home-screen widgets"), 40, 800, c["ink"], ls=-1))
    b.append(t(72, 142, tr("Maskot berekspresi sesuai kondisi anggaran; diketuk melompat dan memberi tips.", "The mascot reacts to your budget; tap it and it jumps and shares a tip."), 18, 400, c["muted"]))
    moods = [("happy", tr("Senang", "Happy"), tr("< 75% batas", "< 75% of limit")), ("worried", tr("Cemas", "Worried"), "75–99%"), ("sad", tr("Sedih", "Sad"), tr("lewat batas", "over the limit")),
             ("calm", tr("Tenang", "Calm"), tr("belum ada batas", "no limit set")), ("sleepy", tr("Tidur", "Asleep"), tr("23.00–05.00", "11 pm – 5 am"))]
    for i, (m, nm, cond) in enumerate(moods):
        cx = 150 + i * 225
        b.append(glass(cx - 95, 200, 190, 250, 28, c))
        b.append(koko(cx, 300, 58, m))
        b.append(t(cx, 410, nm, 20, 700, c["ink"], "middle"))
        b.append(t(cx, 434, cond, 14, 400, c["muted"], "middle"))
    # wallpaper + widget + ikon
    b.append(f'<defs><linearGradient id="wall" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#C9D3DD"/><stop offset="1" stop-color="#8A97A6"/></linearGradient></defs>')
    b.append(f'<rect x="70" y="500" width="1060" height="630" rx="36" fill="url(#wall)"/>')
    b.append(t(110, 556, tr("Layar utama", "Home screen"), 16, 600, "#FFFFFF", op=0.9, ls=0.5))
    b.append(widget_card(110, 586, 560, 238, 0))
    b.append(t(110, 866, tr("Widget pengeluaran · ketuk chip untuk ganti periode", "Spending widget · tap a chip to switch period"), 15, 500, "#FFFFFF", op=0.9))
    # widget saldo
    b.append(f'<rect x="710" y="586" width="380" height="238" rx="34" fill="#1C1C1E" filter="url(#shadowDark)"/>')
    b.append(t(736, 630, "Duitku · Total saldo", 15, 400, "#F5F5F7", op=0.65))
    b.append(t(736, 670, "Rp 4.850.000", 30, 700, "#F5F5F7"))
    b.append(t(736, 698, "Pengeluaran bulan ini Rp 2.180.000", 14, 400, "#F5F5F7", op=0.65))
    b.append(f'<rect x="736" y="742" width="116" height="40" rx="20" fill="#F2F2F7"/>' + t(794, 768, "+  Catat", 15, 700, "#1C1C1E", "middle"))
    b.append(f'<rect x="864" y="742" width="128" height="40" rx="20" fill="#FFF" fill-opacity="0.2"/>' + t(928, 768, "Scan struk", 15, 700, "#F5F5F7", "middle"))
    b.append(t(710, 866, tr("Widget saldo & catat cepat", "Balance & quick-add widget"), 15, 500, "#FFFFFF", op=0.9))
    for i, (nm, kind) in enumerate([("Duitku", "icon"), ("", ""), ("", ""), ("", "")]):
        x = 150 + i * 140
        if kind == "icon":
            b.append(app_icon(x, 930, 96) + t(x + 48, 1060, nm, 15, 600, "#FFFFFF", "middle"))
        else:
            b.append(f'<rect x="{x}" y="930" width="96" height="96" rx="28" fill="#FFF" fill-opacity="0.28"/>')
    b.append(t(720, 980, tr("Ikon launcher v4: Koko", "Launcher icon v4: Koko"), 22, 700, "#FFFFFF"))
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
