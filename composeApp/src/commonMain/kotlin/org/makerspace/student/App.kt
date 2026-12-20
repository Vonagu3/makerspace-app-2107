package org.makerspace.student

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal val ink = Color(0xff172d36)
internal val muted = Color(0xff53666d)
internal val accent = Color(0xffa43e13)
internal val peach = Color(0xffffebdc)

@Composable
fun App(
    data: QueueData?, message: String,
    runSql: suspend (String) -> SqlResult, onRefresh: () -> Unit
) {
    var sqlTab by remember { mutableStateOf(false) }
    val editor = remember { EditorState() }
    val scope = rememberCoroutineScope()
    fun execute() {
        if (editor.busy) return
        val input = editor.sql
        editor.busy = true
        editor.error = null
        editor.result = null
        scope.launch {
            try {
                val result = runSql(input)
                editor.result = result
                if (result.updatedId != null) onRefresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                editor.error = failure.message ?: "Не удалось выполнить запрос."
            } finally {
                editor.busy = false
            }
        }
    }
    var selected by remember { mutableStateOf(27) }
    var onlyQueue by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = lightColorScheme(
        primary = accent, onSurface = ink, surface = Color.White,
        secondaryContainer = peach, onSecondaryContainer = accent
    )) {
        Column(Modifier.fillMaxSize().background(Color(0xfff6f5f0)).padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("МЕЙКЕРСПЕЙС   /   2107     •     УЧЕБНЫЕ ДАННЫЕ", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(if (sqlTab) "SQL-песочница" else "Очередь 3D-печати", color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                SingleChoiceSegmentedButtonRow(Modifier.width(338.dp)) {
                    listOf("Очередь", "SQL-песочница").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = sqlTab == (index == 1),
                            onClick = { sqlTab = index == 1 },
                            shape = SegmentedButtonDefaults.itemShape(index, 2)
                        ) { Text(label) }
                    }
                }
            }
            Text(message, color = muted, fontSize = 13.sp)
            if (sqlTab) {
                SqlPlayground(editor, ::execute)
            } else if (data != null) {
                val rows = if (onlyQueue) data.requests.filter { it.status == "queued" } else data.requests
                val current = rows.find { it.id == selected } ?: rows.firstOrNull()
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(!onlyQueue, { onlyQueue = false }, label = { Text("Все  ·  ${data.requests.size}") })
                    Spacer(Modifier.width(10.dp))
                    FilterChip(onlyQueue, { onlyQueue = true }, label = { Text("Только queued") })
                    Spacer(Modifier.weight(1f))
                    Text("MS-03   /   Счётчик в разработке   ${queueCount(data.requests)}", color = accent, fontSize = 14.sp)
                    Spacer(Modifier.width(14.dp))
                    Button(onClick = onRefresh) { Text("Обновить") }
                }
                Surface(Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color.White) {
                    Column {
                        Row(Modifier.fillMaxWidth().background(ink).padding(16.dp)) {
                            listOf("№" to 0.6f, "Деталь   /   MS-01" to 2f, "Статус   /   MS-02" to 2f, "Код из БД" to 1.2f).forEach { (text, width) ->
                                Text(text, Modifier.weight(width), color = Color.White, fontSize = 13.sp)
                            }
                        }
                        if (rows.isEmpty()) Text("Заявок пока нет", Modifier.padding(20.dp))
                        LazyColumn {
                            items(rows, key = { it.id }) { row ->
                                Row(Modifier.fillMaxWidth().background(if (row.id == current?.id) peach else Color.White)
                                    .clickable { selected = row.id }.padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(row.id.toString(), Modifier.weight(.6f), fontWeight = FontWeight.Bold)
                                    Text(partLabel(row), Modifier.weight(2f))
                                    Text(statusText(row.status), Modifier.weight(2f), color = accent)
                                    Text(row.status, Modifier.weight(1.2f), color = muted, fontSize = 14.sp)
                                }
                                HorizontalDivider(color = Color(0xffecece6))
                            }
                        }
                    }
                }
                if (current != null) {
                    val attempts = data.attempts.filter { it.requestId == current.id }
                    Surface(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = ink,
                        contentColor = Color.White
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) { RequestHeader(current) }
                                RequestStatus(current)
                            }
                            HorizontalDivider(color = Color(0xff496168))
                            attempts.forEach { attempt ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(Modifier.weight(1f)) { AttemptRow(attempt) }
                                    AttemptStatus(attempt)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) { AttemptSummary(attempts) }
                                AttemptTotals(attempts)
                            }
                            Text("Решение о выдаче подтверждает руководитель.", color = Color(0xffcad6d8), fontSize = 13.sp)
                        }
                    }
                }
            } else {
                Button(onClick = onRefresh) { Text("Обновить") }
            }
        }
    }
}
