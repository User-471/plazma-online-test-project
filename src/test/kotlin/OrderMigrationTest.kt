package plazma.online.test.project

import java.sql.Statement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OrderMigrationTest {
    @Test
    fun `empty schema gets the training order and restart preserves changes`() = withTestSchema { db, sql ->
        db.migrate()
        sql.executeQuery("SELECT * FROM orders").use { orders ->
            assertTrue(orders.next())
            assertEquals("853933", orders.getString("number"))
            assertEquals("unpaid", orders.getString("payment_status"))
            assertEquals("DEMO-853933", orders.getString("invoice_number"))
            assertFalse(orders.next())
        }
        checkItems(sql)

        assertEquals(1, sql.executeUpdate("UPDATE orders SET payer_name = 'Проверка перезапуска'"))
        db.migrate()
        sql.executeQuery("SELECT payer_name FROM orders").use { orders ->
            assertTrue(orders.next())
            assertEquals("Проверка перезапуска", orders.getString("payer_name"))
            assertFalse(orders.next())
        }
        checkItems(sql)
    }

    private fun checkItems(sql: Statement) {
        sql.executeQuery("SELECT * FROM order_items ORDER BY item_id").use { items ->
            var total = 0L
            for (id in 1..10) {
                assertTrue(items.next())
                assertEquals(id, items.getInt("item_id"))
                assertEquals("853933", items.getString("order_number"))
                if (id < 10) {
                    assertEquals("matched", items.getString("status"))
                    total += items.getLong("unit_price_kopecks") * items.getInt("quantity")
                } else {
                    assertEquals("pending", items.getString("status"))
                    assertEquals(4, items.getInt("quantity"))
                    assertNull(items.getString("supplier_name"))
                    assertNull(items.getString("supplier_sku"))
                    assertNull(items.getObject("unit_price_kopecks"))
                    assertNull(items.getString("shipping_eta"))
                }
            }
            assertFalse(items.next())
            assertEquals(13_178_600L, total)
        }
    }
}
