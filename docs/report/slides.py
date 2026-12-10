"""Презентация курсовой работы «Не ведись»: ночной город, бумага и штампы, как в самой игре."""
import os
import random

import qrcode
from PIL import Image, ImageDraw
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.util import Emu, Inches, Pt

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SHOTS = os.path.join(ROOT, "docs", "screenshots")
TMP = os.path.join(ROOT, "docs", "report", "tmp")
OUT = os.path.join(ROOT, "docs", "report", "Презентация Не ведись Цицонь С.В.pptx")
REPO = "https://github.com/Loimaho/DontTakeTheBait"
os.makedirs(TMP, exist_ok=True)

NIGHT = (18, 20, 27)
NIGHT2 = (35, 40, 56)
CREAM = (239, 230, 210)
NEON = (232, 80, 58)
LAMP = (227, 169, 71)
TEAL = (63, 170, 160)
MUTED = (150, 146, 136)
CARD = (27, 30, 40)


def rgb(c): return RGBColor(*c)


# ---------------------------------------------------------------- графика
def make_background(path, seed, skyline=True, lamp=(1500, 160)):
    """Ночное небо, свет фонаря, дождь и, если нужно, силуэт города внизу."""
    W, H = 1920, 1080
    img = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        d.line([(0, y), (W, y)], fill=tuple(int(a + (b - a) * t) for a, b in zip(NIGHT, NIGHT2)))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    g = ImageDraw.Draw(glow)
    for r in range(520, 0, -8):
        g.ellipse([lamp[0] - r, lamp[1] - r, lamp[0] + r, lamp[1] + r], fill=LAMP + (int(60 * (1 - r / 520) ** 2),))
    img.paste(glow, (0, 0), glow)
    d = ImageDraw.Draw(img)
    rnd = random.Random(seed)
    if skyline:
        x = -10
        while x < W:
            w = rnd.randint(70, 170)
            h = rnd.randint(60, 150)
            top = H - h
            d.rectangle([x, top, x + w, H], fill=(11, 12, 17))
            for wx in range(x + 10, x + w - 14, 24):
                for wy in range(top + 14, H - 10, 28):
                    if rnd.random() < 0.18:
                        d.rectangle([wx, wy, wx + 9, wy + 12], fill=(190, 145, 70))
            x += w + 4
    rain = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rain)
    for _ in range(220):
        px, py = rnd.randint(0, W), rnd.randint(0, H)
        rd.line([px, py, px + 7, py + 28], fill=(255, 255, 255, 26), width=2)
    img.paste(rain, (0, 0), rain)
    img.save(path, quality=92)


def phone(src, path, width=540):
    """Скриншот в корпусе с закруглёнными углами."""
    im = Image.open(src).convert("RGB")
    h = int(im.height * width / im.width)
    im = im.resize((width, h), Image.LANCZOS)
    pad = 12
    W, H = width + pad * 2, h + pad * 2
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=56, fill=(8, 9, 13, 255), outline=(70, 72, 82, 255), width=3)
    mask = Image.new("L", (width, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, width - 1, h - 1), radius=44, fill=255)
    out.paste(im, (pad, pad), mask)
    out.save(path)
    return path


def qr(path):
    q = qrcode.QRCode(border=1, box_size=12)
    q.add_data(REPO)
    q.make()
    q.make_image(fill_color=NIGHT, back_color=CREAM).save(path)
    return path


# ---------------------------------------------------------------- слайды
prs = Presentation()
prs.slide_width, prs.slide_height = Inches(13.333), Inches(7.5)
SW, SH = prs.slide_width, prs.slide_height
BLANK = prs.slide_layouts[6]

BG = os.path.join(TMP, "bg.jpg")
BG2 = os.path.join(TMP, "bg2.jpg")
BG_CITY = os.path.join(TMP, "bg_city.jpg")
make_background(BG, 3, skyline=False)
make_background(BG2, 5, skyline=False, lamp=(260, 900))
make_background(BG_CITY, 7, skyline=True)

HEAD = "Georgia"
BODY = "Segoe UI"
MONO = "Consolas"
page = [0]


