"""Генерация отчёта по курсовой работе (Hexlore) на основе оформления лабораторной работы (Satbayev University)."""
import copy
import os
import re
from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

TEMPLATE = r"C:\Users\stas\Downloads\ЛАБО5.docx"
ROOT = r"C:\Users\stas\AndroidStudioProjects\Hexlore"
SHOTS = os.path.join(ROOT, "docs", "shots")
OUT = os.path.join(ROOT, "docs", "report", "Отчёт Hexlore Цицонь С.В.docx")
SRC = os.path.join(ROOT, "app", "src", "main", "java", "com", "tsitson", "hexlore")
REPO = "https://github.com/Loimaho/Hexlore"

doc = Document(TEMPLATE)
body = doc.element.body
children = list(body.iterchildren())

# ---------- титульный лист: правим шаблон ----------
paras = doc.paragraphs


def set_text(p, text, size=None, bold=None):
    for r in p.runs[1:]:
        r._element.getparent().remove(r._element)
    if not p.runs:
        p.add_run("")
    p.runs[0].text = text
    if size: p.runs[0].font.size = Pt(size)
    if bold is not None: p.runs[0].bold = bold


set_text(paras[5], "КУРСОВАЯ РАБОТА", 26, True)
set_text(paras[6], "По дисциплине «Разработка мобильных приложений»")
set_text(paras[7], "На тему «Разработка мобильного приложения Hexlore для изучения кибербезопасности»")
# удалить «Инструмент измерения…» и таблицу оценивания (элементы 8 и 9)
body.remove(children[8])
body.remove(children[9])
# всё после блока ФИО (элемент 15 - пустой абзац с разрывом страницы) удаляем
sectPr = children[-1]
for el in children[16:-1]:
    body.remove(el)
# место и год внизу титульного листа: вставляем перед абзацем с разрывом страницы
last_title = children[15]
city = OxmlElement("w:p")
last_title.addprevious(city)
from docx.text.paragraph import Paragraph
cp = Paragraph(city, doc)
cp.paragraph_format.space_before = Pt(150)
cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
cp.add_run("Алматы 2026")

# ---------- вспомогательные функции ----------
fig_no = [0]
tab_no = [0]
lst_no = [0]


def para(text="", bold=False, align="both", indent=True, keep=False, size=None, italic=False, space_after=0):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    if indent: pf.first_line_indent = Cm(1.25)
    if align == "both": p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    elif align == "center": p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    elif align == "left": p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    if keep: pf.keep_with_next = True
    pf.space_after = Pt(space_after)
    if text:
        # **жирный** фрагмент внутри текста
        parts = re.split(r"(\*\*[^*]+\*\*)", text)
        for part in parts:
            if part.startswith("**"):
                r = p.add_run(part[2:-2]); r.bold = True
            else:
                r = p.add_run(part); r.bold = bold
            r.italic = italic
            if size: r.font.size = Pt(size)
    return p


def page_break():
    p = doc.add_paragraph(); p.add_run().add_break(WD_BREAK.PAGE)


def heading(text, level=1):
    """Заголовок раздела: уровень 1 - прописными по центру с новой страницы для структурных частей."""
    p = doc.add_paragraph()
    p.style = doc.styles["Heading 1" if level == 1 else "Heading 2"]
    pf = p.paragraph_format
    pf.keep_with_next = True
    pf.space_before = Pt(12 if level == 1 else 8)
    pf.space_after = Pt(8 if level == 1 else 4)
    if level == 1:
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER if not re.match(r"^\d", text) else WD_ALIGN_PARAGRAPH.LEFT
        if re.match(r"^\d", text): pf.first_line_indent = Cm(1.25)
    else:
        pf.first_line_indent = Cm(1.25)
    r = p.add_run(text)
    r.bold = True
    r.font.size = Pt(14)
    r.font.name = "Times New Roman"
    r.font.color.rgb = RGBColor(0, 0, 0)
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Times New Roman")
    return p


def bullets(items):
    for it in items:
        p = para("- " + it)
        p.paragraph_format.first_line_indent = Cm(1.25)


def caption_table(text):
    tab_no[0] += 1
    p = para(f"Таблица {tab_no[0]} - {text}", indent=False, align="left", keep=True)
    return tab_no[0]


