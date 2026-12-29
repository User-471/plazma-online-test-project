package plazma.online.test.project

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.log
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.sql.SQLException

fun Application.configureRouting() {
    val database = configureDatabase()
    routing {
        get("/api/health") {
            call.response.header(HttpHeaders.CacheControl, "no-store")
            call.respondText("""{"status":"ok"}""", ContentType.Application.Json)
        }
        get("/api/health/db") {
            call.response.header(HttpHeaders.CacheControl, "no-store")
            val available = try {
                database?.checkConnection() == true
            } catch (error: SQLException) {
                call.application.log.warn("PostgreSQL health check failed, SQLState={}", error.sqlState)
                false
            }
            if (available) {
                call.respondText("""{"status":"ok"}""", ContentType.Application.Json)
            } else {
                call.respondText("""{"status":"unavailable"}""", ContentType.Application.Json, HttpStatusCode.ServiceUnavailable)
            }
        }
        staticResources("/", "web", index = "index.html")
    }
}