def text(slide, s, x, y, w, h, size, color=CREAM, bold=False, font=BODY, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, spacing=None):
    tb = slide.shapes.add_textbox(x, y, w, h)
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    tf.vertical_anchor = anchor
    lines = s if isinstance(s, list) else [s]
    for i, line in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        if spacing: p.space_after = Pt(spacing)
        runs = line if isinstance(line, list) else [(line, color, bold)]
        for chunk in runs:
            t, c, b = (chunk + (bold,))[:3] if len(chunk) == 2 else chunk
            r = p.add_run()
            r.text = t
            r.font.size = Pt(size); r.font.color.rgb = rgb(c); r.font.bold = b; r.font.name = font
    return tb


def new_slide(bg=BG, number=True):
    s = prs.slides.add_slide(BLANK)
    s.shapes.add_picture(bg, 0, 0, SW, SH)
    page[0] += 1
    if number:
        text(s, f"ДЕЛО № 0417 · {page[0]:02d}", Inches(10.4), Inches(7.0), Inches(2.6), Inches(0.35), 11, MUTED, font=MONO, align=PP_ALIGN.RIGHT)
    return s


def tag(slide, s, x=Inches(0.75), y=Inches(0.6)):
    text(slide, s.upper(), x, y, Inches(9), Inches(0.4), 13, NEON, font=MONO)


def title(slide, s, x=Inches(0.75), y=Inches(0.95), w=Inches(11.5), size=38):
    text(slide, s, x, y, w, Inches(0.9), size, CREAM, False, HEAD)


def card(slide, x, y, w, h, border=MUTED, fill=CARD):
    sh = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, y, w, h)
    sh.adjustments[0] = 0.1
    sh.fill.solid(); sh.fill.fore_color.rgb = rgb(fill)
    sh.line.color.rgb = rgb(tuple(int(c * 0.5 + n * 0.5) for c, n in zip(border, CARD)))
    sh.line.width = Pt(1.25)
    sh.shadow.inherit = False
    return sh


def stamp(slide, s, x, y, col=NEON, w=Inches(2.6), rot=-8):
    sh = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, y, w, Inches(0.62))
    sh.adjustments[0] = 0.15
    sh.fill.background()
    sh.line.color.rgb = rgb(col); sh.line.width = Pt(3)
    sh.rotation = rot
    tf = sh.text_frame
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    tf.vertical_anchor = MSO_ANCHOR.MIDDLE
    p = tf.paragraphs[0]; p.alignment = PP_ALIGN.CENTER
    r = p.add_run(); r.text = s.upper()
    r.font.size = Pt(20); r.font.bold = True; r.font.color.rgb = rgb(col); r.font.name = BODY


def phones(slide, files, x0, y, h, gap=Inches(0.35), captions=None):
    x = x0
    for i, f in enumerate(files):
        p = phone(os.path.join(SHOTS, f), os.path.join(TMP, "ph_" + f))
        im = Image.open(p)
        w = int(h * im.width / im.height)
        slide.shapes.add_picture(p, x, y, w, h)
        if captions:
            text(slide, captions[i], x - Inches(0.2), y + h + Inches(0.1), w + Inches(0.4), Inches(0.4), 13, MUTED, font=MONO, align=PP_ALIGN.CENTER)
        x += w + gap
    return x


def bullet_list(slide, items, x, y, w, size=18, col=NEON, gap=Inches(0.62)):
    for i, it in enumerate(items):
        yy = y + gap * i
        dot = slide.shapes.add_shape(MSO_SHAPE.HEXAGON, x, yy + Inches(0.08), Inches(0.2), Inches(0.18))
        dot.fill.solid(); dot.fill.fore_color.rgb = rgb(col); dot.line.fill.background()
        text(slide, it, x + Inches(0.38), yy, w - Inches(0.38), gap, size, CREAM)


# ================================================================ 1. Титул
s = new_slide(BG_CITY, number=False)
text(s, "КУРСОВАЯ РАБОТА · РАЗРАБОТКА МОБИЛЬНЫХ ПРИЛОЖЕНИЙ", Inches(0.85), Inches(1.0), Inches(8), Inches(0.4), 14, NEON, font=MONO)
text(s, "Не ведись", Inches(0.8), Inches(1.45), Inches(7.5), Inches(1.5), 80, CREAM, False, HEAD)
text(s, "Android-игра, в которой учатся распознавать мошенников", Inches(0.85), Inches(2.95), Inches(6.6), Inches(1.0), 24, CREAM)
text(s, [[("Выполнил: ", MUTED), ("Цицонь Станислав Владимирович", CREAM, True)],
         [("Преподаватель: ", MUTED), ("Асқар Ә.", CREAM)],
         [("6B06102 Computer Science · Satbayev University · Алматы 2026", MUTED)]],
     Inches(0.85), Inches(4.3), Inches(6.8), Inches(1.2), 16, spacing=4)