def set_cell_borders(table):
    tbl = table._tbl
    tblPr = tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for b in ("top", "left", "bottom", "right", "insideH", "insideV"):
        e = OxmlElement(f"w:{b}")
        e.set(qn("w:val"), "single"); e.set(qn("w:sz"), "4"); e.set(qn("w:space"), "0"); e.set(qn("w:color"), "000000")
        borders.append(e)
    tblPr.append(borders)


def table(headers, rows, widths):
    t = doc.add_table(rows=1 + len(rows), cols=len(headers))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_cell_borders(t)
    for i, h in enumerate(headers):
        c = t.rows[0].cells[i]
        c.text = ""
        r = c.paragraphs[0].add_run(h); r.bold = True; r.font.size = Pt(12)
        c.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
    for ri, row in enumerate(rows):
        for ci, val in enumerate(row):
            c = t.rows[ri + 1].cells[ci]
            c.text = ""
            r = c.paragraphs[0].add_run(val); r.font.size = Pt(12)
    for row in t.rows:
        for i, w in enumerate(widths):
            row.cells[i].width = Cm(w)
    # повтор шапки на следующей странице
    trPr = t.rows[0]._tr.get_or_add_trPr()
    h = OxmlElement("w:tblHeader"); h.set(qn("w:val"), "true"); trPr.append(h)
    para("", indent=False)
    return t


def listing(title, code):
    lst_no[0] += 1
    para(f"Листинг {lst_no[0]} - {title}", indent=False, align="left", keep=True)
    t = doc.add_table(rows=1, cols=1)
    set_cell_borders(t)
    cell = t.rows[0].cells[0]
    cell.width = Cm(17)
    lines = code.strip("\n").split("\n")
    first = True
    for line in lines:
        p = cell.paragraphs[0] if first else cell.add_paragraph()
        first = False
        p.paragraph_format.keep_together = True
        p.paragraph_format.keep_with_next = True
        r = p.add_run(line)
        r.font.name = "Courier New"; r.font.size = Pt(10)
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Courier New")
    para("", indent=False)
    return lst_no[0]


def figures(items, width_cm=4.6):
    """items: список (файл, подпись). Картинки в ряд в таблице без рамок, под каждой подпись."""
    cols = len(items)
    t = doc.add_table(rows=2, cols=cols)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    nums = []
    for i, (f, cap) in enumerate(items):
        c = t.rows[0].cells[i]
        p = c.paragraphs[0]; p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.keep_with_next = True
        from io import BytesIO
        from PIL import Image as _I
        im = _I.open(f).convert("RGB"); im.thumbnail((600, 1400)); buf = BytesIO(); im.save(buf, "JPEG", quality=88); buf.seek(0)
        p.add_run().add_picture(buf, width=Cm(width_cm))
        fig_no[0] += 1; nums.append(fig_no[0])
        c2 = t.rows[1].cells[i]
        p2 = c2.paragraphs[0]; p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p2.add_run(f"Рисунок {fig_no[0]} - {cap}"); r.font.size = Pt(12)
    for row in t.rows:
        trPr = row._tr.get_or_add_trPr()
        cs = OxmlElement("w:cantSplit"); trPr.append(cs)
    para("", indent=False)
    return nums


def toc():
    p = doc.add_paragraph()
    r = p.add_run()
    f1 = OxmlElement("w:fldChar"); f1.set(qn("w:fldCharType"), "begin")
    it = OxmlElement("w:instrText"); it.set(qn("xml:space"), "preserve"); it.text = 'TOC \\o "1-2" \\h \\z \\u'
    f2 = OxmlElement("w:fldChar"); f2.set(qn("w:fldCharType"), "separate")
    t = OxmlElement("w:t"); t.text = "Нажмите правой кнопкой → «Обновить поле», чтобы обновить содержание."
    f3 = OxmlElement("w:fldChar"); f3.set(qn("w:fldCharType"), "end")
    for e in (f1, it, f2, t, f3): r._element.append(e)


def shot(name):
    return os.path.join(SHOTS, name)


def read_src(rel, start=None, end=None):
    s = open(os.path.join(SRC, rel), encoding="utf8").read()
    if start:
        i = s.index(start)
        j = s.index(end, i) + len(end) if end else len(s)
        s = s[s.rfind(chr(10), 0, i) + 1:j]
    import textwrap
    return textwrap.dedent(s)


