"""Генерация отчёта по курсовой работе «Не ведись» в оформлении Satbayev University."""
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
SHOTS = os.path.join(ROOT, "docs", "screenshots")
OUT = os.path.join(ROOT, "docs", "report", "Отчёт Не ведись Цицонь С.В.docx")
SRC = os.path.join(ROOT, "app", "src", "main", "java", "com", "tsitson", "hexlore")
REPO = "https://github.com/Loimaho/DontTakeTheBait"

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
set_text(paras[7], "На тему «Разработка мобильной игры „Не ведись“ для обучения защите от мошенников»")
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
para("В курсовой работе я сделал Android-игру «Не ведись», в которой учатся распознавать мошенников.")
para("Про «не сообщайте никому код из СМС» слышал, наверное, каждый, и всё равно люди продолжают отдавать коды, переводить деньги «на безопасный счёт» и платить «за доставку» посылок, которых не заказывали. Дело не в том, что они не знают правил. Когда звонят и торопят, правило из памяти не всплывает. Срабатывает только опыт: если ты уже видел этот приём, то узнаешь его и под давлением.")
para("Поэтому я сделал не учебник, а игру. Игрок работает детективом в отделе по борьбе с мошенничеством в вымышленном американском городе Бэйпорт. На стол ему ложатся сообщения, письма и сайты, и в каждом надо найти, что не так. Ещё мошенники пишут ему сами, а иногда нужно отговорить от перевода бабушку или дедушку. Через все схемы проходит сюжет: за ними стоит один организатор по прозвищу Призрак, и его надо вычислить по уликам.")
para("Город и все организации в игре выдуманы, а вот схемы обмана настоящие. Справочник, памятка «Меня обманули» и проверка реальных сообщений рассчитаны на Казахстан: там номера 102 и 1414, eGov, «Стоп-кредит» и адреса казахстанских банков.")
para(f"Код лежит в репозитории на GitHub: {REPO}. Там же во вкладке Releases можно скачать APK.")

# ============================================================ 1
heading("1 ОПИСАНИЕ ПРИЛОЖЕНИЯ")
heading("1.1 Цель и задачи проекта", 2)
para("Цель проекта: сделать игру, после которой человек сам замечает признаки обмана в сообщениях и звонках и знает, что делать, если его всё-таки обманули.")
para("Для этого нужно было:", keep=True)
bullets([
    "придумать игровую механику, в которой надо именно искать признаки обмана, а не выбирать ответ из списка;",
    "написать документы, переписки и сюжет (получилось 20 документов, 7 переписок, 8 улик и 3 подозреваемых);",
    "подключить ИИ-собеседника, чтобы мошенник отвечал на любые слова игрока, а не только по сценарию;",
    "сделать регистрацию и вход с нормальным хранением паролей;",
    "добавить то, что пригодится в жизни: справочник, памятку «Меня обманули» и проверку настоящих сообщений;",
    "сделать систему званий, повторений и достижений, чтобы в игру хотелось возвращаться;",
    "выложить проект на GitHub вместе с APK.",
])
heading("1.2 Описание приложения и целевая аудитория", 2)
para("Главный экран приложения называется «Стол». С него игрок заступает на смену, открывает переписки, доску расследования и аркаду «Ночной завал». Прогресс и аккаунты хранятся на телефоне в базе SQLite через Room. В интернет приложение ходит только за ответами ИИ, и без сети всё остальное работает как обычно.")
para("Игра рассчитана на всех, у кого есть телефон и банковская карта, но больше всего на студентов и на тех, кто помогает пожилым родственникам. Для них сделан режим «Спаси родных»: мошенник уже уговаривает бабушку, а игрок по ходу разговора подсказывает ей, что делать.")
para("Пакет приложения com.tsitson.hexlore. Иконку я нарисовал сам: светлая лупа с красным шестиугольником на фоне ночного города (рисунок 1). Интерфейс сделан как бумажные документы на столе: светлая «бумага», шрифт с засечками для текста документов, красные и зелёные штампы. Карточки, которые относятся к сюжету, тёмные, с дождём и ночным городом, чтобы было понятно, что это уже детективная часть.")
figures([(os.path.join(ROOT, "docs", "logo.png"), "Иконка приложения")], width_cm=4)