phones(s, ["desk.png", "shift.png"], Inches(7.7), Inches(0.6), Inches(5.6), gap=Inches(0.3))

# ================================================================ 2. Проблема и идея
s = new_slide()
tag(s, "проблема и идея")
title(s, "Правило знают все. Ведутся всё равно")
card(s, Inches(0.75), Inches(2.05), Inches(5.7), Inches(4.6), border=NEON)
text(s, "ПРОБЛЕМА", Inches(1.1), Inches(2.35), Inches(5), Inches(0.4), 14, NEON, True, MONO)
bullet_list(s, ["Про «не сообщайте код из СМС» слышал каждый, но коды продолжают отдавать",
                "Когда звонят и торопят, правило из памяти не всплывает",
                "Чаще всего страдают пожилые родственники"],
            Inches(1.1), Inches(2.9), Inches(5.1), size=17, gap=Inches(1.12))
card(s, Inches(6.85), Inches(2.05), Inches(5.75), Inches(4.6), border=TEAL)
text(s, "ИДЕЯ", Inches(7.2), Inches(2.35), Inches(5), Inches(0.4), 14, TEAL, True, MONO)
text(s, "Не учебник, а игра. Если ты уже видел приём, то узнаешь его и под давлением.",
     Inches(7.2), Inches(2.9), Inches(5.1), Inches(1.6), 20, CREAM)
text(s, [[("Игрок: ", LAMP, True), ("детектив отдела по борьбе с мошенничеством в вымышленном городе Бэйпорт", CREAM)],
         [("Схемы: ", LAMP, True), ("настоящие", CREAM)],
         [("Советы: ", LAMP, True), ("для Казахстана, с номерами 102 и 1414", CREAM)]],
     Inches(7.2), Inches(4.55), Inches(5.1), Inches(2.0), 16, spacing=8)

# ================================================================ 3. Смена
s = new_slide(BG2)
tag(s, "главная механика")
title(s, "Смена: найди, что не так, и поставь штамп")
phones(s, ["shift.png", "registry.png"], Inches(0.75), Inches(1.95), Inches(4.75), gap=Inches(0.3),
       captions=["документ", "справка отдела"])
bullet_list(s, ["Каждый день: 3 документа, переписка и 2 вопроса",
                "Нажимаешь на подозрительные места: адрес, отправителя, срочность, просьбу о коде",
                "Сверяешься со справкой: как на самом деле пишут банк, мэрия и почта",
                "11 из 30 документов честные, подозревать всё подряд не выйдет",
                "СМС, чаты, письма, сайты, посты и QR-коды"],
            Inches(6.3), Inches(2.1), Inches(6.5), size=17, gap=Inches(0.92))
stamp(s, "Мошенники", Inches(9.9), Inches(6.2))

# ================================================================ 3б. Сюжет
s = new_slide(BG_CITY)
tag(s, "сюжет")
title(s, "Десять дней, и ни одного повтора")
phones(s, ["briefing.png", "report.png"], Inches(0.75), Inches(1.95), Inches(4.75), gap=Inches(0.3),
       captions=["вводная капитана", "вечерняя газета"])
days = ["Первая ночь", "Посылки, которых никто не ждал", "Новый номер", "Сорок голосов, одно имя", "Бабушка Роуз",
        "Барахолка", "Федеральное бюро", "Зеркало", "Тайлер и его ученики", "Призрак"]