# стили заголовков: Times New Roman, чёрный - чтобы оглавление собиралось по ним
for name in ("Heading 1", "Heading 2"):
    st = doc.styles[name]
    st.font.name = "Times New Roman"; st.font.size = Pt(14); st.font.bold = True
    st.font.color.rgb = RGBColor(0, 0, 0)
    rpr = st.element.get_or_add_rPr()
    rf = rpr.find(qn("w:rFonts"))
    if rf is None:
        rf = OxmlElement("w:rFonts"); rpr.append(rf)
    for a in ("w:ascii", "w:hAnsi", "w:eastAsia", "w:cs"): rf.set(qn(a), "Times New Roman")
    for a in ("w:asciiTheme", "w:hAnsiTheme", "w:eastAsiaTheme", "w:cstheme"):
        if rf.get(qn(a)) is not None: del rf.attrib[qn(a)]

# ============================================================ СОДЕРЖАНИЕ
p = para("СОДЕРЖАНИЕ", bold=True, align="center", indent=False, space_after=8)
toc()
page_break()

# ============================================================ ВВЕДЕНИЕ
heading("ВВЕДЕНИЕ")
para("В курсовой работе я сделал Android-приложение для изучения основ кибербезопасности.")
para("Если посмотреть, как обычно взламывают аккаунты обычных людей, почти всегда всё начинается с мелочи: один пароль на все сайты, ссылка из «письма от банка», годами не обновлённый телефон. Статьи про это есть, но читать их никто не станет. Поэтому я решил разбить материал на короткие уроки по 5-10 минут с квизом в конце. Чтобы к урокам хотелось возвращаться, добавил опыт, уровни и серию дней, примерно как в Duolingo.")
para("Приложение назвал Hexlore: hex значит «шестнадцатеричный», lore переводится как «знания».")
para(f"Код лежит в отдельном репозитории на GitHub: {REPO}. Там же во вкладке Releases можно скачать APK и видео с работой приложения.")

# ============================================================ 1
heading("1 ОПИСАНИЕ ПРИЛОЖЕНИЯ")
heading("1.1 Цель и задачи проекта", 2)
para("Цель проекта: сделать Android-приложение, по которому можно понемногу изучать основы кибербезопасности и которое само подталкивает заниматься регулярно.")
para("Для этого нужно было:", keep=True)
bullets([
    "написать учебный материал (в итоге получилось 6 курсов, 23 урока и 94 вопроса);",
    "сделать регистрацию и вход, причём пароли хранить по-нормальному, в виде хеша с солью;",
    "сделать каталог, уроки, квизы и задачу дня, систему опыта, уровней и достижений;",
    "добавить раздел «Практика», где можно самому проверить пароль, что-нибудь зашифровать или посчитать хеш;",
    "придумать приложению название, имя пакета и иконку, добавить раздел «О приложении»;",
    "выложить проект на GitHub вместе с APK.",
])
heading("1.2 Описание приложения и целевая аудитория", 2)
para("Hexlore работает без интернета. Уроки зашиты прямо в приложение, а аккаунты и прогресс сохраняются в локальную базу SQLite через библиотеку Room. Сервер я делать не стал: для одного пользователя на телефоне он не нужен, а личные данные так никуда не уходят.")
para("Рассчитано приложение в первую очередь на студентов, которые только начинают изучать информационную безопасность. Курсы «Основы» и «Социальная инженерия» самые простые, их может пройти и человек не из IT, если хочет разобраться, как не попасться мошенникам.")
para("Имя пакета у приложения com.tsitson.hexlore. Иконку я нарисовал сам: шестиугольник с замочной скважиной (рисунок 1). При запуске показывается заставка с этой же иконкой. В интерфейсе тёмный фон с сеткой из шестиугольников, мятные и фиолетовые акценты, а мелкие подписи набраны моноширинным шрифтом, как в терминале.")
figures([(os.path.join(ROOT, "docs", "logo.png"), "Иконка приложения Hexlore")], width_cm=4)

