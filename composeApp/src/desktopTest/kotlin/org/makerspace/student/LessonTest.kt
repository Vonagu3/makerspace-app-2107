package org.makerspace.student

import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import kotlinx.serialization.json.*
import kotlin.test.*

class LessonTest {
    @Test fun liveApiAndPersistentDatabase() {
        val dir = Files.createTempDirectory("queue-test")
        val file = dir.resolve("queue.sqlite")
        try {
            LessonApi(file, 0).use { api ->
                val base = assertNotNull(api.url)
                val data = api.load()
                assertTrue(data.source.contains("HTTP"))
                assertEquals(15, data.requests.size)
                assertEquals(20, data.attempts.size)
                assertEquals(2, data.requests.first { it.id == 27 }.quantity)
                assertEquals(listOf("000081", "000082"), data.attempts.filter { it.requestId == 27 }.map { it.jobId })
                fun get(path: String) = Json.parseToJsonElement(URI("$base/$path").toURL().readText()).jsonArray
                assertEquals(5, get("requests?status=eq.queued").size)
                assertEquals(1, get("requests?id=eq.27").size)
                assertEquals(2, get("print_attempts?request_id=eq.27").size)
                assertEquals(3, get("printers").size)
                assertEquals(5, get("materials").size)
                val post = URI("$base/requests").toURL().openConnection() as HttpURLConnection
                post.requestMethod = "POST"
                assertEquals(405, post.responseCode)
                post.disconnect()
                LessonApi(file, URI(base).port).use { second ->
                    assertNull(second.url)
                    assertEquals(data.requests, second.load().requests)
                }
            }
            LessonApi(file, 0).use { assertEquals(15, it.load().requests.size) }
        } finally { dir.toFile().deleteRecursively() }
    }
}
