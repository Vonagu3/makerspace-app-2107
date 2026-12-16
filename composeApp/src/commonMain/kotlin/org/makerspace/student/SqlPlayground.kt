package org.makerspace.student

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class SqlResult(
    val columns: List<String>,
    val rows: List<List<String>>,
    val truncated: Boolean = false,
    val updatedId: Int? = null
)

private val examples = listOf(
    "Заявка № 27" to "SELECT * FROM requests WHERE id = 27;",
    "Запуски № 27" to """SELECT r.part_name, r.quantity, p.code, a.job_id, a.status
FROM requests r JOIN print_attempts a ON a.request_id = r.id
JOIN printers p ON p.id = a.printer_id WHERE r.id = 27 ORDER BY a.id;""",
    "В очереди" to "SELECT * FROM requests WHERE status = 'queued' ORDER BY id;",
    "По статусам" to "SELECT status, COUNT(*) AS total FROM requests GROUP BY status ORDER BY status;",
    "Поставить 5" to "UPDATE requests SET quantity = 5 WHERE id = 27;",
    "Вернуть 2" to "UPDATE requests SET quantity = 2 WHERE id = 27;"
)

internal class EditorState {
    var sql by mutableStateOf(examples.first().second)
    var result by mutableStateOf<SqlResult?>(null)
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)

    fun edit(text: String) {
        sql = text
        error = null
        result = null
    }
}

@Composable
internal fun ColumnScope.SqlPlayground(editor: EditorState, execute: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val compact = maxHeight < 540.dp || maxWidth < 760.dp
        val minHeight = if (maxWidth < 730.dp) 540.dp else 450.dp
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).height(maxOf(maxHeight, minHeight))) {
            SqlEditor(editor, compact, execute)
        }
        VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@Composable
private fun ColumnScope.SqlEditor(editor: EditorState, compact: Boolean, execute: () -> Unit) {
    val result = editor.result
    val error = editor.error
    val enabled = !editor.busy && editor.sql.isNotBlank()
    Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
    Text("Выбери пример или напиши запрос и нажми «Выполнить». База на этом компьютере.",
        color = muted, fontSize = 14.sp)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy((-6).dp)) {
        examples.forEach { (name, query) ->
            FilterChip(selected = editor.sql == query, enabled = !editor.busy,
                onClick = { editor.edit(query) }, label = { Text(name) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = peach, selectedLabelColor = accent))
        }
    }
    OutlinedTextField(
        value = editor.sql, onValueChange = { editor.edit(it) }, readOnly = editor.busy,
        modifier = Modifier.fillMaxWidth().testTag("sql-input").onPreviewKeyEvent {
            if (it.key == Key.Enter && (it.isCtrlPressed || it.isMetaPressed)) {
                if (it.type == KeyEventType.KeyDown && enabled) execute()
                true
            } else false
        },
        label = { Text("SQL  ·  SQLite") },
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 15.sp),
        minLines = if (compact) 3 else 4, maxLines = if (compact) 3 else 5, shape = RoundedCornerShape(12.dp)
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = execute, enabled = enabled, modifier = Modifier.testTag("execute-sql")) {
            Text(if (editor.busy) "Выполняем…" else "Выполнить")
        }
        Text("Ctrl / ⌘ + Enter", color = muted, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { editor.edit("") }, enabled = !editor.busy) { Text("Очистить") }
    }
    when {
        error != null -> Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("sql-error"))
        result != null -> {
            val summary = when {
                result.updatedId != null -> "Заявка № ${result.updatedId} сохранена. Повтори GET в Postman и проверь очередь."
                result.truncated -> "Показаны первые ${result.rows.size} строк. Для уточнения используй WHERE."
                result.rows.isEmpty() -> "Запрос выполнен. Подходящих строк нет."
                else -> "Результат   /   строк: ${result.rows.size}"
            }
            Text(summary, color = ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("sql-status"))
            Spacer(Modifier.height(8.dp))
            key(result) { ResultGrid(result) }
        }
        !editor.busy -> Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Таблицы   /   requests, print_attempts, printers, materials", fontWeight = FontWeight.SemiBold)
                Text("Для чтения используй SELECT. В requests можно изменить одно поле по номеру заявки.", color = muted)
                Text("Сравни quantity с ответом «Две башенки» в Postman. После опыта верни 2.", color = muted)
            }
        }
    }
}

@Composable
private fun ColumnScope.ResultGrid(result: SqlResult) {
    val horizontal = rememberScrollState()
    val vertical = rememberLazyListState()
    Surface(Modifier.weight(1f).fillMaxWidth().testTag("sql-result"), shape = RoundedCornerShape(14.dp)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val widths = remember(result, maxWidth) {
                val sizes = result.columns.mapIndexed { i, header ->
                    val chars = maxOf(header.length, result.rows.maxOfOrNull { it[i].length } ?: 0)
                    (chars.coerceIn(5, 28) * 9 + 34).dp
                }
                val extra = (maxWidth - sizes.reduce { a, b -> a + b }).coerceAtLeast(0.dp) / sizes.size
                sizes.map { it + extra }
            }
            Column(Modifier.fillMaxSize().padding(bottom = 10.dp).horizontalScroll(horizontal)) {
                Row(Modifier.background(ink)) {
                    result.columns.forEachIndexed { i, name ->
                        Text(name, Modifier.width(widths[i]).padding(12.dp), color = Color.White,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                LazyColumn(state = vertical, modifier = Modifier.weight(1f)) {
                    itemsIndexed(result.rows) { index, cells ->
                        Row(Modifier.background(if (index % 2 == 0) Color.White else peach.copy(alpha = 0.4f))) {
                            cells.forEachIndexed { i, value ->
                                Text(value, Modifier.width(widths[i]).padding(12.dp), color = ink, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(rememberScrollbarAdapter(vertical), Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(top = 42.dp))
            HorizontalScrollbar(rememberScrollbarAdapter(horizontal), Modifier.align(Alignment.BottomCenter).fillMaxWidth())
        }
    }
}
