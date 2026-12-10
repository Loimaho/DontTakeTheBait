"""Презентация курсовой работы Hexlore: тёмный неоновый стиль приложения."""
import math
import os
import subprocess

import imageio_ffmpeg
import qrcode
from PIL import Image, ImageDraw, ImageFilter
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.util import Emu, Inches, Pt

ROOT = r"C:\Users\stas\AndroidStudioProjects\Hexlore"
SHOTS = os.path.join(ROOT, "docs", "shots")
VIDEO = os.environ.get("HEXVIDEO") or os.path.join(ROOT, "docs", "video", "hexlore-demo.mp4")
TMP = os.path.join(ROOT, "docs", "report", "tmp")
OUT = os.path.join(ROOT, "docs", "report", "Презентация Hexlore Цицонь С.В.pptx")
REPO = "https://github.com/Loimaho/Hexlore"
os.makedirs(TMP, exist_ok=True)

NIGHT = (10, 15, 30)
MINT = (61, 245, 182)
CYAN = (56, 189, 248)
VIOLET = (167, 139, 250)
TEXT = (230, 237, 247)
MUTED = (139, 152, 176)
CARD = (20, 28, 48)


def rgb(c): return RGBColor(*c)


# ---------------------------------------------------------------- графика
def hex_points(cx, cy, r):
    return [(cx + r * math.cos(math.radians(60 * k + 30)), cy + r * math.sin(math.radians(60 * k + 30))) for k in range(6)]


def make_background(path, glow=((1550, 200, VIOLET), (300, 950, MINT))):
    W, H = 1920, 1080
    img = Image.new("RGB", (W, H), NIGHT)
    # мягкие цветные пятна
    for x, y, col in glow:
        g = Image.new("RGB", (W, H), (0, 0, 0))
        d = ImageDraw.Draw(g)
        d.ellipse((x - 520, y - 520, x + 520, y + 520), fill=tuple(int(c * 0.22) for c in col))
        g = g.filter(ImageFilter.GaussianBlur(220))
        img = Image.fromarray(__import__("numpy").clip(__import__("numpy").asarray(img, dtype="int16") + __import__("numpy").asarray(g, dtype="int16"), 0, 255).astype("uint8"))
    # сетка шестиугольников
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    r = 46
    dx, dy = r * math.sqrt(3), r * 1.5
    for row in range(-1, int(H / dy) + 2):
        for col in range(-1, int(W / dx) + 2):
            cx = col * dx + (dx / 2 if row % 2 else 0)
            cy = row * dy
            d.polygon(hex_points(cx, cy, r), outline=(120, 160, 220, 16))
    img = Image.alpha_composite(img.convert("RGBA"), layer)
    img.convert("RGB").save(path, quality=92)


def phone(src, path, width=540):
    """Скриншот в «корпусе» с закруглёнными углами и неоновой обводкой."""
    im = Image.open(src).convert("RGB")
    h = int(im.height * width / im.width)
    im = im.resize((width, h), Image.LANCZOS)
    pad = 14
    W, H = width + pad * 2, h + pad * 2
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=58, fill=(8, 11, 22, 255), outline=(61, 245, 182, 150), width=3)
    mask = Image.new("L", (width, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, width - 1, h - 1), radius=46, fill=255)
    out.paste(im, (pad, pad), mask)
    out.save(path)
    return path


def poster():
    p = os.path.join(TMP, "poster.png")
    ff = imageio_ffmpeg.get_ffmpeg_exe()
    subprocess.run([ff, "-y", "-loglevel", "error", "-ss", "40", "-i", VIDEO, "-frames:v", "1", p], check=True)
    framed = os.path.join(TMP, "poster_framed.png")
    phone(p, framed, width=540)
    # кнопка «play» поверх постера
    im = Image.open(framed)
    d = ImageDraw.Draw(im)
    cx, cy, r = im.width // 2, im.height // 2, 70
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(10, 15, 30, 200), outline=MINT + (255,), width=5)
    d.polygon([(cx - 22, cy - 36), (cx - 22, cy + 36), (cx + 40, cy)], fill=MINT + (255,))
    im.save(framed)
    return framed