heading("1.3 Функциональные возможности", 2)
para("Основные функции приложения перечислены в таблице 1.", keep=True)
caption_table("Функциональные возможности приложения")
table(["Раздел", "Возможности"], [
    ["Онбординг", "Три вводных экрана с описанием приложения, показываются при первом запуске"],
    ["Аккаунты", "Регистрация, вход, выход, удаление аккаунта; проверка логина и длины пароля; хеширование паролей PBKDF2 с солью"],
    ["Главная", "Приветствие, карточка уровня и XP, серия дней, кнопка «Продолжить обучение», «Задача дня», карусель курсов, последние достижения"],
    ["Каталог", "6 курсов с уровнем сложности и категорией, поиск по курсам и урокам, фильтр по категориям, прогресс по каждому курсу"],
    ["Курс и урок", "Программа курса, последовательное открытие уроков (нужно не менее 60% правильных ответов), теория с блоками кода, подсказками и предупреждениями, закладки"],
    ["Квиз", "Вопросы и варианты перемешиваются, после ответа показывается объяснение, затем результат: процент, полученный XP, повышение уровня, новые достижения"],
    ["Практика", "Анализ пароля (энтропия, время перебора, чек-лист), генератор паролей на SecureRandom, шифры Цезаря и Виженера, MD5/SHA-1/SHA-256/SHA-512, Base64"],
    ["Геймификация", "XP за улучшение результата, 8 уровней-званий, серии дней, 13 достижений, ежедневная задача (+30 XP)"],
    ["Рейтинг", "Локальная лига: пьедестал, место пользователя, отставание от соперника выше"],
    ["Профиль", "Статистика (серия, рекорд, точность, уроки, квизы, награды), график XP за неделю, достижения, закладки"],
    ["Настройки", "Смена имени и аватара, тема (тёмная, светлая, системная), сброс прогресса, удаление аккаунта"],
    ["О приложении", "Название, версия, описание, автор, преподаватель, образовательная программа, университет, технологии, ссылка на GitHub"],
], [3.6, 13.4])

para("Учебный контент распределён по курсам, как показано в таблице 2.", keep=True)
caption_table("Курсы приложения")
from_catalog = open(os.path.join(SRC, "data", "content", "CourseCatalog.kt"), encoding="utf8").read()
course_rows = [
    ["Основы кибербезопасности", "Новичок", "Триада CIA; угрозы, уязвимости и риски; пароли и аутентификация; гигиена устройств"],
    ["Криптография", "Средний", "Классические шифры; симметричное шифрование; асимметричная криптография; хеш-функции и хранение паролей"],
    ["Сетевая безопасность", "Средний", "Модели OSI и TCP/IP; порты и сервисы; межсетевые экраны и IDS; TLS, VPN и Wi-Fi"],
    ["Веб-безопасность", "Продвинутый", "Как устроен HTTP; SQL-инъекции; XSS и CSP; CSRF и управление сессиями"],
    ["Социальная инженерия", "Новичок", "Психология атак; фишинг; вишинг и смишинг; культура безопасности"],
    ["Linux для безопасника", "Средний", "Права доступа; пользователи и sudo; журналы и мониторинг"],
]
table(["Курс", "Уровень", "Уроки"], course_rows, [4.6, 2.8, 9.6])

# ============================================================ 2
heading("2 ИСПОЛЬЗОВАННЫЕ РЕСУРСЫ ПРОЕКТА")
heading("2.1 Технологии и инструменты", 2)
para("Приложение написано на языке Kotlin с декларативным интерфейсом Jetpack Compose. Технологии и инструменты разработки приведены в таблице 3.", keep=True)
caption_table("Технологии и инструменты разработки")
table(["Технология / инструмент", "Назначение в проекте"], [
    ["Kotlin 2.4", "Основной язык разработки"],
    ["Jetpack Compose, Material 3", "Декларативный UI, компоненты, темы, анимации"],
    ["Android Studio, Gradle 9.6, AGP 9.4", "Среда разработки и система сборки"],
    ["Android SDK: compileSdk 37.2, targetSdk 37, minSdk 26", "Целевая платформа: Android 8.0 и новее"],
    ["Эмулятор Pixel 7 (Android 17)", "Тестирование, снятие скриншотов и видео"],
    ["R8", "Сжатие и оптимизация релизной сборки (APK около 1,7 МБ)"],
    ["Git, GitHub, GitHub Releases", "Контроль версий, публикация кода и APK"],
], [7.0, 10.0])
heading("2.2 Библиотеки", 2)
para("Используемые библиотеки AndroidX и их версии перечислены в таблице 4.", keep=True)
caption_table("Библиотеки проекта")
table(["Библиотека", "Версия", "Назначение"], [
    ["androidx.compose (BOM)", "2026.12.00", "UI-компоненты Compose, Material 3, расширенные иконки"],
    ["androidx.activity:activity-compose", "1.13.0", "Интеграция Compose с Activity, edge-to-edge"],
    ["androidx.navigation:navigation-compose", "2.10.2", "Навигация между экранами"],
    ["androidx.lifecycle (viewmodel, runtime-compose)", "2.11.1", "ViewModel, collectAsStateWithLifecycle"],
    ["androidx.room (runtime, ktx, compiler)", "2.8.5", "Локальная база данных SQLite, DAO, Flow"],
    ["com.google.devtools.ksp", "2.3.15", "Генерация кода Room на этапе компиляции"],
    ["androidx.core:core-splashscreen", "1.2.0", "Заставка при запуске приложения"],
    ["androidx.core:core-ktx", "1.19.1", "Kotlin-расширения Android API"],
    ["kotlinx.coroutines", "в составе", "Асинхронная работа с БД, StateFlow"],
], [6.4, 2.6, 8.0])
heading("2.3 Сервисы и прочие ресурсы", 2)
para("Сервер и облачные сервисы вроде Firebase в проекте не используются, всё хранится на телефоне. Для паролей и инструментов в «Практике» хватило стандартной криптографии Java из пакетов javax.crypto и java.security: PBKDF2WithHmacSHA256, MessageDigest, SecureRandom и Base64.")
para(f"Код хранится на GitHub ({REPO}), там же опубликован APK. Иконку, баннер и графику интерфейса я рисовал сам, векторными drawable и через Canvas в Compose.")

