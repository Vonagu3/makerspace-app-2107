package org.makerspace.student

import java.net.URI
import java.nio.file.Files
import kotlinx.serialization.json.*
import kotlin.test.*

class SqlSandboxTest {
    private fun withLesson(test: (LessonApi) -> Unit) {
        val dir = Files.createTempDirectory("sql-lesson")
        try {
            LessonApi(dir.resolve("queue.sqlite"), 0).use(test)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test fun sameRequestInSqlPostmanAndQueue() = withLesson { api ->
        val url = URI("${assertNotNull(api.url)}/requests?id=eq.27").toURL()
        fun compare(quantity: Int) {
            val result = api.executeSql("SELECT * FROM requests WHERE id = 27;")
            assertEquals(listOf("id", "part_name", "quantity", "material_id", "status"), result.columns)
            assertEquals(listOf("27", "Башенка", "$quantity", "2", "review"), result.rows.single())
            val json = Json.parseToJsonElement(url.readText()).jsonArray.single().jsonObject
            assertEquals(result.rows.single(), result.columns.map { json.getValue(it).jsonPrimitive.content })
            assertEquals(quantity, api.load().requests.single { it.id == 27 }.quantity)
        }
        compare(2)
        for (quantity in listOf(5, 2)) {
            val changed = api.executeSql("UPDATE requests SET quantity = $quantity WHERE id = 27;")
            assertEquals(27, changed.updatedId)
            assertEquals("$quantity", changed.rows.single()[changed.columns.indexOf("quantity")])
            compare(quantity)
        }
    }

    @Test fun examplesAndLimits() = withLesson { api ->
        val jobs = api.executeSql("""
            SELECT a.job_id FROM requests r JOIN print_attempts a ON a.request_id = r.id
            JOIN printers p ON p.id = a.printer_id WHERE r.id = 27 ORDER BY a.id;
        """)
        assertEquals(listOf("000081", "000082"), jobs.rows.map { it.single() })
        assertEquals(5, api.executeSql("SELECT * FROM requests WHERE status = 'queued'").rows.size)
        assertTrue(api.executeSql("SELECT * FROM requests WHERE id = 9999").rows.isEmpty())
        val many = api.executeSql("SELECT r.id FROM requests r CROSS JOIN requests")
        assertTrue(many.truncated)
        assertEquals(100, many.rows.size)
        val text = api.executeSql("-- тест\n SELECT 'a;--b' AS value, NULL /* ; */; -- конец")
        assertEquals(listOf("a;--b", "NULL"), text.rows.single())
        val part = api.executeSql("update requests set part_name = 'Кубик ''А''; --' where id = 27")
        assertEquals("Кубик 'А'; --", part.rows.single()[1])
    }

    @Test fun rejectsUnsafeAndInvalidEditsWithoutChangingRows() = withLesson { api ->
        val before = api.load().requests
        for (sql in listOf(
            "", "SELECT * FROM missing", "DROP TABLE requests", "DELETE FROM requests",
            "UPDATE requests SET quantity = 5", "UPDATE requests SET id = 7 WHERE id = 27",
            "UPDATE requests SET quantity = 5 WHERE id = 27 OR 1 = 1",
            "UPDATE requests SET quantity = 5 WHERE id = 27; DELETE FROM requests",
            "UPDATE requests SET quantity = 0 WHERE id = 27",
            "UPDATE requests SET quantity = 2 WHERE id = 9999",
            "UPDATE requests SET status = 'unknown' WHERE id = 27",
            "UPDATE requests SET material_id = 9999 WHERE id = 27",
            "UPDATE requests SET part_name = '${"x".repeat(7000)}' WHERE id = 27",
            "WITH ids AS (SELECT id FROM requests) DELETE FROM requests RETURNING id"
        )) {
            assertFailsWith<IllegalArgumentException>(sql.take(80)) { api.executeSql(sql) }
        }
        assertEquals(before, api.load().requests)
    }
}