def qr(path):
    q = qrcode.QRCode(border=1, box_size=12)
    q.add_data(REPO)
    q.make()
    q.make_image(fill_color=NIGHT, back_color=(230, 255, 245)).save(path)
    return path


# ---------------------------------------------------------------- слайды
prs = Presentation()
prs.slide_width, prs.slide_height = Inches(13.333), Inches(7.5)
SW, SH = prs.slide_width, prs.slide_height
BLANK = prs.slide_layouts[6]

BG = os.path.join(TMP, "bg.jpg")
BG2 = os.path.join(TMP, "bg2.jpg")
make_background(BG)
make_background(BG2, glow=((1500, 900, CYAN), (250, 150, VIOLET)))

HEAD = "Bahnschrift"
BODY = "Segoe UI"
MONO = "Consolas"
page = [0]


def new_slide(bg=BG, number=True):
    s = prs.slides.add_slide(BLANK)
    s.shapes.add_picture(bg, 0, 0, SW, SH)
    page[0] += 1
    if number and page[0] > 1:
        text(s, f"HEXLORE // {page[0]:02d}", Inches(11.2), Inches(7.0), Inches(1.9), Inches(0.35), 11, MUTED, font=MONO, align=PP_ALIGN.RIGHT)
    return s


def text(slide, s, x, y, w, h, size, color=TEXT, bold=False, font=BODY, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, spacing=None):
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


def tag(slide, s, x, y):
    text(slide, "// " + s.upper(), x, y, Inches(8), Inches(0.4), 13, MINT, font=MONO)


def title(slide, s, x=Inches(0.75), y=Inches(0.95), w=Inches(11.5), size=38):
    text(slide, s, x, y, w, Inches(0.9), size, TEXT, True, HEAD)


def card(slide, x, y, w, h, border=MINT, fill=CARD, alpha_border=True):
    sh = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, y, w, h)
    sh.adjustments[0] = 0.12
    sh.fill.solid(); sh.fill.fore_color.rgb = rgb(fill)
    sh.line.color.rgb = rgb(tuple(int(c * 0.55 + n * 0.45) for c, n in zip(border, CARD)))
    sh.line.width = Pt(1.25)
    sh.shadow.inherit = False
    return sh


def accent_bar(slide, x, y, w=Inches(0.9), col=MINT):
    b = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, x, y, w, Emu(45000))
    b.fill.solid(); b.fill.fore_color.rgb = rgb(col); b.line.fill.background()


def phones(slide, files, x0, y, h, gap=Inches(0.35), captions=None):
    x = x0
    for i, f in enumerate(files):
        p = phone(os.path.join(SHOTS, f), os.path.join(TMP, "ph_" + f))
        im = Image.open(p)
        w = int(h * im.width / im.height)
        slide.shapes.add_picture(p, x, y, w, h)
        if captions:
            text(slide, captions[i], x - Inches(0.2), y + h + Inches(0.12), w + Inches(0.4), Inches(0.4), 13, MUTED, font=MONO, align=PP_ALIGN.CENTER)
        x += w + gap
    return x


def bullet_list(slide, items, x, y, w, size=18, col=MINT, gap=Inches(0.62)):
    for i, it in enumerate(items):
        yy = y + gap * i
        dot = slide.shapes.add_shape(MSO_SHAPE.HEXAGON, x, yy + Inches(0.08), Inches(0.2), Inches(0.18))
        dot.fill.solid(); dot.fill.fore_color.rgb = rgb(col); dot.line.fill.background()
        text(slide, it, x + Inches(0.38), yy, w - Inches(0.38), gap, size, TEXT)