for i, d in enumerate(days):
    cx = Inches(6.3) + (i // 5) * Inches(3.45)
    cy = Inches(2.0) + (i % 5) * Inches(0.5)
    text(s, [[(f"{i + 1:02d}  ", NEON), (d, CREAM)]], cx, cy, Inches(3.45), Inches(0.45), 13.5, font=BODY)
bullet_list(s, ["Утром вводная капитана Рейес, у каждого дня своя схема",
                "Документы и переписки дня больше не повторяются",
                "Вечером газета с заголовком по итогам смены",
                "После десятого дня свободные смены из архива"],
            Inches(6.3), Inches(4.75), Inches(6.5), size=15, col=LAMP, gap=Inches(0.48))

# ================================================================ 4. ИИ
s = new_slide()
tag(s, "переписки")
title(s, "Собеседник отвечает на любые слова")
phones(s, ["chat.png"], Inches(0.75), Inches(1.95), Inches(4.75))
bullet_list(s, ["10 собеседников: 7 мошенников и 3 честных (курьер, банк, мама)",
                "Честных надо проверить, а не отшить вслепую",
                "«Спаси родных»: мошенник уговаривает бабушку, игрок ей подсказывает",
                "Нет сети или ИИ ответил криво: разговор идёт по сценарию"],
            Inches(3.75), Inches(2.1), Inches(4.6), size=16, col=TEAL, gap=Inches(1.08))
card(s, Inches(8.7), Inches(2.05), Inches(3.9), Inches(4.4), border=TEAL, fill=(12, 14, 20))
text(s, "ответ модели", Inches(9.0), Inches(2.3), Inches(3.4), Inches(0.4), 13, MUTED, font=MONO)
text(s, ['{', '  "scammer": "...",', '  "ally": "...",', '  "tactic": "URGENCY",', '  "trust": 70,', '  "status": "ongoing"', '}'],
     Inches(9.0), Inches(2.8), Inches(3.5), Inches(3.4), 15, CREAM, font=MONO, spacing=4)
text(s, "Firebase AI Logic · gemini-3.5-flash-lite", Inches(8.7), Inches(6.6), Inches(3.9), Inches(0.4), 12, TEAL, font=MONO, align=PP_ALIGN.CENTER)

# ================================================================ 5. Сюжет и аркада
s = new_slide(BG_CITY)
tag(s, "сюжет и аркада")
title(s, "Дело «Призрак» и «Ночной завал»")
phones(s, ["case.png", "rush.png"], Inches(0.75), Inches(1.95), Inches(4.6), gap=Inches(0.3),
       captions=["доска улик", "аркада"])
bullet_list(s, ["За всеми схемами стоит один организатор",
                "8 улик спрятаны в документах и переписках, на доске их связывают нити",
                "3 подозреваемых: дроп и «агент Миллер» кажутся виноватыми, но деньги уходят не им",
                "«Ночной завал»: смахиваешь документы на время, три ошибки и конец"],
            Inches(6.2), Inches(2.1), Inches(6.6), size=17, col=LAMP, gap=Inches(0.95))

# ================================================================ 6. Для жизни
s = new_slide()
tag(s, "для реальной жизни")
title(s, "Что пригодится вне игры")
phones(s, ["help.png", "family.png", "checker.png"], Inches(0.75), Inches(1.95), Inches(4.6), gap=Inches(0.3),
       captions=["меня обманули", "кодовое слово", "проверка"])
bullet_list(s, ["«Меня обманули»: первые 15 минут, кнопки 102 и 1414",
                "Кодовое слово для семьи против «мама, я попал в беду»",
                "Проверка сообщения через «Поделиться», подсветка kaspi-bonus.top",
                "Ярлыки на иконке и напоминание в 19:00 через WorkManager"],
            Inches(8.1), Inches(2.1), Inches(4.75), size=16, col=TEAL, gap=Inches(1.05))

# ================================================================ 7. Прогресс
s = new_slide(BG2)
tag(s, "прогресс")
title(s, "Звания, повторения, отметки")
phones(s, ["profile.png", "rating.png"], Inches(0.75), Inches(1.95), Inches(4.6), gap=Inches(0.3),
       captions=["профиль", "рейтинг"])
card(s, Inches(6.3), Inches(2.0), Inches(6.3), Inches(1.45), border=LAMP)
text(s, "звание L начинается с", Inches(6.6), Inches(2.2), Inches(5.8), Inches(0.4), 14, MUTED, font=MONO)
text(s, "50 · L · (L - 1) очков", Inches(6.6), Inches(2.6), Inches(5.8), Inches(0.7), 28, LAMP, False, HEAD)
bullet_list(s, ["8 званий: от стажёра до «Легенды Бэйпорта»",
                "Ошибки возвращаются через 1, 3, 7, 16 и 35 дней (Лейтнер)",
                "Серия дней с заморозками, 19 отметок в паспорте",
                "Отчёт смены в виде чека, им можно поделиться"],
            Inches(6.3), Inches(3.8), Inches(6.4), size=17, col=LAMP, gap=Inches(0.72))

# ================================================================ 8. Технологии
s = new_slide()
tag(s, "технологии")
title(s, "Стек и архитектура")
stack = [("Kotlin 2.4", "язык"), ("Compose", "Material 3"), ("Room 2.8", "SQLite"),
         ("Navigation", "экраны"), ("StateFlow", "MVVM"), ("Coroutines", "база и сеть"),
         ("Firebase AI", "Gemini"), ("WorkManager", "напоминание"), ("R8", "сжатие релиза")]
for i, (n, d) in enumerate(stack):
    cx = Inches(0.75) + (i % 3) * Inches(2.25)
    cy = Inches(2.05) + (i // 3) * Inches(1.5)
    c = [NEON, LAMP, TEAL][i // 3]
    card(s, cx, cy, Inches(2.1), Inches(1.3), border=c)
    text(s, n, cx + Inches(0.2), cy + Inches(0.22), Inches(1.8), Inches(0.6), 15, CREAM, True, BODY)
    text(s, d, cx + Inches(0.2), cy + Inches(0.82), Inches(1.8), Inches(0.4), 12, c, font=MONO)
layers = [("Экраны · Compose", "стол, смена, переписки, доска", NEON),
          ("ViewModel", "состояние экранов", LAMP),
          ("BaitRepository", "аккаунты, смены, очки, серии", TEAL),
          ("Room · Prefs · контент · Gemini", "данные, сценарии, ИИ", MUTED)]
for i, (h, d, c) in enumerate(layers):
    y = Inches(2.05) + i * Inches(1.18)
    card(s, Inches(7.85), y, Inches(4.75), Inches(0.9), border=c)
    text(s, h, Inches(8.1), y + Inches(0.12), Inches(4.3), Inches(0.4), 17, CREAM, True, BODY)
    text(s, d, Inches(8.1), y + Inches(0.5), Inches(4.3), Inches(0.35), 12.5, c, font=MONO)
    if i < 3:
        a = s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW, Inches(10.1), y + Inches(0.92), Inches(0.25), Inches(0.24))
        a.fill.solid(); a.fill.fore_color.rgb = rgb(c); a.line.fill.background()

# ================================================================ 9. Безопасность
s = new_slide(BG2)
tag(s, "данные и безопасность")
title(s, "Что где хранится")
code = ["PBKDF2WithHmacSHA256", "iterations = 120 000", "salt = SecureRandom(16 bytes)", "compare = MessageDigest.isEqual()"]
card(s, Inches(0.75), Inches(2.05), Inches(6.0), Inches(3.2), border=NEON, fill=(12, 14, 20))
text(s, "PasswordHasher.kt", Inches(1.05), Inches(2.3), Inches(5.5), Inches(0.4), 14, MUTED, font=MONO)
text(s, [[(">  ", NEON), (c, CREAM)] for c in code], Inches(1.05), Inches(2.85), Inches(5.5), Inches(2.2), 18, font=MONO, spacing=8)
bullet_list(s, ["Пароль не хранится, только медленный хеш со своей солью",
                "Аккаунты и прогресс лежат на телефоне в Room",
                "В сеть уходят только реплики переписки, и только если ИИ включён",
                "Ключи Firebase и ключ подписи не попадают в git"],
            Inches(7.25), Inches(2.1), Inches(5.4), size=17, gap=Inches(1.05))

# ================================================================ 9б. Видео
s = new_slide(BG2)
tag(s, "демонстрация")
title(s, "Первый день целиком, без монтажа")
VIDEO = os.path.join(ROOT, "docs", "video", "Демо Не ведись.mp4")
POSTER = os.path.join(ROOT, "docs", "video", "poster.png")
vh = Inches(5.0); vw = int(vh * 540 / 1200)
frame = s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.75) - Inches(0.08), Inches(1.9) - Inches(0.08), vw + Inches(0.16), vh + Inches(0.16))
frame.adjustments[0] = 0.06; frame.fill.solid(); frame.fill.fore_color.rgb = rgb((8, 9, 13)); frame.line.color.rgb = rgb(MUTED)
s.shapes.add_movie(VIDEO, Inches(0.75), Inches(1.9), vw, vh, poster_frame_image=POSTER, mime_type="video/mp4")
steps = [("0:00", "Стол и день 1 «Первая ночь»"), ("0:10", "Вводная капитана Рейес"),
         ("0:15", "Документ: флажки и штамп «Мошенники»"), ("0:25", "Вопрос из справочника и честное СМС"),
         ("0:45", "Переписка с ИИ: игрок пишет своими словами"), ("1:35", "«Не повёлся» и улика на доску"),
         ("2:00", "«Вестник Бэйпорта» и повышение"), ("2:25", "Кодовое слово и памятка «Меня обманули»")]