# ============================================================ 3
heading("3 АРХИТЕКТУРА И РЕАЛИЗАЦИЯ")
heading("3.1 Архитектура и структура проекта", 2)
para("Приложение построено по архитектуре MVVM. Слой данных (Room и SharedPreferences) скрыт за репозиторием HexRepository. Экраны получают состояние из ViewModel через StateFlow и подписываются на него функцией collectAsStateWithLifecycle, поэтому изменения в базе данных сразу отображаются в интерфейсе. Для внедрения зависимостей используется простой контейнер в классе Application. Структура пакетов приведена в листинге 1.")
listing("Структура пакетов приложения", """com.tsitson.hexlore
├── HexloreApp.kt          Application: база данных и репозиторий
├── MainActivity.kt        splash, edge-to-edge, тема
├── BuildInfo.kt           версия, автор, ссылка на GitHub
├── data
│   ├── content            модели курса и каталог CourseCatalog
│   ├── db                 Room: сущности, DAO, HexloreDatabase
│   ├── HexRepository.kt   аккаунты, прогресс, XP, серии, достижения
│   ├── PasswordHasher.kt  PBKDF2 + соль
│   └── Prefs.kt           сессия, тема, онбординг
├── domain
│   ├── Gamification.kt    уровни, правила XP, достижения
│   └── LabTools.kt        энтропия, шифры, хеши, генератор
└── ui
    ├── HexApp.kt          NavHost и нижняя панель навигации
    ├── ViewModels.kt      MainViewModel, AuthViewModel, QuizViewModel
    ├── components         общие компоненты: карточки, кнопки, фон
    ├── screens            экраны приложения
    └── theme              цвета, типографика, тёмная/светлая тема""")
heading("3.2 Модель данных", 2)
para("База данных Room содержит пять таблиц (таблица 5). Учебный контент в базе не хранится: он описан в коде в виде неизменяемых data-классов Course, Lesson, Section и Question, а в базе сохраняется только прогресс пользователя по идентификаторам уроков.", keep=True)
caption_table("Таблицы базы данных Room")
table(["Таблица", "Назначение", "Основные поля"], [
    ["users", "Пользователи и соперники лиги", "username (уникальный), displayName, passwordHash, salt, avatar, xp, streak, bestStreak, lastActiveDay, isBot"],
    ["lesson_progress", "Прогресс по урокам", "userId + lessonId (ключ), bestCorrect, total, completed"],
    ["quiz_attempts", "История попыток", "userId, lessonId, correct, total, xpGained, timestamp"],
    ["achievements", "Открытые достижения", "userId + achievementId (ключ), unlockedAt"],
    ["bookmarks", "Закладки уроков", "userId + lessonId (ключ), createdAt"],
], [3.6, 4.4, 9.0])
para("Доступ к данным выполняется через DAO-интерфейсы. Запросы, которые используются в интерфейсе, возвращают Flow, поэтому экран обновляется автоматически.")