# ================================================================ 1. Титул
s = new_slide(BG2, number=False)
logo = os.path.join(ROOT, "docs", "logo.png")
s.shapes.add_picture(logo, Inches(0.85), Inches(1.15), Inches(1.6), Inches(1.6))
text(s, "КУРСОВАЯ РАБОТА · РАЗРАБОТКА МОБИЛЬНЫХ ПРИЛОЖЕНИЙ", Inches(0.85), Inches(3.05), Inches(8), Inches(0.4), 14, MINT, font=MONO)
text(s, "Hexlore", Inches(0.8), Inches(3.4), Inches(8), Inches(1.4), 88, TEXT, True, HEAD)
text(s, "Учебная платформа по кибербезопасности для Android", Inches(0.85), Inches(4.75), Inches(7), Inches(0.9), 24, TEXT)
accent_bar(s, Inches(0.85), Inches(5.65), Inches(1.2))
text(s, [[("Выполнил: ", MUTED), ("Цицонь Станислав Владимирович", TEXT, True)],
         [("Преподаватель: ", MUTED), ("Асқар Ә.", TEXT)],
         [("6B06102 Computer Science · Satbayev University · Алматы 2026", MUTED)]],
     Inches(0.85), Inches(5.85), Inches(8), Inches(1.2), 16, spacing=4)
phones(s, ["05_home.png", "06_lesson.png"], Inches(7.5), Inches(0.85), Inches(5.8), gap=Inches(0.3))

# ================================================================ 2. Проблема и цель
s = new_slide()
tag(s, "проблема и цель", Inches(0.75), Inches(0.6))
title(s, "Зачем нужен Hexlore")
card(s, Inches(0.75), Inches(2.05), Inches(5.7), Inches(4.6), border=VIOLET)
text(s, "ПРОБЛЕМА", Inches(1.1), Inches(2.35), Inches(5), Inches(0.4), 14, VIOLET, True, MONO)
bullet_list(s, ["Обычных людей чаще всего взламывают из-за мелочей: один пароль на всё, ссылка из фальшивого письма",
                "Длинные статьи про это мало кто дочитывает"],
            Inches(1.1), Inches(2.9), Inches(5.1), size=17, col=VIOLET, gap=Inches(1.15))
card(s, Inches(6.85), Inches(2.05), Inches(5.75), Inches(4.6))
text(s, "ЦЕЛЬ", Inches(7.2), Inches(2.35), Inches(5), Inches(0.4), 14, MINT, True, MONO)
text(s, "Сделать Android-приложение с короткими уроками и квизами по кибербезопасности, к которому хочется возвращаться каждый день.",
     Inches(7.2), Inches(2.9), Inches(5.1), Inches(2.2), 19, TEXT)
text(s, [[("Аудитория: ", MINT, True), ("в первую очередь студенты, которые начинают изучать ИБ", TEXT)]],
     Inches(7.2), Inches(5.25), Inches(5.1), Inches(1.2), 16)

# ================================================================ 3. Задачи
s = new_slide(BG2)
tag(s, "задачи проекта", Inches(0.75), Inches(0.6))
title(s, "Что нужно было сделать")
tasks = [("01", "Контент", "6 курсов, 23 урока, 94 вопроса с объяснениями"),
         ("02", "Аккаунты", "Регистрация и вход, пароли хешируются PBKDF2 с солью"),
         ("03", "Обучение", "Каталог, поиск, уроки по порядку, квизы, задача дня"),
         ("04", "Геймификация", "XP, уровни-звания, серии дней, 13 достижений, лига"),
         ("05", "Практика", "6 интерактивных криптографических инструментов"),
         ("06", "Публикация", "Иконка, splash, GitHub, README, APK в Releases")]
