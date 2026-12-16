package org.makerspace.student

import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun main() {
    val cwd = Path.of("").toAbsolutePath()
    val root = if (cwd.fileName.toString() == "composeApp") cwd.parent else cwd
    LessonApi(root.resolve(".lesson/queue.sqlite")).use { api ->
        println("Учебная БД: " + api.file)
        println(api.url?.plus("/requests") ?: "HTTP недоступен. Читаем SQLite напрямую.")
        if (System.getenv("MS2107_CHECK") == "1") {
            val data = api.load()
            println("Заявок: " + data.requests.size + ", запусков: " + data.attempts.size)
            return
        }
        application {
            Window(
                onCloseRequest = ::exitApplication, title = "Мейкерспейс  ·  2107",
                state = rememberWindowState(width = 1040.dp, height = 750.dp)
            ) {
                var data by remember { mutableStateOf<QueueData?>(null) }
                var revision by remember { mutableStateOf(0) }
                var message by remember { mutableStateOf("Открываем учебную базу…") }
                LaunchedEffect(revision) {
                    message = "Читаем очередь…"
                    val result = withContext(Dispatchers.IO) { runCatching { api.load() } }
                    result.onSuccess { data = it; message = it.source }
                        .onFailure { message = "Не удалось обновить очередь. Проверьте таблицы и повторите." }
                }
                App(data, message, runSql = { sql ->
                    withContext(Dispatchers.IO) { api.executeSql(sql) }
                }) { revision++ }
            }
        }
    }
}