heading("1.3 Функциональные возможности", 2)
para("Основные функции приложения перечислены в таблице 1.", keep=True)
caption_table("Функциональные возможности приложения")
table(["Раздел", "Возможности"], [
    ["Онбординг", "Вступление и первое дело прямо на экране: игрок сам находит три признака обмана и ставит штамп"],
    ["Аккаунты", "Регистрация, вход, выход, удаление аккаунта; проверка логина и длины пароля; хеширование PBKDF2 с солью"],
    ["Смена", "Шесть дел в день: документы, вопросы на повторение и одна переписка; поиск подозрительных мест, сверка со справкой отдела, штамп «Чисто» или «Мошенники», отчёт смены в виде чека"],
    ["Переписки", "7 сценариев с мошенниками, из них 2 в режиме «Спаси родных»; долгое нажатие на реплику помечает её как приём мошенника"],
    ["ИИ-собеседник", "Gemini играет роль мошенника и отвечает на свободный текст, предлагает варианты ответов; без сети переписка идёт по сценарию"],
    ["Дело «Призрак»", "Улики из документов и переписок на доске, связи между ними, выбор организатора из трёх подозреваемых"],
    ["Ночной завал", "Аркада на скорость: документы смахиваются влево и вправо, время на решение сокращается, три ошибки заканчивают игру, рекорд сохраняется"],
    ["Справочник", "5 историй о реальных схемах с советами для Казахстана и вопросами в конце"],
    ["Повторение", "Ошибки возвращаются по системе Лейтнера через 1, 3, 7, 16 и 35 дней; можно отметить, уверен ли игрок в ответе"],
    ["Меня обманули", "Пошаговая памятка на первые 15 минут с кнопками вызова 102 и 1414"],
    ["Проверить сообщение", "Текст вставляется или пересылается через «Поделиться»; подсвечиваются ссылки, срочность, угрозы, просьбы о коде и адреса, похожие на банковские"],
    ["Прогресс", "8 званий, новые типы документов с каждым званием, серия дней с заморозками, 19 отметок в паспорте, рейтинг"],
    ["Профиль и настройки", "Жетон детектива, статистика, смена имени и аватара, тема «День», «Ночь» или «Авто», звук и вибрация, сброс прогресса"],
    ["О приложении", "Версия, описание, автор, преподаватель, программа, университет, технологии, ссылка на GitHub"],
], [3.6, 13.4])

para("Содержимое игры приведено в таблице 2.", keep=True)
caption_table("Игровой контент")
table(["Что", "Сколько", "Примеры"], [
    ["Документы", "20 (13 мошеннических, 7 честных)", "СМС о блокировке карты, посылка с «доплатой», письмо о налоговом возврате, поддельная страница входа в банк, QR-код на парковке, пост про инвестиции"],
    ["Переписки", "7", "«Служба безопасности банка», «федеральный агент», «сын с нового номера», покупатель с «безопасной сделкой», инвестиции, бабушка и авария, дедушка и «доплата к пенсии»"],
    ["Справочник", "5 историй, 18 вопросов", "Звонок «из банка», «новый номер» родственника, покупки и продажи, инвестиции, коды от eGov"],
    ["Расследование", "8 улик, 3 подозреваемых", "Домены, оплаченные с одного криптокошелька; карта студента-дропа; вымышленный «агент Миллер»"],
    ["Приёмы мошенников", "12", "Срочность, страх, авторитет, просьба о коде, удалённый доступ, просьба молчать"],
], [3.2, 4.0, 9.8])