for i, (n, h, d) in enumerate(tasks):
    cx = Inches(0.75) + (i % 3) * Inches(4.0)
    cy = Inches(2.1) + (i // 3) * Inches(2.35)
    card(s, cx, cy, Inches(3.75), Inches(2.1), border=[MINT, CYAN, VIOLET][i % 3])
    text(s, n, cx + Inches(0.3), cy + Inches(0.25), Inches(1), Inches(0.5), 26, [MINT, CYAN, VIOLET][i % 3], True, HEAD)
    text(s, h, cx + Inches(0.3), cy + Inches(0.8), Inches(3.2), Inches(0.4), 20, TEXT, True, HEAD)
    text(s, d, cx + Inches(0.3), cy + Inches(1.25), Inches(3.25), Inches(0.8), 14.5, MUTED)

# ================================================================ 4. Цифры
s = new_slide()
tag(s, "приложение в цифрах", Inches(0.75), Inches(0.6))
title(s, "Приложение в цифрах")
stats = [("6", "курсов", MINT), ("23", "урока", CYAN), ("94", "вопроса", VIOLET),
         ("13", "достижений", MINT), ("6", "инструментов", CYAN), ("1,7 МБ", "размер APK", VIOLET)]
for i, (v, l, c) in enumerate(stats):
    cx = Inches(0.75) + (i % 2) * Inches(3.05)
    cy = Inches(2.1) + (i // 2) * Inches(1.6)
    card(s, cx, cy, Inches(2.85), Inches(1.4), border=c)
    text(s, v, cx + Inches(0.3), cy + Inches(0.15), Inches(2.4), Inches(0.75), 36, c, True, HEAD)
    text(s, l, cx + Inches(0.3), cy + Inches(0.88), Inches(2.4), Inches(0.4), 15, MUTED, font=MONO)
phones(s, ["09_catalog.png", "10_course.png"], Inches(7.35), Inches(1.75), Inches(4.85), gap=Inches(0.35),
       captions=["каталог", "курс"])

# ================================================================ 5. Обучение
s = new_slide(BG2)
tag(s, "обучение", Inches(0.75), Inches(0.6))
title(s, "Урок → квиз → результат")
phones(s, ["06_lesson.png", "07_quiz.png", "08_result.png"], Inches(0.75), Inches(1.95), Inches(4.65), gap=Inches(0.3),
       captions=["урок", "вопрос", "результат"])
bullet_list(s, ["Теория короткими блоками: код, подсказки, предупреждения",
                "Вопросы и варианты перемешиваются, после ответа видно объяснение",
                "≥ 60% правильных ответов открывает следующий урок",
                "XP только за улучшение результата, «нафармить» нельзя",
                "Закладки и поиск по всем урокам"],
            Inches(8.0), Inches(2.15), Inches(4.85), size=17, gap=Inches(0.95))

# ================================================================ 6. Практика
s = new_slide()
tag(s, "лаборатория", Inches(0.75), Inches(0.6))
title(s, "Практика")
bullet_list(s, ["Анализ пароля: энтропия, время перебора, чек-лист",
                "Генератор паролей на SecureRandom",
                "Шифры Цезаря и Виженера (латиница и кириллица)",
                "Хеши MD5 · SHA-1 · SHA-256 · SHA-512",
                "Кодирование и декодирование Base64",
                "Всё считается на устройстве, без сети"],
            Inches(0.75), Inches(2.15), Inches(5.3), size=17, col=CYAN, gap=Inches(0.8))
phones(s, ["11c_lab_strong.png", "11d_lab_caesar.png", "11e_lab_hash.png"], Inches(6.25), Inches(1.95), Inches(4.5), gap=Inches(0.25),
       captions=["пароль", "шифры", "хеши"])

# ================================================================ 7. Геймификация
s = new_slide(BG2)
tag(s, "геймификация", Inches(0.75), Inches(0.6))
title(s, "Опыт, уровни, достижения")
phones(s, ["12_rating.png", "13_profile.png", "14_achievements.png"], Inches(0.75), Inches(1.95), Inches(4.65), gap=Inches(0.3),
       captions=["рейтинг", "профиль", "достижения"])
card(s, Inches(8.0), Inches(2.0), Inches(4.6), Inches(1.5), border=VIOLET)
text(s, "уровень L открывается на", Inches(8.3), Inches(2.2), Inches(4.2), Inches(0.4), 14, MUTED, font=MONO)
text(s, "50 · L · (L - 1) XP", Inches(8.3), Inches(2.6), Inches(4.2), Inches(0.7), 30, VIOLET, True, HEAD)
bullet_list(s, ["+10 XP за ответ, +20 за квиз без ошибок",
                "Задача дня: +30 XP и серия дней",
                "8 званий: от «Скрипт-кидди» до «Легенды»",
                "13 достижений и лига соперников",
                "График XP за неделю в профиле"],
            Inches(8.0), Inches(3.8), Inches(4.85), size=16, col=VIOLET, gap=Inches(0.6))

# ================================================================ 8. Технологии
s = new_slide()
tag(s, "технологии", Inches(0.75), Inches(0.6))
title(s, "Стек и архитектура")
stack = [("Kotlin 2.4", "язык"), ("Jetpack Compose", "UI, Material 3"), ("Room 2.8", "SQLite, DAO, Flow"),
         ("Navigation Compose", "13 маршрутов"), ("ViewModel + StateFlow", "MVVM"), ("Coroutines", "асинхронность"),
         ("SplashScreen API", "заставка"), ("javax.crypto", "PBKDF2, хеши"), ("R8", "сжатие релиза")]
for i, (n, d) in enumerate(stack):
    cx = Inches(0.75) + (i % 3) * Inches(2.25)
    cy = Inches(2.05) + (i // 3) * Inches(1.5)
    c = [MINT, CYAN, VIOLET][i // 3]
    card(s, cx, cy, Inches(2.1), Inches(1.3), border=c)
    text(s, n, cx + Inches(0.2), cy + Inches(0.22), Inches(1.8), Inches(0.6), 15, TEXT, True, HEAD)
    text(s, d, cx + Inches(0.2), cy + Inches(0.82), Inches(1.8), Inches(0.4), 12, c, font=MONO)
# схема MVVM
layers = [("UI · Compose", "экраны, компоненты, тема", MINT),
          ("ViewModel", "Main · Auth · Quiz", CYAN),
          ("HexRepository", "аккаунты, XP, серии, награды", VIOLET),
          ("Room  ·  Prefs  ·  CourseCatalog", "данные и контент", MUTED)]
for i, (h, d, c) in enumerate(layers):
    y = Inches(2.05) + i * Inches(1.18)
    card(s, Inches(7.85), y, Inches(4.75), Inches(0.9), border=c)
    text(s, h, Inches(8.1), y + Inches(0.12), Inches(4.3), Inches(0.4), 17, TEXT, True, HEAD)
    text(s, d, Inches(8.1), y + Inches(0.5), Inches(4.3), Inches(0.35), 12.5, c, font=MONO)
    if i < 3:
        a = s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW, Inches(10.1), y + Inches(0.92), Inches(0.25), Inches(0.24))
        a.fill.solid(); a.fill.fore_color.rgb = rgb(c); a.line.fill.background()

# ================================================================ 9. Безопасность
s = new_slide(BG2)
tag(s, "безопасность", Inches(0.75), Inches(0.6))
title(s, "Как хранятся пароли")
code = ["PBKDF2WithHmacSHA256", "iterations = 120 000", "salt = SecureRandom(16 bytes)", "compare = MessageDigest.isEqual()"]
card(s, Inches(0.75), Inches(2.05), Inches(6.0), Inches(3.2), border=MINT, fill=(9, 13, 26))
text(s, "$ cat PasswordHasher.kt", Inches(1.05), Inches(2.3), Inches(5.5), Inches(0.4), 14, MUTED, font=MONO)
text(s, [[(">  ", MINT), (c, TEXT)] for c in code], Inches(1.05), Inches(2.85), Inches(5.5), Inches(2.2), 18, font=MONO, spacing=8)
bullet_list(s, ["Пароли не хранятся в открытом виде, только медленный хеш, у каждого пароля своя соль",
                "Сравнение за постоянное время защищает от атак по времени",
                "Данные остаются на устройстве: нет сервера и сторонних SDK",
                "Проверка логина и длины пароля, удаление аккаунта со всеми данными"],
            Inches(7.25), Inches(2.1), Inches(5.4), size=17, gap=Inches(1.05))

# ================================================================ 10. Демо (видео)
s = new_slide()
tag(s, "демонстрация", Inches(0.75), Inches(0.6))
title(s, "Запись работы приложения")
pst = poster()
vh = Inches(5.2)
im = Image.open(pst)
vw = int(vh * im.width / im.height)
mov = s.shapes.add_movie(VIDEO, Inches(9.0), Inches(1.75), vw, vh, poster_frame_image=pst, mime_type="video/mp4")
text(s, "Сценарий записи (6:53, обычная скорость):", Inches(0.75), Inches(2.05), Inches(7), Inches(0.5), 18, MINT, True)
bullet_list(s, ["Заставка и онбординг",
                "Регистрация нового пользователя",
                "Каталог → курс → урок → квиз",
                "Результат: XP, новый уровень, достижения",
                "Задача дня и лаборатория",
                "Рейтинг, профиль, настройки, «О приложении»"],
            Inches(0.75), Inches(2.7), Inches(7.2), size=17, col=CYAN, gap=Inches(0.62))
text(s, "Нажмите на видео, чтобы воспроизвести. Файл также опубликован в релизе на GitHub.",
     Inches(0.75), Inches(6.55), Inches(7.5), Inches(0.4), 13, MUTED)

# ================================================================ 11. Результаты
s = new_slide(BG2)
tag(s, "результаты", Inches(0.75), Inches(0.6))
title(s, "Что получилось")
done = ["Рабочее приложение: 20+ экранов, тёмная и светлая темы",
        "Своё имя пакета com.tsitson.hexlore, иконка, splash-заставка",
        "Раздел «О приложении» с автором, преподавателем и ссылкой на GitHub",
        "Отдельный репозиторий GitHub с README и скриншотами",
        "Подписанный release APK v1.0.0 во вкладке Releases",
        "Приложение проверено на эмуляторе в debug- и release-сборке"]
for i, d in enumerate(done):
    y = Inches(2.05) + i * Inches(0.75)
    ck = s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.75), y, Inches(0.42), Inches(0.42))
    ck.fill.solid(); ck.fill.fore_color.rgb = rgb(MINT); ck.line.fill.background()
    text(s, "✓", Inches(0.75), y - Inches(0.02), Inches(0.42), Inches(0.42), 18, NIGHT, True, BODY, align=PP_ALIGN.CENTER, anchor=MSO_ANCHOR.MIDDLE)
    text(s, d, Inches(1.4), y + Inches(0.02), Inches(6.8), Inches(0.5), 17.5, TEXT)
card(s, Inches(8.85), Inches(1.95), Inches(3.75), Inches(4.75))
s.shapes.add_picture(qr(os.path.join(TMP, "qr.png")), Inches(9.35), Inches(2.3), Inches(2.75), Inches(2.75))
text(s, "github.com/Loimaho/Hexlore", Inches(8.95), Inches(5.3), Inches(3.55), Inches(0.4), 14, MINT, True, MONO, align=PP_ALIGN.CENTER)
text(s, "код · README · APK", Inches(8.95), Inches(5.75), Inches(3.55), Inches(0.4), 13, MUTED, font=MONO, align=PP_ALIGN.CENTER)

# ================================================================ 12. Спасибо
s = new_slide(BG2, number=False)
s.shapes.add_picture(logo, Inches(5.92), Inches(1.2), Inches(1.5), Inches(1.5))
text(s, "Спасибо за внимание!", Inches(1), Inches(3.0), Inches(11.33), Inches(1.1), 54, TEXT, True, HEAD, align=PP_ALIGN.CENTER)
text(s, "Готов ответить на вопросы", Inches(1), Inches(4.15), Inches(11.33), Inches(0.6), 20, MINT, align=PP_ALIGN.CENTER)
text(s, "Цицонь Станислав Владимирович · " + REPO, Inches(1), Inches(5.6), Inches(11.33), Inches(0.5), 15, MUTED, font=MONO, align=PP_ALIGN.CENTER)

prs.core_properties.author = "Цицонь Станислав Владимирович"
prs.core_properties.title = "Hexlore. Курсовая работа"
prs.save(OUT)
print("saved", OUT, "slides", page[0])
