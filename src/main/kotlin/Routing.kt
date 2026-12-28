package plazma.online.test.project

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.server.application.Application
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun Application.configureRouting() {
    routing {
        get("/api/health") {
            call.response.header(HttpHeaders.CacheControl, "no-store")
            call.respondText("""{"status":"ok"}""", ContentType.Application.Json)
        }
        staticResources("/", "web", index = "index.html")
    }
}