for i, (t, d) in enumerate(steps):
    y = Inches(2.0) + i * Inches(0.6)
    text(s, [[(t + "   ", NEON), (d, CREAM)]], Inches(3.6), y, Inches(5.6), Inches(0.5), 16, font=BODY)
card(s, Inches(9.4), Inches(2.0), Inches(3.2), Inches(2.6), border=TEAL)
text(s, "ЗАПИСЬ", Inches(9.7), Inches(2.25), Inches(2.8), Inches(0.4), 13, TEAL, True, MONO)
text(s, "Эмулятор Pixel 7, Android 17, ИИ включён. Ответы мошенника настоящие, от Gemini.",
     Inches(9.7), Inches(2.7), Inches(2.7), Inches(1.8), 14.5, CREAM)
text(s, "видео лежит и в Releases", Inches(9.4), Inches(4.85), Inches(3.2), Inches(0.4), 12, MUTED, font=MONO, align=PP_ALIGN.CENTER)

# ================================================================ 10. Итоги
s = new_slide(BG_CITY)
tag(s, "итоги")
title(s, "Что получилось")
done = ["Сюжет из 10 дней, 30 документов, 10 переписок с ИИ",
        "Памятка, проверка сообщений, кодовое слово, ярлыки",
        "Своя иконка, заставка, светлая и тёмная тема",
        "Раздел «О приложении» с автором и ссылкой на GitHub",
        "Репозиторий с README и скриншотами",
        "Подписанный APK и видео во вкладке Releases"]
