package plazma.online.test.project

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.ResultSet
import javax.sql.DataSource

private const val FIND_ORDER = """
    SELECT o.number, o.payment_status, o.currency,
           o.payer_name, o.payer_inn, o.payer_kpp, o.payer_address,
           o.payer_email, o.payer_is_fictional, o.payer_note,
           o.invoice_number, o.invoice_filename, o.invoice_is_training, o.invoice_note,
           i.item_id, i.client_name, i.supplier_name, i.supplier_sku,
           i.quantity, i.unit, i.unit_price_kopecks, i.shipping_eta, i.status
    FROM orders o
    LEFT JOIN order_items i ON i.order_number = o.number
    WHERE o.number = ?
    ORDER BY i.item_id
"""

internal suspend fun DataSource.findOrder(number: String): Order? = withContext(Dispatchers.IO) {
    connection.use { connection ->
        connection.prepareStatement(FIND_ORDER).use { statement ->
            statement.setString(1, number)
            statement.executeQuery().use { rows ->
                if (rows.next()) rows.readOrder() else null
            }
        }
    }
}

private fun ResultSet.readOrder(): Order {
    val payer = Payer(
        name = getString("payer_name"),
        inn = getString("payer_inn"),
        kpp = getString("payer_kpp"),
        address = getString("payer_address"),
        email = getString("payer_email"),
        isFictional = getBoolean("payer_is_fictional"),
        note = getString("payer_note"),
    )
    val invoice = Invoice(
        number = getString("invoice_number"),
        filename = getString("invoice_filename"),
        isTraining = getBoolean("invoice_is_training"),
        note = getString("invoice_note"),
    )
    return Order(
        number = getString("number"),
        paymentStatus = getString("payment_status"),
        currency = getString("currency"),
        payer = payer,
        invoice = invoice,
        items = buildList {
            do {
                val id = getObject("item_id") as Int? ?: break
                add(readItem(id))
            } while (next())
        },
    )
}

private fun ResultSet.readItem(id: Int) = OrderItem(
    id = id,
    clientName = getString("client_name"),
    supplierName = getString("supplier_name"),
    supplierSku = getString("supplier_sku"),
    quantity = getInt("quantity"),
    unit = getString("unit"),
    unitPriceKopecks = getObject("unit_price_kopecks") as Long?,
    shippingEta = getString("shipping_eta"),
    status = getString("status"),
)
