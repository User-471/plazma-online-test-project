package plazma.online.test.project

import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.http.content.staticResources
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import java.sql.SQLException
import javax.sql.DataSource

fun Application.configureRouting() {
    registerRoutes(configureDatabase())
}

internal fun Application.registerRoutes(database: DataSource?) {
    install(ContentNegotiation) {
        json(Json { encodeDefaults = true })
    }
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
        get("/api/orders/{number}") {
            call.response.header(HttpHeaders.CacheControl, "no-store")
            if (database == null) return@get call.databaseUnavailable()
            val number = checkNotNull(call.parameters["number"])
            val order = try {
                database.findOrder(number)
            } catch (error: SQLException) {
                call.application.log.warn("Order query failed, SQLState={}", error.sqlState)
                return@get call.databaseUnavailable()
            }
            if (order == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "order_not_found"))
            } else {
                // Демо меняет только ответ на этот запрос. Исходная заявка остаётся в PostgreSQL.
                when (call.request.queryParameters["demo"]) {
                    null -> call.respond(order)
                    "received" -> call.respond(order.asReceived())
                    "ready" -> call.respond(order.asReady())
                    else -> call.respond(HttpStatusCode.BadRequest, mapOf("error" to "unknown_demo"))
                }
            }
        }
        staticResources("/materials", "materials", index = null) {
            modify { resource, call ->
                val attachment = ContentDisposition.Attachment.withParameter(
                    ContentDisposition.Parameters.FileName, resource.path.substringAfterLast('/')
                )
                call.response.header(HttpHeaders.ContentDisposition, attachment.toString())
            }
        }
        staticResources("/", "web", index = "index.html")
    }
}

private suspend fun ApplicationCall.databaseUnavailable() {
    respond(HttpStatusCode.ServiceUnavailable, mapOf("error" to "database_unavailable"))
}
