package plazma.online.test.project

import kotlinx.serialization.Serializable

@Serializable
internal data class Order(
    val number: String,
    val paymentStatus: String?,
    val currency: String,
    val payer: Payer,
    val invoice: Invoice?,
    val items: List<OrderItem>,
) {
    val totalCount = items.size
    val processedCount = items.count { it.status == "matched" }
    val processingStatus = when {
        items.none { it.status == "pending" } -> "ready"
        processedCount == 0 -> "received"
        else -> "matching"
    }
    val totalKopecks = items.mapNotNull { it.lineTotalKopecks }.reduceOrNull(Math::addExact)

    fun asReceived() = copy(
        invoice = null,
        paymentStatus = null,
        items = items.map {
            it.copy(
                supplierName = null,
                supplierSku = null,
                unitPriceKopecks = null,
                shippingEta = null,
                status = "pending",
            )
        },
    )

    fun asReady() = copy(
        items = items.map { if (it.status == "pending") it.copy(status = "unavailable") else it },
    )
}

@Serializable
internal data class Payer(
    val name: String,
    val inn: String,
    val kpp: String,
    val address: String,
    val email: String,
    val isFictional: Boolean,
    val note: String,
)

@Serializable
internal data class Invoice(
    val number: String,
    val filename: String,
    val isTraining: Boolean,
    val note: String,
) {
    val url = "/materials/$filename"
}

@Serializable
internal data class OrderItem(
    val id: Int,
    val clientName: String,
    val supplierName: String?,
    val supplierSku: String?,
    val quantity: Int,
    val unit: String,
    val unitPriceKopecks: Long?,
    val shippingEta: String?,
    val status: String,
) {
    val lineTotalKopecks = unitPriceKopecks?.let { Math.multiplyExact(it, quantity.toLong()) }
}