# ============================================================ 2
heading("2 ИСПОЛЬЗОВАННЫЕ РЕСУРСЫ ПРОЕКТА")
heading("2.1 Технологии и инструменты", 2)
para("Приложение написано на Kotlin, интерфейс сделан на Jetpack Compose. Технологии и инструменты приведены в таблице 3.", keep=True)
caption_table("Технологии и инструменты разработки")
table(["Технология / инструмент", "Назначение в проекте"], [
    ["Kotlin 2.4", "Основной язык разработки"],
    ["Jetpack Compose, Material 3 Expressive", "Интерфейс, анимации, формы аватаров и кнопок"],
    ["Android Studio, Gradle 9.6, AGP 9.4", "Среда разработки и система сборки"],
    ["Android SDK: compileSdk 37.2, targetSdk 37, minSdk 26", "Целевая платформа: Android 8.0 и новее"],
    ["Firebase AI Logic, Gemini", "ИИ-собеседник в переписках"],
    ["Эмулятор Pixel 7 (Android 17)", "Тестирование и скриншоты"],
    ["R8", "Сжатие и оптимизация релизной сборки"],
    ["Git, GitHub, GitHub Releases", "Контроль версий, публикация кода и APK"],
], [7.0, 10.0])
heading("2.2 Библиотеки", 2)
para("Используемые библиотеки и их версии перечислены в таблице 4.", keep=True)
caption_table("Библиотеки проекта")
table(["Библиотека", "Версия", "Назначение"], [
    ["androidx.compose (BOM)", "2026.12.00", "Compose UI, Material 3, расширенные иконки"],
    ["androidx.activity:activity-compose", "1.13.0", "Связь Compose с Activity, edge-to-edge"],
    ["androidx.navigation:navigation-compose", "2.10.2", "Навигация между экранами"],
    ["androidx.lifecycle (viewmodel, runtime-compose)", "2.11.1", "ViewModel, collectAsStateWithLifecycle"],
    ["androidx.room (runtime, ktx, compiler)", "2.8.5", "Локальная база данных SQLite, DAO, Flow"],
    ["com.google.devtools.ksp", "2.3.15", "Генерация кода Room при компиляции"],
    ["com.google.firebase:firebase-bom, firebase-ai", "35.3.0", "Запросы к Gemini через Firebase AI Logic"],
    ["androidx.core:core-splashscreen", "1.2.0", "Заставка при запуске"],
    ["androidx.core:core-ktx", "1.19.1", "Kotlin-расширения Android API"],
    ["kotlinx.coroutines", "в составе", "Асинхронная работа с базой и сетью, StateFlow"],
], [6.4, 2.6, 8.0])
heading("2.3 Сервисы и прочие ресурсы", 2)
para("Для ИИ-собеседника я создал проект в Firebase и включил в нём Firebase AI Logic с Gemini Developer API. Используется модель gemini-3.5-flash-lite: она быстро отвечает, а бесплатной квоты для учебного проекта хватает с запасом. Плагин google-services я не подключал, Firebase инициализируется вручную. Ключи проекта лежат в local.properties, при сборке попадают в BuildConfig, а в репозиторий не попадают. Если ключей нет, приложение всё равно собирается, только переписки идут по сценарию.")
para("Пароли хешируются стандартной криптографией Java (PBKDF2WithHmacSHA256, SecureRandom). Иконку, баннер, ночной город и звуки я сделал сам: иконка и фон нарисованы векторными drawable, город рисуется через Canvas в Compose. В приложении три шрифта с открытой лицензией: Literata, Onest и JetBrains Mono.")

# ============================================================ 3
heading("3 АРХИТЕКТУРА И РЕАЛИЗАЦИЯ")
heading("3.1 Архитектура и структура проекта", 2)
para("Приложение построено по MVVM. С базой данных и настройками экраны работают не напрямую, а через репозиторий HexRepository. Экраны получают состояние из ViewModel через StateFlow, поэтому всё, что меняется в базе, сразу видно в интерфейсе. Игровой контент (документы, сценарии, улики, справочник) описан в коде неизменяемыми data-классами, а в базе хранится только прогресс игрока. Структура пакетов приведена в листинге 1.")
listing("Структура пакетов приложения", """com.tsitson.hexlore
├── HexloreApp.kt          Application: база данных и репозиторий
├── MainActivity.kt        заставка, edge-to-edge, приём текста из «Поделиться»
├── BuildInfo.kt           версия, автор, ссылка на GitHub
├── data
│   ├── content            документы, сценарии, расследование, справочник
│   ├── db                 Room: сущности, DAO, база данных
│   ├── HexRepository.kt   аккаунты, смены, очки, серии, отметки
│   ├── PasswordHasher.kt  PBKDF2 и соль
│   └── Prefs.kt           сессия, тема, звук, ИИ, рекорд аркады
├── domain
│   ├── Shift.kt           сборка смены
│   ├── Dialogue.kt        переписка: по сценарию или через Gemini
│   ├── Checker.kt         проверка настоящих сообщений
│   └── Gamification.kt    звания, очки, повторения, отметки
└── ui
    ├── HexApp.kt          навигация и нижняя панель
    ├── ViewModels.kt      состояние экранов
    ├── components         общие элементы, ночной город
    ├── feel               звук и вибрация
    ├── screens            экраны приложения
    └── theme              цвета, шрифты, светлая и тёмная тема""")
