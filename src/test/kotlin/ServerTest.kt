package plazma.online.test.project

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class ServerTest {
    @Test
    fun `health check returns a fresh status`() = testApplication {
        configure()
        val response = client.get("/api/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
        assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
        assertEquals("""{"status":"ok"}""", response.bodyAsText())
    }

    @Test
    fun `unknown API path returns 404`() = testApplication {
        configure()
        assertEquals(HttpStatusCode.NotFound, client.get("/api/unknown").status)
    }
}
