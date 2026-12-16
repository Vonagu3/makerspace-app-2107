package org.makerspace.student

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import kotlinx.serialization.json.*

/** База учебного компьютера. Интерфейс и Postman читают одни и те же строки. */
class LessonApi(val file: Path, port: Int = 21070) : AutoCloseable {
    private val jdbc = "jdbc:sqlite:" + file.toAbsolutePath()
    private val sandbox = SqlSandbox(jdbc)
    fun executeSql(sql: String): SqlResult = sandbox.execute(sql)

    private val tables = setOf("requests", "print_attempts", "printers", "materials")
    private val server: HttpServer?
    val url: String? get() = server?.address?.port?.let { "http://127.0.0.1:$it/rest/v1" }

    init {
        Files.createDirectories(file.toAbsolutePath().parent)
        DriverManager.getConnection(jdbc).use { db ->
            db.createStatement().use { st ->
                st.execute("PRAGMA foreign_keys=ON")
                val empty = st.executeQuery("SELECT count(*) FROM sqlite_master WHERE type='table'")
                    .use { it.next(); it.getInt(1) == 0 }
                if (empty) {
                    val sql = checkNotNull(javaClass.getResourceAsStream("/lesson02.sql"))
                        .bufferedReader().use { it.readText() }
                    db.autoCommit = false
                    sql.split(';').filter { it.isNotBlank() }.forEach { st.execute(it) }
                    db.commit()
                }
            }
        }
        server = try {
            HttpServer.create(InetSocketAddress("127.0.0.1", port), 0).apply {
                createContext("/") { exchange -> serve(exchange) }
                start()
            }
        } catch (_: java.io.IOException) {
            null
        }
    }

    private fun rows(table: String): JsonArray {
        require(table in tables)
        return DriverManager.getConnection(jdbc).use { db ->
            db.createStatement().use { st ->
                st.executeQuery("SELECT * FROM $table ORDER BY id").use { rs ->
                    val meta = rs.metaData
                    buildJsonArray {
                        while (rs.next()) addJsonObject {
                            for (i in 1..meta.columnCount) {
                                val name = meta.getColumnName(i)
                                when (val value = rs.getObject(i)) {
                                    is Number -> put(name, value)
                                    else -> put(name, rs.getString(i))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun serve(exchange: HttpExchange) {
        exchange.use { ex ->
            fun reply(code: Int, json: String) {
                val body = json.toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
                ex.responseHeaders.add("Cache-Control", "no-store")
                ex.sendResponseHeaders(code, body.size.toLong())
                ex.responseBody.write(body)
            }
            val uri = ex.requestURI
            val table = uri.path.substringAfter("/rest/v1/", "")
            if (ex.requestMethod != "GET") return reply(405, """{"error":"GET only"}""")
            if (table !in tables || uri.path != "/rest/v1/$table") return reply(404, "{}")
            val result = try { rows(table) } catch (_: java.sql.SQLException) {
                return reply(503, """{"error":"database unavailable"}""")
            }
            if (uri.query.isNullOrEmpty()) return reply(200, result.toString())
            val filter = Regex("""(id|request_id|status)=eq[.]([a-z0-9_]+)""").matchEntire(uri.query)
                ?: return reply(400, """{"error":"expected one eq filter"}""")
            val (key, value) = filter.destructured
            if (result.isNotEmpty() && key !in result.first().jsonObject) return reply(400, "{}")
            reply(200, JsonArray(result.filter { it.jsonObject[key]?.jsonPrimitive?.content == value }).toString())
        }
    }

    private fun fetch(base: String, table: String): JsonArray {
        val conn = URI("$base/$table").toURL().openConnection() as HttpURLConnection
        conn.connectTimeout = 1500
        conn.readTimeout = 2000
        conn.instanceFollowRedirects = false
        return try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            Json.parseToJsonElement(text).jsonArray
        } finally { conn.disconnect() }
    }

    fun load(): QueueData {
        val base = url
        if (base != null) {
            try {
                return decode("HTTP  ·  $base") { fetch(base, it) }
            } catch (_: java.io.IOException) {
                // На занятии можно продолжить даже при запрете локальных соединений.
            }
        }
        return decode("SQLite  ·  локальный HTTP недоступен", ::rows)
    }

    private fun decode(source: String, read: (String) -> JsonArray): QueueData {
        fun JsonObject.number(name: String) = getValue(name).jsonPrimitive.int
        fun JsonObject.text(name: String) = getValue(name).jsonPrimitive.content
        val requests = read("requests").map { row ->
            with(row.jsonObject) { Request(number("id"), text("part_name"), number("quantity"), text("status")) }
        }
        val printers = read("printers").associate { row ->
            with(row.jsonObject) { number("id") to text("code") }
        }
        val attempts = read("print_attempts").map { row ->
            with(row.jsonObject) {
                Attempt(number("request_id"), printers.getValue(number("printer_id")), text("job_id"), text("status"))
            }
        }
        return QueueData(requests, attempts, source)
    }

    override fun close() { server?.stop(0) }
}