for i, d in enumerate(done):
    y = Inches(2.05) + i * Inches(0.66)
    ck = s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.75), y, Inches(0.42), Inches(0.42))
    ck.fill.solid(); ck.fill.fore_color.rgb = rgb(TEAL); ck.line.fill.background()
    text(s, "✓", Inches(0.75), y - Inches(0.02), Inches(0.42), Inches(0.42), 18, NIGHT, True, "Segoe UI Symbol", align=PP_ALIGN.CENTER, anchor=MSO_ANCHOR.MIDDLE)
    text(s, d, Inches(1.4), y + Inches(0.02), Inches(6.8), Inches(0.5), 17.5, CREAM)
card(s, Inches(8.85), Inches(1.75), Inches(3.75), Inches(4.4))
s.shapes.add_picture(qr(os.path.join(TMP, "qr.png")), Inches(9.35), Inches(2.05), Inches(2.75), Inches(2.75))
text(s, "github.com/Loimaho/DontTakeTheBait", Inches(8.95), Inches(5.0), Inches(3.55), Inches(0.4), 12.5, LAMP, True, MONO, align=PP_ALIGN.CENTER)
text(s, "код · README · APK", Inches(8.95), Inches(5.45), Inches(3.55), Inches(0.4), 13, MUTED, font=MONO, align=PP_ALIGN.CENTER)

# ================================================================ 11. Спасибо
s = new_slide(BG_CITY, number=False)
text(s, "ДЕЛО № 0417 · ЗАКРЫТО", Inches(1), Inches(1.9), Inches(11.33), Inches(0.5), 16, NEON, font=MONO, align=PP_ALIGN.CENTER)
text(s, "Спасибо за внимание!", Inches(1), Inches(2.5), Inches(11.33), Inches(1.1), 54, CREAM, False, HEAD, align=PP_ALIGN.CENTER)
text(s, "Готов ответить на вопросы", Inches(1), Inches(3.75), Inches(11.33), Inches(0.6), 20, LAMP, align=PP_ALIGN.CENTER)
text(s, "Цицонь Станислав Владимирович · " + REPO, Inches(1), Inches(4.6), Inches(11.33), Inches(0.5), 15, MUTED, font=MONO, align=PP_ALIGN.CENTER)

prs.core_properties.author = "Цицонь Станислав Владимирович"
prs.core_properties.title = "Не ведись. Курсовая работа"
prs.save(OUT)
print("saved", OUT, "slides", page[0])
