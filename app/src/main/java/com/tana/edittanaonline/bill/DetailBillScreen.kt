package com.tana.edittanaonline.bill

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.text.DecimalFormat

// --- Data classes for this Dialog's specific UI needs ---
private data class ProductTransaction(
    val billId: String,
    val time: String, // From BillDisplayItem.dailyIndexTitle
    val payment: String, // From BillDisplayItem.payment
    val quantity: Double,
    val value: Double
)

private data class SummarizedProduct(
    val productName: String,
    var totalQuantity: Double = 0.0,
    var totalValue: Double = 0.0,
    val transactions: MutableList<ProductTransaction> = mutableListOf()
)


// --- Helper function to transform bills of a certain status into summarized products ---
private fun summarizeProductsForStatus(bills: List<BillDisplayItem>): List<SummarizedProduct> {
    val productMap = mutableMapOf<String, SummarizedProduct>()
    for (bill in bills) { // Iterate through each BILL for the day
        for (item in bill.itemsInBill) { // Iterate through each PRODUCT in the bill
            val productSummary = productMap.getOrPut(item.productName) {
                SummarizedProduct(productName = item.productName)
            }
            productSummary.totalQuantity += item.quantity
            productSummary.totalValue += item.unilineTotal
            productSummary.transactions.add(
                ProductTransaction(
                    billId = bill.id,
                    time = bill.dailyIndexTitle,
                    payment = bill.payment,
                    quantity = item.quantity,
                    value = item.unilineTotal
                )
            )
        }
    }
    return productMap.values.sortedBy { it.productName }
}


@Composable
fun DailyDetailDialog(
    summary: DailyBillSummary?,
    onDismiss: () -> Unit
) {
    if (summary == null || summary.items.isEmpty()) {
        onDismiss()
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(16.dp),
        title = {
            Row {
                Text(summary.items.first().formattedFullDate, Modifier.weight(1f))
                IconButton(onClick = { /* TODO: Implement printing */ }) {
                    Icon(Icons.Default.Print, contentDescription = "พิมพ์")
                }
            }
        },
        text = {
            DailyProductSummaryContent(summary = summary)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ปิด")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyProductSummaryContent(summary: DailyBillSummary) {
    val expandedState = remember { mutableStateMapOf<String, Boolean>() }
    val numberFormatter = remember { DecimalFormat("#,##0.##") }
    val currencyFormatter = remember { DecimalFormat("#,##0") }

    val groupedBills = remember(summary) { summary.items.groupBy { it.status } }
    val statusOrder = listOf("ขาย", "ซื้อ", "จ่าย", "เงิน")

    // Pre-calculate the summarized products for each status and remember the result.
    val productsByStatus = remember(groupedBills) {
        statusOrder.associateWith { status ->
            summarizeProductsForStatus(groupedBills[status] ?: emptyList())
        }
    }

    Column {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(32.dp)) // Alignment for expand icon
            Text("รายการ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("จำนวนรวม", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
            Text("ยอดรวม", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
        }
        Divider()

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            statusOrder.forEach { status ->
                val productsInStatus = productsByStatus[status]

                if (!productsInStatus.isNullOrEmpty()) {
                    val totalAmount = when (status) {
                        "ขาย" -> summary.formattedTotalSell
                        "ซื้อ" -> summary.formattedTotalBuy
                        "จ่าย" -> summary.formattedTotalSpend
                        "เงิน" -> summary.formattedTotalCash
                        else -> ""
                    }

                    stickyHeader {
                        StatusHeader(status = status, totalAmount = totalAmount)
                    }

                    items(productsInStatus, key = { "$status-${it.productName}" }) { product ->
                        ExpandableProductItem(
                            product = product,
                            isExpanded = expandedState[product.productName] ?: false,
                            onToggle = { expandedState[product.productName] = !(expandedState[product.productName] ?: false) },
                            numberFormatter = numberFormatter,
                            currencyFormatter = currencyFormatter
                        )
                        Divider()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusHeader(status: String, totalAmount: String) {
    val color = when (status) {
        "ขาย" -> Color(0xFF00897B)
        "ซื้อ" -> Color(0xFFE53935)
        "จ่าย" -> Color(0xFFFB8C00)
        "เงิน" -> Color(0xFF039BE5)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = status, color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            Text(text = totalAmount, color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ExpandableProductItem(
    product: SummarizedProduct,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    numberFormatter: DecimalFormat,
    currencyFormatter: DecimalFormat
) {
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "product_expansion")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        // Collapsed View
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Expand",
                modifier = Modifier
                    .padding(end = 8.dp)
                    .rotate(rotationAngle)
            )
            Text(product.productName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(numberFormatter.format(product.totalQuantity), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp), textAlign = TextAlign.End)
            Text(currencyFormatter.format(product.totalValue), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp), textAlign = TextAlign.End)
        }

        // Expanded View: Transaction Details
        AnimatedVisibility(visible = isExpanded) {
            Column(modifier = Modifier.padding(top = 12.dp, start = 32.dp, end = 4.dp)) {
                product.transactions.forEach { trx ->
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        Text(trx.time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(
                            text = trx.payment,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (trx.payment == "สด") Color(0xFF4CAF50) else Color(0xFF2196F3),
                            modifier = Modifier.width(40.dp)
                        )
                        Text(
                            text = numberFormatter.format(trx.quantity),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(80.dp),
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = currencyFormatter.format(trx.value),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(90.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

