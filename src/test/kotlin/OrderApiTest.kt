package plazma.online.test.project

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class OrderApiTest {
    @Test
    fun `training invoice downloads as a PDF attachment`() = testApplication {
        application { registerRoutes(null) }
        val response = client.get("/materials/invoice-demo.pdf")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(ContentType.Application.Pdf, response.contentType())
        assertEquals("attachment; filename=invoice-demo.pdf", response.headers[HttpHeaders.ContentDisposition])
        val original = checkNotNull(javaClass.getResource("/materials/invoice-demo.pdf")).readBytes()
        assertContentEquals(original, response.body<ByteArray>())
        assertEquals(HttpStatusCode.NotFound, client.get("/materials/order.json").status)
    }

    @Test
    fun `missing database is different from an unknown order`() = testApplication {
        application { registerRoutes(null) }
        val response = client.get("/api/orders/853933")
        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertEquals("""{"error":"database_unavailable"}""", response.bodyAsText())
    }

    @Test
    fun `GET returns the order and preserves missing offer fields in JSON`() = withTestSchema { db, _ ->
        db.migrate()
        testApplication {
            application { registerRoutes(db) }
            val response = client.get("/api/orders/853933")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
            assertEquals("no-store", response.headers[HttpHeaders.CacheControl])
            val order = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            assertEquals("853933", order.getValue("number").jsonPrimitive.content)
            assertEquals("matching", order.getValue("processingStatus").jsonPrimitive.content)
            assertEquals("unpaid", order.getValue("paymentStatus").jsonPrimitive.content)
            assertEquals("RUB", order.getValue("currency").jsonPrimitive.content)
            assertEquals("0000000000", order.getValue("payer").jsonObject.getValue("inn").jsonPrimitive.content)
            assertEquals("DEMO-853933", order.getValue("invoice").jsonObject.getValue("number").jsonPrimitive.content)
            assertEquals(9, order.getValue("processedCount").jsonPrimitive.int)
            assertEquals(10, order.getValue("totalCount").jsonPrimitive.int)
            assertEquals(13_178_600L, order.getValue("totalKopecks").jsonPrimitive.long)

            val items = order.getValue("items").jsonArray.map { it.jsonObject }
            assertEquals((1..10).toList(), items.map { it.getValue("id").jsonPrimitive.int })
            assertEquals(9, items.count { it.getValue("status").jsonPrimitive.content == "matched" })
            assertEquals(1_630_400L, items.first().getValue("lineTotalKopecks").jsonPrimitive.long)
            val pending = items.last()
            assertEquals("pending", pending.getValue("status").jsonPrimitive.content)
            for (field in listOf("supplierName", "supplierSku", "unitPriceKopecks", "lineTotalKopecks", "shippingEta")) {
                assertEquals(JsonNull, pending.getValue(field), field)
            }
        }
    }

    @Test
    fun `demo views keep the original order and invoice independent of the visitor`() = withTestSchema { db, _ ->
        db.migrate()
        testApplication {
            application { registerRoutes(db) }
            val url = "/api/orders/853933"
            val otherVisitor = createClient {}
            val original = Json.parseToJsonElement(otherVisitor.get(url).bodyAsText()).jsonObject
            val received = Json.parseToJsonElement(client.get("$url?demo=received").bodyAsText()).jsonObject
            assertEquals("received", received.getValue("processingStatus").jsonPrimitive.content)
            assertEquals(0, received.getValue("processedCount").jsonPrimitive.int)
            for (field in listOf("invoice", "paymentStatus", "totalKopecks")) {
                assertEquals(JsonNull, received.getValue(field), field)
            }
            val items = received.getValue("items").jsonArray
            assertEquals(10, items.size)
            for (item in items) {
                assertEquals("pending", item.jsonObject.getValue("status").jsonPrimitive.content)
                for (field in listOf("supplierName", "supplierSku", "unitPriceKopecks", "lineTotalKopecks", "shippingEta")) {
                    assertEquals(JsonNull, item.jsonObject.getValue(field), field)
                }
            }

            val ready = Json.parseToJsonElement(client.get("$url?demo=ready").bodyAsText()).jsonObject
            assertEquals("ready", ready.getValue("processingStatus").jsonPrimitive.content)
            for (field in listOf("invoice", "paymentStatus", "totalKopecks", "processedCount")) {
                assertEquals(original.getValue(field), ready.getValue(field), field)
            }
            val offers = ready.getValue("items").jsonArray
            assertEquals(original.getValue("items").jsonArray.take(9), offers.take(9))
            assertEquals("unavailable", offers.last().jsonObject.getValue("status").jsonPrimitive.content)
            assertEquals(JsonNull, offers.last().jsonObject.getValue("lineTotalKopecks"))
            assertEquals(original, Json.parseToJsonElement(otherVisitor.get(url).bodyAsText()).jsonObject)
            assertEquals(HttpStatusCode.BadRequest, client.get("$url?demo=unknown").status)
        }
    }

    @Test
    fun `unknown order returns 404`() = withTestSchema { db, _ ->
        db.migrate()
        testApplication {
            application { registerRoutes(db) }
            val response = client.get("/api/orders/999999")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertEquals("""{"error":"order_not_found"}""", response.bodyAsText())
        }
    }

    @Test
    fun `prices use long arithmetic and distinguish an absent price from zero`() {
        val item = OrderItem(1, "Труба", "Труба ПВХ", "A", 3, "шт.", 1_000_000_001L, null, "matched")
        assertEquals(3_000_000_003L, item.lineTotalKopecks)
        assertEquals(0L, item.copy(unitPriceKopecks = 0).lineTotalKopecks)
        assertNull(item.copy(unitPriceKopecks = null).lineTotalKopecks)
        assertFailsWith<ArithmeticException> { item.copy(unitPriceKopecks = Long.MAX_VALUE) }
    }
}