heading("3.2 Модель данных", 2)
para("В базе Room шесть таблиц (таблица 5). Схема экспортируется в папку app/schemas, так что её изменения видны в истории git.", keep=True)
caption_table("Таблицы базы данных Room")
table(["Таблица", "Назначение", "Основные поля"], [
    ["users", "Игроки и соперники в рейтинге", "username (уникальный), displayName, passwordHash, salt, avatar, xp, streak, bestStreak, lastActiveDay, shiftDoneDay, freezes, isBot"],
    ["lesson_progress", "Прогресс по историям справочника", "userId + lessonId (ключ), bestCorrect, total, completed"],
    ["quiz_attempts", "История смен и ответов", "userId, lessonId, correct, total, xpGained, timestamp"],
    ["achievements", "Отметки в паспорте", "userId + achievementId (ключ), unlockedAt"],
    ["review_cards", "Карточки на повторение", "userId + cardId (ключ), box, dueDay, lapses"],
    ["tactic_stats", "Какие приёмы игрок замечает, а какие пропускает", "userId + tactic (ключ), caught, missed"],
], [3.4, 4.6, 9.0])

heading("3.3 Аутентификация и хранение паролей", 2)
para("Пароль в базу не пишется. Хранится хеш PBKDF2-HMAC-SHA256 со 120 000 итераций и случайной солью на 16 байт, своей у каждого пользователя. Хеши сравниваются через MessageDigest.isEqual, у которого время работы не зависит от того, где хеши расходятся. Код в листинге 2.")
listing("Хеширование паролей (data/PasswordHasher.kt)", read_src(os.path.join("data", "PasswordHasher.kt"), "object PasswordHasher", "private fun ByteArray.b64()"))
para("Логин проверяется регулярным выражением (3-20 символов: латиница, цифры, «_» и «.»), пароль должен быть не короче 8 символов, а повторный логин не пропустит уникальный индекс в таблице users. Идентификатор текущего пользователя хранится в SharedPreferences, поэтому после перезапуска входить заново не нужно. Если аккаунта с этим идентификатором в базе уже нет, сессия сбрасывается и открывается экран входа.")

heading("3.4 Смена и повторения", 2)
para("Смену собирает объект ShiftPlanner. В ней шесть шагов вперемешку: документы, вопросы и одна переписка в середине. Сначала берутся карточки, которые пора повторить, потом новые. В каждой смене обязательно есть хотя бы один честный документ, иначе можно было бы штамповать «Мошенники» не глядя. Если в деле «Призрак» есть ненайденная улика, в смену попадает документ с ней, но не больше одного за день, чтобы сюжет не проходился за вечер.")
para("Документы открываются по званиям: сначала только СМС и мессенджеры, потом письма, сайты, посты и QR-коды. Звание L начинается с 50 · L · (L - 1) очков. Очки начисляются за каждый найденный признак обмана (5), за верный штамп и верный ответ (10), за выигранную переписку (60) и за закрытую смену (30, и ещё 30, если без ошибок).")
para("Ошибки повторяются по системе Лейтнера (листинг 3). У каждой карточки есть коробка от 1 до 5. Верный и уверенный ответ переносит карточку в следующую коробку, и она вернётся через 1, 3, 7, 16 или 35 дней. Ошибка отправляет её в первую коробку на завтра, а угаданный ответ оставляет на месте.")
listing("Интервальные повторения (domain/Gamification.kt)", read_src(os.path.join("domain", "Gamification.kt"), "object Leitner", "\n}\n"))