heading("3.3 Аутентификация и хранение паролей", 2)
para("Было бы странно, если бы приложение про безопасность хранило пароли открытым текстом. Поэтому в базу пишется только хеш PBKDF2-HMAC-SHA256: 120 000 итераций и своя случайная соль на 16 байт для каждого пользователя. Хеши сравниваются через MessageDigest.isEqual, он работает за одинаковое время, и по скорости ответа ничего не угадаешь. Код показан в листинге 2.")
listing("Хеширование паролей (data/PasswordHasher.kt)", read_src(os.path.join("data", "PasswordHasher.kt"), "object PasswordHasher", "private fun ByteArray.b64()"))
para("При регистрации логин проверяется регулярным выражением (3-20 символов: латиница, цифры, «_» и «.»), длина пароля должна быть не меньше 8 символов, а два одинаковых логина не даст создать уникальный индекс в таблице users. Текущая сессия (идентификатор пользователя) хранится в SharedPreferences, поэтому после перезапуска приложения повторный вход не нужен.")

heading("3.4 Геймификация", 2)
para("За квиз начисляется 10 XP за каждый правильный ответ и ещё 20 XP за прохождение без ошибок. Опыт начисляется только за улучшение лучшего результата урока, поэтому повторное прохождение одного и того же урока не даёт «нафармить» XP. Урок засчитывается при 60% правильных ответов, и только после этого открывается следующий урок курса.")
para("Порог уровня L вычисляется по формуле 50 · L · (L - 1) XP: уровни открываются на 100, 300, 600, 1000 XP и так далее, у каждого уровня есть звание, от «Скрипт-кидди» до «Легенды Hexlore». Серия дней растёт, если пользователь занимается каждый день, и сбрасывается после пропуска. Всего в приложении 13 достижений.")

heading("3.5 Интерфейс и навигация", 2)
para("Навигация построена на Navigation Compose. Нижняя панель содержит пять вкладок: «Главная», «Курсы», «Практика», «Рейтинг» и «Профиль». Остальные экраны (курс, урок, квиз, задача дня, достижения, закладки, настройки, «О приложении») открываются поверх вкладок с анимацией перехода. Корневой composable HexApp выбирает, что показать: онбординг при первом запуске, экран входа, если нет активной сессии, или основное приложение.")
para("Интерфейс сделан на Material 3, цветовые схемы для тёмной и светлой темы свои. Повторяющиеся элементы, например фон с шестиугольниками, карточки и кнопки, вынесены в отдельный файл с компонентами. Приложение рисуется под системными панелями (edge-to-edge), поэтому отступы под строку состояния и клавиатуру пришлось учитывать вручную.")

# ============================================================ 4
heading("4 ДЕМОНСТРАЦИЯ РАБОТЫ ПРИЛОЖЕНИЯ")
para("Проверял приложение на эмуляторе Pixel 7 с Android 17, и в debug-, и в release-сборке. Ниже скриншоты основных экранов.")
para("При первом запуске показывается заставка с иконкой, затем онбординг из трёх экранов. После него открывается экран входа и регистрации (рисунки 2-4).", keep=True)
figures([(shot("01_onboarding.png"), "Онбординг"), (shot("03_login.png"), "Экран входа"), (shot("04_register.png"), "Регистрация")])
para("На главном экране видны уровень и опыт, серия дней, количество пройденных уроков и наград, кнопка продолжения обучения и «Задача дня». В каталоге можно искать курсы и фильтровать их по категориям (рисунки 5-7).", keep=True)
figures([(shot("05_home.png"), "Главный экран"), (shot("09_catalog.png"), "Каталог курсов"), (shot("10_course.png"), "Экран курса")])
para("Урок состоит из теоретических блоков, примеров кода, подсказок и предупреждений. После урока проходится квиз: при ответе подсвечиваются правильный и неправильный варианты и показывается объяснение. На экране результата видны процент правильных ответов, полученный XP и новые достижения (рисунки 8-10).", keep=True)
figures([(shot("06_lesson.png"), "Экран урока"), (shot("07_quiz.png"), "Вопрос квиза"), (shot("08_result.png"), "Результат квиза")])
para("В разделе «Практика» пользователь может проверить стойкость пароля, сгенерировать надёжный пароль, зашифровать текст шифром Цезаря или Виженера и посчитать хеши (рисунки 11-13).", keep=True)
figures([(shot("11c_lab_strong.png"), "Анализ пароля"), (shot("11d_lab_caesar.png"), "Шифр Цезаря"), (shot("11e_lab_hash.png"), "Хеш-функции")])
para("В рейтинге показаны пьедестал и место пользователя в лиге. В профиле собрана статистика и график активности за неделю, а также 13 достижений (рисунки 14-16).", keep=True)
figures([(shot("12_rating.png"), "Рейтинг"), (shot("13_profile.png"), "Профиль"), (shot("14_achievements.png"), "Достижения")])
para("В разделе «О приложении» указаны автор, преподаватель, дисциплина, образовательная программа и технологии. В настройках можно сменить тему оформления, на рисунке 19 показана светлая тема. «Задача дня» даёт один вопрос в сутки (рисунки 17-20).", keep=True)
figures([(shot("15_about.png"), "О приложении"), (shot("16_settings.png"), "Настройки"), (shot("19_light_home.png"), "Светлая тема"), (shot("17_daily.png"), "Задача дня")], width_cm=3.7)
para("Видео с работой приложения (около 7 минут) вставлено в презентацию и лежит в релизе на GitHub.")

