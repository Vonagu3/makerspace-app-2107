# Мейкерспейс

Учебное приложение команды из трёх учеников 7 класса. Руководитель и владелец репозитория — [Николай Иртуганов](https://github.com/Vonagu3).

[Портал проекта](https://www.irtuganov.pro/makerspace-2107/) · [Первое занятие](https://www.irtuganov.pro/makerspace-2107/#lessons) · [Задачи](https://github.com/Vonagu3/makerspace-app-2107/issues) · [Правила работы](CONTRIBUTING.md)

## Состояние первого коммита

Приложение открывает пустое окно. Здесь только настройка Kotlin Multiplatform, Compose Desktop, Gradle wrapper, автоматическая сборка и правила команды. Готовые функции эталонного приложения не перенесены.

Общий экран находится в `commonMain`. Сейчас подключён только Desktop; Android и iOS будут добавлены последующими задачами. База, API, авторизация и принтеры пока не подключены.

## Подготовка

Нужны Git и JDK 17. Gradle отдельно устанавливать не нужно: версия 8.14.3 закреплена в wrapper. Kotlin 2.2.21 и Compose 1.9.0 совпадают с выбранным стеком эталона.

Проверьте `java -version`. IDE и Gradle должны использовать JDK 17; при необходимости задайте `JAVA_HOME` в настройках своей ОС. Для первого урока Android SDK и Xcode не нужны. Первый запуск скачивает зависимости, поэтому выполните его до занятия.

```sh
git clone https://github.com/Vonagu3/makerspace-app-2107.git
cd makerspace-app-2107
```

На macOS/Linux:

```sh
./gradlew :composeApp:run
```

На Windows PowerShell:

```powershell
.\gradlew.bat :composeApp:run
```

Ожидаемый результат — пустое окно «Мейкерспейс» размером 900 × 600. Закрытие окна завершает приложение.

## Где писать код

- `composeApp/src/commonMain/kotlin/org/makerspace/student/App.kt` — общий экран.
- `composeApp/src/commonMain/kotlin/org/makerspace/student/` — папка первых ученических компонентов.
- `composeApp/src/desktopMain/kotlin/org/makerspace/student/Main.kt` — запуск Desktop.

В первом уроке три участника создают `ProjectHeader.kt`, `QueuePlaceholder.kt` и `RequestHint.kt` в общем пакете `org.makerspace.student`. Эти файлы ещё не реализованы. Руководитель соединит компоненты отдельным PR после review.

## Проверка

```sh
./gradlew :composeApp:check :composeApp:desktopJar
```

На Windows используйте `.\gradlew.bat` вместо `./gradlew`. GitHub Actions выполняет сборку на Linux, Windows и macOS. Содержательные тесты добавляем вместе с логикой, которую они проверяют; сейчас проверяется сборка пустого приложения.

В первом PR покажите изменение окна и опишите ручную проверку. Порядок веток, review и приёмки — в [CONTRIBUTING.md](CONTRIBUTING.md).