heading("3.5 Переписки и ИИ-собеседник", 2)
para("У переписки два движка с одним интерфейсом DialogueEngine. Scripted идёт по дереву реплик из сценария и работает без сети. Ai отправляет Gemini роль мошенника из того же сценария и разбирает ответ. Модель отвечает в JSON: реплика мошенника, реакция родственника для режима «Спаси родных», какой приём сейчас используется, насколько родственник верит мошеннику и не закончился ли разговор. Если сеть пропала, ответ не пришёл за 25 секунд или JSON не разобрался, разговор продолжается по сценарию. Подключение к Gemini показано в листинге 4.")
listing("Подключение к Gemini (domain/Dialogue.kt)", read_src(os.path.join("domain", "Dialogue.kt"), "    fun chat(context: Context, s: Scenario): Chat", "        return model.startChat()\n    }"))

heading("3.6 Проверка сообщений", 2)
para("Проверка работает прямо на телефоне, без сети. Checker ищет в тексте ссылки и сравнивает их домены со списком настоящих адресов казахстанских организаций: eGov, Казпочта, банки, OLX, Kolesa, Krisha. Если домен похож на настоящий, но не совпадает с ним (например, kaspi-bonus.top вместо kaspi.kz), это отмечается как несостыковка. Ещё проверяются слова, которыми давят: срочность, угрозы блокировкой, просьбы назвать код или CVV, обещания выигрыша. Найденные места подсвечиваются так же, как в документах смены. Чтобы текст можно было переслать из мессенджера, MainActivity принимает intent ACTION_SEND с типом text/plain.")

heading("3.7 Интерфейс и навигация", 2)
para("Навигация сделана на Navigation Compose. В нижней панели четыре вкладки: «Стол», «Справочник», «Рейтинг» и «Профиль». Смена, переписки, доска расследования, аркада, памятка и остальные экраны открываются поверх. Корневой composable сам решает, что показать: онбординг при первом запуске, вход, если нет сессии, или основное приложение.")
para("Цвета, шрифты и формы собраны в теме, а повторяющиеся элементы (лист бумаги, штамп, аватар, ночная карточка) вынесены в компоненты. Аватары и кнопки используют формы из Material 3 Expressive. Штамп ставится со звуком и коротким откликом вибрацией. Приложение рисуется под системными панелями, поэтому отступы под строку состояния, клавиатуру и нижнюю панель я учитывал вручную.")

# ============================================================ 4
heading("4 ДЕМОНСТРАЦИЯ РАБОТЫ ПРИЛОЖЕНИЯ")
para("Проверял приложение на эмуляторе Pixel 7 с Android 17, в debug- и release-сборке. Ниже скриншоты основных экранов.")
para("При первом запуске игрок сразу разбирает первое дело: находит три признака обмана и ставит штамп. После этого открывается регистрация. На «Столе» видны смена на сегодня, звание, серия дней и тёмная карточка дела «Призрак» (рисунки 2-4).", keep=True)
figures([(shot("onboarding.png"), "Первое дело"), (shot("auth.png"), "Регистрация"), (shot("desk.png"), "Стол")])
para("В смене игрок нажимает на подозрительные места документа и сверяется со справкой отдела, где указано, как на самом деле пишут банк, мэрия и почта. В переписке мошенник отвечает через Gemini, а под сообщениями есть варианты ответа (рисунки 5-7).", keep=True)
figures([(shot("shift.png"), "Документ в смене"), (shot("registry.png"), "Справка отдела"), (shot("chat.png"), "Переписка с ИИ")])
para("На доске расследования улики соединены нитями. В «Ночном завале» документы нужно разбирать на время. В справочнике пять историй о реальных схемах (рисунки 8-10).", keep=True)
figures([(shot("case.png"), "Дело «Призрак»"), (shot("rush.png"), "Ночной завал"), (shot("lesson.png"), "История из справочника")])
para("Памятка «Меня обманули» открывается со «Стола» одним нажатием. Проверка сообщения подсвечивает, что в тексте насторожило, и объясняет почему (рисунки 11-12).", keep=True)
figures([(shot("help.png"), "Меня обманули"), (shot("checker.png"), "Проверка сообщения")])
para("В профиле собраны жетон детектива, статистика и паспорт отметок. В рейтинге игрок видит себя среди других детективов. В разделе «О приложении» указаны автор, преподаватель и технологии (рисунки 13-15).", keep=True)
figures([(shot("profile.png"), "Профиль"), (shot("rating.png"), "Рейтинг"), (shot("about.png"), "О приложении")])

