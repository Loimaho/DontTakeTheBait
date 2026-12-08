<p align="center">
  <img src="docs/banner.png" alt="Hexlore" width="100%">
</p>

# Hexlore

Android-приложение для изучения основ кибербезопасности. Курсовая работа по дисциплине «Разработка мобильных приложений».

## О проекте

Идея простая: учить безопасность понемногу, но каждый день. Материал разбит на короткие уроки по 5-10 минут, после каждого урока идёт квиз. Есть раздел «Практика», где можно самому поиграться с паролями, шифрами и хешами. Чтобы было интереснее возвращаться, добавил опыт (XP), уровни, серии дней, достижения и рейтинг.

Название получилось из двух слов: hex (шестнадцатеричный) и lore (знания).

Приложение работает без интернета. Уроки зашиты в приложение, аккаунты и прогресс хранятся в локальной базе Room.

## Что есть в приложении

- 6 курсов, 23 урока и 94 вопроса: основы ИБ, криптография, сети, веб (OWASP), социальная инженерия, Linux
- квизы с объяснением после каждого ответа; следующий урок открывается, если ответил правильно хотя бы на 60%
- задача дня: один вопрос в день, +30 XP
- практика: проверка стойкости пароля, генератор паролей, шифры Цезаря и Виженера, MD5/SHA-1/SHA-256/SHA-512, Base64
- XP, 8 уровней, серии дней и 13 достижений
- рейтинг (локальная лига с ботами), профиль со статистикой и графиком за неделю, закладки
- регистрация и вход, пароли хранятся в виде хеша PBKDF2 с солью
- тёмная и светлая тема
- раздел «О приложении»

## Скриншоты

<p align="center">
  <img src="docs/screenshots/home.png" width="19%">
  <img src="docs/screenshots/catalog.png" width="19%">
  <img src="docs/screenshots/course.png" width="19%">
  <img src="docs/screenshots/lesson.png" width="19%">
  <img src="docs/screenshots/quiz.png" width="19%">
</p>
<p align="center">
  <img src="docs/screenshots/result.png" width="19%">
  <img src="docs/screenshots/lab-password.png" width="19%">
  <img src="docs/screenshots/rating.png" width="19%">
  <img src="docs/screenshots/profile.png" width="19%">
  <img src="docs/screenshots/light-home.png" width="19%">
</p>

Видео с работой приложения лежит в [релизе](https://github.com/Loimaho/Hexlore/releases/latest).

## Установка

Скачать `Hexlore-1.0.0.apk` из [Releases](https://github.com/Loimaho/Hexlore/releases/latest) и установить (телефон попросит разрешить установку из неизвестных источников). Нужен Android 8.0 или новее.

## Технологии

Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel + StateFlow, Room, Kotlin Coroutines, SplashScreen API. Архитектура MVVM.

## Сборка

Открыть проект в Android Studio и запустить, либо:

```bash
./gradlew assembleDebug
```

## Автор

Цицонь Станислав Владимирович  
Satbayev University, кафедра «Кибербезопасность», 2026  
Преподаватель: Асқар Ә.