# ============================================================ 5
heading("5 ПУБЛИКАЦИЯ ПРОЕКТА")
para(f"Под курсовую я создал отдельный публичный репозиторий: {REPO}. Работу делал один, поэтому и контрибьютор в репозитории один, мой аккаунт Loimaho.")
para("В README.md написано, что это за приложение и что в нём есть, плюс скриншоты и инструкция по установке.")
para(f"Во вкладке Releases опубликован релиз v1.0.0 ({REPO}/releases/tag/v1.0.0). В нём лежат Hexlore-1.0.0.apk (release-сборка, ужатая R8 и подписанная моим ключом) и видео hexlore-demo.mp4.")

# ============================================================ ЗАКЛЮЧЕНИЕ
heading("ЗАКЛЮЧЕНИЕ")
para("Приложение получилось рабочим: в нём 6 курсов, 23 урока и 94 вопроса, есть регистрация, квизы, задача дня, уровни, 13 достижений, рейтинг и шесть инструментов в «Практике». Проект выложен на GitHub, APK можно скачать из Releases.")
para("Больше всего времени ушло не на экраны, а на мелкие проблемы. Свежая версия Compose отказалась собираться с compileSdk 37, и пришлось указать минорную версию платформы 37.2. На тёмном фоне текст сначала получался чёрным, а значки в строке состояния тёмными, это исправил через LocalContentColor и SystemBarStyle. Ещё в первой версии XP давался за каждое прохождение квиза, и один урок можно было проходить по кругу ради опыта. Теперь начисляется только разница с лучшим результатом. А ответы на задачу дня не попадали в недельный график, пока я не начал записывать их в историю попыток.")
para("Есть и то, что я бы доделал. Соперники в рейтинге сейчас ненастоящие, это боты с заранее заданным опытом, а для настоящей лиги нужен сервер. Проверял я приложение только на эмуляторе Pixel 7, на других экранах что-то может съехать.")
para("По ходу работы я разобрался с Jetpack Compose, Room и корутинами, с Navigation Compose и с тем, как собрать и подписать релизную сборку.")

# ============================================================ ИСПОЛНИТЕЛЬ
heading("СВЕДЕНИЯ ОБ ИСПОЛНИТЕЛЕ")
caption_table("Сведения об исполнителе")
table(["Параметр", "Значение"], [
    ["Исполнитель", "Цицонь Станислав Владимирович"],
    ["Формат выполнения", "Индивидуально (соло)"],
    ["Роль в проекте", "Разработка, дизайн интерфейса и иконки, учебный контент, тестирование, публикация"],
    ["Дисциплина", "Разработка мобильных приложений"],
    ["Образовательная программа", "6B06102 Computer Science, 3 курс"],
    ["Университет", "Satbayev University (КазНИТУ имени К. И. Сатпаева), Алматы"],
    ["Преподаватель", "Асқар Ә."],
    ["Репозиторий GitHub", REPO],
    ["Релиз с APK", REPO + "/releases/tag/v1.0.0"],
], [5.0, 12.0])

core = doc.core_properties
core.author = "Цицонь Станислав Владимирович"
core.title = "Курсовая работа: Hexlore"
doc.save(OUT)
print("saved", OUT, "figures", fig_no[0], "tables", tab_no[0], "listings", lst_no[0])