# ============================================================ 5
heading("5 ПУБЛИКАЦИЯ ПРОЕКТА")
para(f"Код лежит в публичном репозитории {REPO}. Работу я делал один, поэтому и контрибьютор в репозитории один, мой аккаунт Loimaho.")
para("В README.md описано, что это за игра и что в ней есть, там же скриншоты, инструкция по установке и сборке, в том числе как подключить свои ключи Firebase.")
para(f"Во вкладке Releases опубликован релиз v1.0.0 ({REPO}/releases/tag/v1.0.0) с файлом DontTakeTheBait-1.0.0.apk. Это release-сборка, сжатая R8 и подписанная моим ключом. Ключ подписи и ключи Firebase в репозиторий не попадают.")

# ============================================================ ЗАКЛЮЧЕНИЕ
heading("ЗАКЛЮЧЕНИЕ")
para("Игра получилась рабочей. В ней 20 документов, 7 переписок с ИИ-собеседником, сюжетное расследование, аркада, справочник из пяти историй, памятка на случай обмана и проверка настоящих сообщений. Проект выложен на GitHub, APK можно скачать из Releases.")
para("Больше всего времени ушло на мелочи, которые не видно на скриншотах. Модель gemini-2.5-flash, с которой я начинал, оказалась недоступна для новых проектов Firebase, и ИИ молча переключался на сценарий. Причину нашёл только в logcat и перешёл на gemini-3.5-flash-lite. Справка отдела сначала была таблицей в три колонки, и на телефоне адреса переносились посреди слова, так что пришлось переделать её в две строки на организацию. А при прокрутке текст заезжал под строку состояния, это исправил полосой фона под ней.")
para("Есть и то, что я бы доделал. Соперники в рейтинге сейчас ненастоящие, для настоящей лиги нужен сервер. Ответы ИИ не всегда ровные: иногда мошенник сдаётся слишком быстро, и над подсказкой для модели ещё можно поработать. Проверял я приложение только на эмуляторе Pixel 7, на других экранах что-то может съехать.")
para("По ходу работы я разобрался с Jetpack Compose, Room и корутинами, с Navigation Compose, с подключением Firebase AI Logic и с тем, как собрать и подписать релизную сборку.")

# ============================================================ ИСПОЛНИТЕЛЬ
heading("СВЕДЕНИЯ ОБ ИСПОЛНИТЕЛЕ")
caption_table("Сведения об исполнителе")
table(["Параметр", "Значение"], [
    ["Исполнитель", "Цицонь Станислав Владимирович"],
    ["Формат выполнения", "Индивидуально (соло)"],
    ["Роль в проекте", "Разработка, дизайн интерфейса и иконки, сценарии и тексты, тестирование, публикация"],
    ["Дисциплина", "Разработка мобильных приложений"],
    ["Образовательная программа", "6B06102 Computer Science, 3 курс"],
    ["Университет", "Satbayev University (КазНИТУ имени К. И. Сатпаева), Алматы"],
    ["Преподаватель", "Асқар Ә."],
    ["Репозиторий GitHub", REPO],
    ["Релиз с APK", REPO + "/releases/tag/v1.0.0"],
], [5.0, 12.0])

core = doc.core_properties
core.author = "Цицонь Станислав Владимирович"
core.title = "Курсовая работа: Не ведись"
doc.save(OUT)
print("saved", OUT, "figures", fig_no[0], "tables", tab_no[0], "listings", lst_no[0])
