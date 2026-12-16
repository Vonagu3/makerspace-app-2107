package org.makerspace.student

import org.sqlite.ProgressHandler
import org.sqlite.SQLiteConnection
import org.sqlite.SQLiteLimits
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

private const val ROW_LIMIT = 100
private const val MAX_QUERY_LENGTH = 8000

// Разрешаем менять одно поле одной заявки. Значения связываем через JDBC.
private val edit = Regex(
    """UPDATE\s+requests\s+SET\s+(quantity|status|part_name|material_id)\s*=\s*([0-9]+|'(?:[^']|'')*+')\s+WHERE\s+id\s*=\s*([0-9]+)""",
    RegexOption.IGNORE_CASE
)

internal class SqlSandbox(private val jdbc: String) {
    fun execute(input: String): SqlResult {
        require(input.length <= MAX_QUERY_LENGTH) { "Сократи запрос до $MAX_QUERY_LENGTH символов." }
        val sql = oneStatement(input)
        val change = edit.matchEntire(sql)
        val isRead = Regex("""^(SELECT|WITH)\b""", RegexOption.IGNORE_CASE).containsMatchIn(sql)
        require(isRead || change != null) {
            "Для чтения используй SELECT. Менять можно одно поле заявки, например UPDATE requests SET quantity = 5 WHERE id = 27;"
        }
        try {
            return DriverManager.getConnection(jdbc).use { db ->
                db.createStatement().use { st ->
                    st.execute("PRAGMA busy_timeout=1500")
                    st.execute("PRAGMA foreign_keys=ON")
                    if (isRead) st.execute("PRAGMA query_only=ON")
                }
                (db as SQLiteConnection).apply {
                    setLimit(SQLiteLimits.SQLITE_LIMIT_ATTACHED, 0)
                    setLimit(SQLiteLimits.SQLITE_LIMIT_LENGTH, 256 * 1024)
                    setLimit(SQLiteLimits.SQLITE_LIMIT_COLUMN, 40)
                    setLimit(SQLiteLimits.SQLITE_LIMIT_EXPR_DEPTH, 100)
                }
                val start = System.nanoTime()
                ProgressHandler.setHandler(db, 1000, object : ProgressHandler() {
                    override fun progress() = if (System.nanoTime() - start > 1_500_000_000L) 1 else 0
                })
                if (change == null) read(db, sql) else update(db, change)
            }
        } catch (error: SQLException) {
            val detail = when (error.errorCode) {
                5, 6 -> "База занята. Закрой другой редактор и повтори запрос."
                8 -> "Режим чтения. Для правки используй UPDATE requests с номером заявки."
                9 -> "Запрос занял слишком много времени. Упрости его или добавь LIMIT."
                18 -> "Результат слишком большой. Выбери меньше данных."
                19 -> "Проверь значение. Материал должен существовать, а статус должен входить в список допустимых."
                else -> error.message.orEmpty().take(350)
            }
            throw IllegalArgumentException("SQLite · $detail", error)
        }
    }

    private fun read(db: Connection, sql: String): SqlResult =
        db.prepareStatement(sql).use { statement ->
            statement.executeQuery().use { cursor ->
                val indexes = 1..cursor.metaData.columnCount
                val headers = indexes.map { cursor.metaData.getColumnLabel(it) }
                val rows = buildList {
                    while (size < ROW_LIMIT && cursor.next()) {
                        add(indexes.map { column ->
                            when (val value = cursor.getObject(column)) {
                                null -> "NULL"
                                is ByteArray -> "BLOB · ${value.size} байт"
                                else -> value.toString().let { if (it.length > 300) it.take(300) + "…" else it }
                            }
                        })
                    }
                }
                SqlResult(headers, rows, truncated = rows.size == ROW_LIMIT && cursor.next())
            }
        }

    private fun update(db: Connection, match: MatchResult): SqlResult {
        val (field, literal, number) = match.destructured
        val id = number.toIntOrNull() ?: errorInput("Проверь номер заявки.")
        val column = field.lowercase()
        val value = if (column == "quantity" || column == "material_id") {
            literal.toIntOrNull()?.takeIf { it > 0 } ?: errorInput("Нужно положительное целое число.")
        } else {
            require(literal.startsWith("'")) { "Текст записывай в одинарных кавычках." }
            literal.drop(1).dropLast(1).replace("''", "'").also {
                require(it.isNotBlank() && it.length <= 100) { "Введи текст от 1 до 100 символов." }
            }
        }
        db.autoCommit = false
        try {
            db.prepareStatement("UPDATE requests SET $column = ? WHERE id = ?").use { st ->
                st.setObject(1, value)
                st.setInt(2, id)
                require(st.executeUpdate() == 1) { "Заявка № $id не найдена. Изменений нет." }
            }
            val result = read(db, "SELECT * FROM requests WHERE id = $id")
            db.commit()
            return result.copy(updatedId = id)
        } catch (failure: Exception) {
            db.rollback()
            throw failure
        }
    }
}

private fun errorInput(message: String): Nothing = throw IllegalArgumentException(message)

// Разбираем разделители вне строк, имён и комментариев, чтобы не выполнить
// первую часть случайно вставленного набора запросов.
private fun oneStatement(input: String): String {
    val text = StringBuilder()
    var i = 0
    var ended = false
    while (i < input.length) {
        val ch = input[i]
        when {
            input.startsWith("--", i) -> {
                i = input.indexOf('\n', i + 2).let { if (it == -1) input.length else it }
                text.append(' ')
            }
            input.startsWith("/*", i) -> {
                val end = input.indexOf("*/", i + 2)
                require(end != -1) { "Закрой комментарий символами */." }
                i = end + 2
                text.append(' ')
            }
            ch.isWhitespace() -> { text.append(ch); i++ }
            ended -> errorInput("Выполняй по одному запросу за раз.")
            ch == ';' -> { ended = true; i++ }
            ch in "'\"`[" -> {
                val close = if (ch == '[') ']' else ch
                val end = input.indexOf(close, i + 1)
                require(end != -1) { "Проверь кавычки и скобки в запросе." }
                text.append(input, i, end + 1)
                i = end + 1
            }
            else -> { text.append(ch); i++ }
        }
    }
    return text.toString().trim().also { require(it.isNotEmpty()) { "Введи SQL-запрос." } }
}
