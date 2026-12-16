# Мейкерспейс · очередь 3D-печати

[Занятие 02](https://www.irtuganov.pro/makerspace-2107/#lessons/2) · [Общая схема БД](https://github.com/Vonagu3/makerspace-app-2107/issues/10) · [Как работать с Git](CONTRIBUTING.md)

## Запуск

Нужны Git и JDK 17. Gradle уже в проекте. Первому запуску нужен интернет для загрузки зависимостей. Проверь версию командой `java -version`.

```sh
git clone https://github.com/Vonagu3/makerspace-app-2107.git
cd makerspace-app-2107
```

| Система | Проверка | Открыть приложение |
|---|---|---|
| Windows · PowerShell | `.\run.bat --check` | `.\run.bat` |
| macOS / Linux | `./run.sh --check` | `./run.sh` |

Если проект уже есть, сначала проверь `git status`. При чистом рабочем дереве перейди на main и выполни `git pull --ff-only`. Если уже есть своя работа, сохрани её в своей ветке. По истечении пяти минут без запуска продолжай в паре на компьютере товарища.

### Как посмотреть данные

Сначала выбери № 27. Внизу две строки истории заказа — запуски 000081 и 000082. В № 28 две отмены и один завершённый запуск одной и той же детали. Подумай, можно ли выдать заказ по одному полю статуса.

Приложение при первом открытии создаёт файл `.lesson/queue.sqlite` в папке проекта. Внутри 3 принтера, 5 материалов, 15 заявок и 20 запусков. Заявки вымышлены. Для примеров № 27 и 28 использованы коды и статусы архивных печатей FullHeat. Связь с заказами придумана для урока. [Начальные данные](composeApp/src/desktopMain/resources/lesson02.sql) · [Запросы SQL](lesson/queries.sql).

Приложение само открывает локальный HTTP API только для чтения. Пока окно открыто, импортируй [коллекцию Postman](lesson/Makerspace.postman_collection.json) или открой в браузере три адреса.

- [Одна заявка](http://127.0.0.1:21070/rest/v1/requests?id=eq.27)
- [Её запуски](http://127.0.0.1:21070/rest/v1/print_attempts?request_id=eq.27)
- [Только очередь](http://127.0.0.1:21070/rest/v1/requests?status=eq.queued)

Путь к файлу SQLite появится в терминале. Открой его в просмотрщике SQLite и выполни запрос из файла. Сравни `quantity` с JSON и полем `request.quantity` в Kotlin. После локального изменения данных нажми «Обновить». Если порт 21070 занят, приложение читает SQLite напрямую. Для демонстрации API закрой вторую копию программы и запусти снова.

[Отдельный сценарий для Supabase](lesson/supabase.sql) предназначен руководителю для одноразового развёртывания в пустом учебном проекте. Обычный запуск работает локально без ключей. Для проверки проекта выполни `./gradlew :composeApp:check` или `.\gradlew.bat :composeApp:check` в PowerShell.

## Файлы учеников

| Задание | Что изменять |
|---|---|
| [MS-01 · Название детали и количество](https://github.com/Vonagu3/makerspace-app-2107/issues/11) | [PartLabel.kt](composeApp/src/commonMain/kotlin/org/makerspace/student/PartLabel.kt) |
| [MS-02 · Подписи статусов](https://github.com/Vonagu3/makerspace-app-2107/issues/12) | [StatusText.kt](composeApp/src/commonMain/kotlin/org/makerspace/student/StatusText.kt) |
| [MS-03 · Сколько заявок ждёт печати](https://github.com/Vonagu3/makerspace-app-2107/issues/13) | [QueueCount.kt](composeApp/src/commonMain/kotlin/org/makerspace/student/QueueCount.kt) |

Все три функции уже вызываются из интерфейса. В начальной версии стоят заготовки. Договоритесь о ролях. Создай свою ветку, например `git switch -c feature/11-first` для задачи № 11. Измени свой файл, сохрани, закрой окно и запусти снова. Покажи два примера. В конце проверь `git diff`, добавь свой файл через `git add` и сделай коммит. Отправить ветку и открыть PR можно после подключения к команде.

Стартовая инфраструктура и демонстрационные данные подготовлены руководителем. Работа каждого участника начинается с его собственного изменения.
