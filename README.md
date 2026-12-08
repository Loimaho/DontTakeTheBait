<p align="center">
  <img src="docs/banner.png" alt="Hexlore — академия кибербезопасности" width="100%">
</p>

<h1 align="center">Hexlore</h1>
<p align="center"><b>Мобильная учебная платформа по кибербезопасности для Android</b></p>

<p align="center">
  <a href="https://github.com/Loimaho/Hexlore/releases/latest"><img src="https://img.shields.io/github/v/release/Loimaho/Hexlore?label=APK&color=3DF5A7" alt="release"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose">
  <img src="https://img.shields.io/badge/minSdk-26-00A86B?logo=android&logoColor=white" alt="minSdk 26">
</p>

---

## О проекте

**Hexlore** («hex» + «lore», то есть «хакерские знания») — приложение, которое учит основам информационной безопасности понемногу каждый день. Теория разбита на короткие уроки по 6–9 минут, после каждого урока идёт квиз. В разделе «Практика» можно поработать с шифрами, хешами и паролями руками, а опыт, серии дней, достижения и рейтинг подталкивают возвращаться к учёбе регулярно.

Для кого:

- студенты IT-направлений, которые знакомятся с кибербезопасностью;
- обычные пользователи, которые хотят понять, как защитить свои аккаунты и устройства;
- все, кому нужно повторить основы перед экзаменом или собеседованием.

Приложение работает **полностью офлайн**: контент встроен, а аккаунты и прогресс хранятся в локальной базе данных Room.

## Возможности

| | |
|---|---|
| 🎓 **6 курсов, 23 урока, 94 вопроса** | Основы ИБ, криптография, сетевая безопасность, веб-безопасность (OWASP), социальная инженерия, Linux |
| 📝 **Квизы** | Варианты ответа перемешиваются, после ответа показывается объяснение. Урок засчитывается от 60% правильных ответов, после этого открывается следующий |
| 🧪 **Практика** | Анализ стойкости пароля (энтропия, время перебора), генератор паролей на SecureRandom, шифры Цезаря и Виженера, MD5/SHA-1/SHA-256/SHA-512, Base64 |
| ⚡ **Задача дня** | Каждый день новый вопрос и +30 XP |
| 🔥 **Геймификация** | XP и 8 уровней-званий (от «Скрипт-кидди» до «Легенды»), серии дней, 13 достижений |
| 🏆 **Рейтинг** | Локальная лига с соперниками, пьедестал и ваше место |
| 👤 **Профиль** | Статистика, точность ответов, график активности за неделю, закладки, смена аватара и имени |
| 🔐 **Аккаунты** | Регистрация и вход; пароли хранятся как PBKDF2-HMAC-SHA256 со случайной солью |
| 🌗 **Темы** | Тёмная, светлая и системная |
| ℹ️ **О приложении** | Сведения об авторе, преподавателе и технологиях |

## Скриншоты

<p align="center">
  <img src="docs/screenshots/onboarding.png" width="19%">
  <img src="docs/screenshots/home.png" width="19%">
  <img src="docs/screenshots/catalog.png" width="19%">
  <img src="docs/screenshots/course.png" width="19%">
  <img src="docs/screenshots/lesson.png" width="19%">
</p>
<p align="center">
  <img src="docs/screenshots/quiz.png" width="19%">
  <img src="docs/screenshots/result.png" width="19%">
  <img src="docs/screenshots/daily.png" width="19%">
  <img src="docs/screenshots/lab-password.png" width="19%">
  <img src="docs/screenshots/lab-hash.png" width="19%">
</p>
<p align="center">
  <img src="docs/screenshots/rating.png" width="19%">
  <img src="docs/screenshots/profile.png" width="19%">
  <img src="docs/screenshots/achievements.png" width="19%">
  <img src="docs/screenshots/about.png" width="19%">
  <img src="docs/screenshots/light-home.png" width="19%">
</p>

Видео с демонстрацией работы приложения приложено к [релизу](https://github.com/Loimaho/Hexlore/releases/latest).

## Установка

1. Откройте вкладку [Releases](https://github.com/Loimaho/Hexlore/releases/latest) и скачайте `Hexlore-1.0.0.apk`.
2. Разрешите на телефоне установку из этого источника и установите APK.
3. Требуется Android 8.0 (API 26) или новее.

## Технологии

| Слой | Что используется |
|---|---|
| Язык | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, Material Icons Extended, анимации Compose |
| Навигация | Navigation Compose |
| Архитектура | MVVM: `ViewModel` + `StateFlow`, репозиторий, простой DI через `Application` |
| Данные | Room (SQLite) + KSP, `SharedPreferences` для сессии и темы |
| Асинхронность | Kotlin Coroutines и Flow |
| Безопасность | PBKDF2WithHmacSHA256 (120 000 итераций, 16-байтовая соль), `MessageDigest.isEqual`, `SecureRandom` |
| Системное | SplashScreen API, edge-to-edge, адаптивная и монохромная иконка |
| Сборка | Gradle 9.6, AGP 9.4, R8 для релизной сборки |

## Структура проекта

```
app/src/main/java/com/tsitson/hexlore/
├── HexloreApp.kt              # Application, создание БД и репозитория
├── MainActivity.kt            # splash, edge-to-edge, тема
├── BuildInfo.kt               # версия, автор, ссылка на репозиторий
├── data/
│   ├── content/               # модели и каталог курсов (CourseCatalog)
│   ├── db/                    # Room: сущности, DAO, база данных
│   ├── HexRepository.kt       # аккаунты, прогресс, XP, серии, достижения
│   ├── PasswordHasher.kt      # PBKDF2 + соль
│   └── Prefs.kt               # сессия, тема, онбординг
├── domain/
│   ├── Gamification.kt        # уровни, правила XP, достижения
│   └── LabTools.kt            # энтропия, шифры, хеши, генератор
└── ui/
    ├── HexApp.kt              # навигация и нижняя панель
    ├── ViewModels.kt          # MainViewModel, AuthViewModel, QuizViewModel
    ├── components/            # общие composable-компоненты
    ├── screens/               # экраны приложения
    └── theme/                 # цвета, типографика, тема
```

## Сборка из исходников

```bash
git clone https://github.com/Loimaho/Hexlore.git
cd Hexlore
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/
```

Проект также открывается в Android Studio через File → Open. Если файла `keystore.properties` нет, релизная сборка подписывается debug-ключом.

## Автор

**Цицонь Станислав Владимирович** — разработка, дизайн, учебный контент.

Курсовая работа по дисциплине «Разработка мобильных приложений».
Satbayev University, кафедра «Кибербезопасность», 2026.
Преподаватель: Асқар Ә.
