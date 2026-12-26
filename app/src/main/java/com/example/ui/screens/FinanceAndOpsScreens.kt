package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.buildInvoiceText
import com.example.core.copyToClipboard
import com.example.core.formatDate
import com.example.core.formatInr
import com.example.core.generateInvoicePdf
import com.example.core.normalizeModel
import com.example.core.normalizePhone
import com.example.core.openDialer
import com.example.core.openWhatsApp
import com.example.core.printPdfFile
import com.example.core.saveCompressedImage
import com.example.core.shareFile
import com.example.core.startOfDayMillis
import com.example.core.startOfMonthMillis
import com.example.core.startOfWeekMillis
import com.example.core.startOfYearMillis
import com.example.data.model.Customer
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.ReminderRecord
import com.example.data.model.ReminderType
import com.example.data.model.RepairVideo
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.CompactBrandBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.ParticleDissolveItem
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import kotlinx.coroutines.launch

// SCREEN 10 — BUSINESS ANALYTICS (Revenue vs Net Profit clearly separated)
@Composable
fun AnalyticsScreen(
    jobs: List<ServiceJob>,
    parts: List<SparePart>,
    expenses: List<ExpenseRecord>,
    onBack: () -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var range by remember { mutableStateOf("MONTH") }

    val startMillis = remember(range) {
        when (range) {
            "DAY" -> startOfDayMillis()
            "WEEK" -> startOfWeekMillis()
            "MONTH" -> startOfMonthMillis()
            else -> startOfYearMillis()
        }
    }
    val scopedJobs = remember(jobs, startMillis) { jobs.filter { it.jobDateMillis >= startMillis } }
    val scopedExpenses = remember(expenses, startMillis) { expenses.filter { it.expenseDateMillis >= startMillis } }

    val serviceIncome = scopedJobs.sumOf { it.serviceAmount }
    val spareSales = scopedJobs.sumOf { it.sparePartsTotal }
    val discounts = scopedJobs.sumOf { it.discount }
    val totalRevenue = (serviceIncome + spareSales - discounts).coerceAtLeast(0.0)
    val pendingPayments = jobs.sumOf { it.pendingAmount.coerceAtLeast(0.0) }

    // Purchase cost of parts actually used in jobs (avoids double-counting inventory purchases logged as expenses)
    val partsCostMap = remember(parts) { parts.associateBy({ it.id }, { it.purchasePrice }) }
    val cogsPurchaseCost = scopedJobs.sumOf { j ->
        j.spareParts.sumOf { sp -> (partsCostMap[sp.partId] ?: 0.0) * sp.qty }
    }
    val operatingExpenses = scopedExpenses.filter { !it.inventoryPurchase }.sumOf { it.amount }
    val inventoryRestockSpend = scopedExpenses.filter { it.inventoryPurchase }.sumOf { it.amount }
    val netProfit = totalRevenue - cogsPurchaseCost - operatingExpenses

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Business Analytics", subtitle = "Revenue ≠ Profit", onBack = onBack)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("DAY" to "Daily", "WEEK" to "Weekly", "MONTH" to "Monthly", "YEAR" to "Yearly").forEach { (k, lbl) ->
                val isSelected = range == k
                FilterChip(
                    selected = isSelected,
                    onClick = { range = k },
                    label = { Text(lbl, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                    colors = neonChipColors(),
                    border = neonChipBorder(isSelected)
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(Modifier.weight(1f), neonAccent = true) {
                        Text("Total Revenue", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                        Text(formatInr(totalRevenue), style = MaterialTheme.typography.headlineSmall, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                    }
                    GlassCard(Modifier.weight(1f), neonAccent = true) {
                        Text("Net Profit", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                        Text(formatInr(netProfit), style = MaterialTheme.typography.headlineSmall, color = if (netProfit >= 0) extras.priceGreen else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Revenue vs Costs Breakdown", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    SimpleBarChart(
                        labels = listOf("Service", "Parts", "COGS", "OpEx", "Profit"),
                        values = listOf(
                            serviceIncome.toFloat(),
                            spareSales.toFloat(),
                            cogsPurchaseCost.toFloat(),
                            operatingExpenses.toFloat(),
                            netProfit.coerceAtLeast(0.0).toFloat()
                        ),
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            extras.info,
                            extras.warning,
                            MaterialTheme.colorScheme.error,
                            extras.success
                        )
                    )
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    MetricRow("Service Income", formatInr(serviceIncome), MaterialTheme.colorScheme.primary)
                    MetricRow("Spare Parts Sales", formatInr(spareSales), MaterialTheme.colorScheme.primary)
                    MetricRow("Discounts Given", "-${formatInr(discounts)}", extras.warning)
                    MetricRow("Parts Purchase Cost (COGS)", "-${formatInr(cogsPurchaseCost)}", MaterialTheme.colorScheme.error)
                    MetricRow("Operating Expenses (non-stock)", "-${formatInr(operatingExpenses)}", MaterialTheme.colorScheme.error)
                    MetricRow("Inventory Restock Spend (tracked separately)", formatInr(inventoryRestockSpend), MaterialTheme.colorScheme.onSurfaceVariant)
                    MetricRow("All-time Pending Payments", formatInr(pendingPayments), extras.warning)
                }
            }
            item { BrandCreditFooter() }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalHappyHomeExtras.current.subtitleIce, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

// SCREEN 11 — UNIVERSAL SMART SEARCH
@Composable
fun UniversalSearchScreen(
    customers: List<Customer>,
    jobs: List<ServiceJob>,
    parts: List<SparePart>,
    videos: List<RepairVideo>,
    onBack: () -> Unit,
    onOpenCustomer: (String) -> Unit,
    onOpenInvoice: (ServiceJob) -> Unit,
    onOpenSpareParts: () -> Unit,
    onOpenVideos: () -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var query by remember { mutableStateOf("") }
    val tokens = remember(query) {
        query.trim().lowercase().split(Regex("[\\s+]+")).filter { it.isNotBlank() }
    }

    fun matchesAll(haystack: String): Boolean {
        if (tokens.isEmpty()) return false
        val low = haystack.lowercase()
        val norm = normalizeModel(low)
        return tokens.all { tok ->
            val nt = normalizeModel(tok)
            val pt = normalizePhone(tok)
            low.contains(tok) || (nt.isNotBlank() && norm.contains(nt)) || (pt.length >= 4 && low.contains(pt))
        }
    }

    val matchedCustomers = remember(customers, tokens) {
        customers.filter { matchesAll("${it.name} ${it.phone} ${it.normalizedPhone} ${it.alternatePhone} ${it.address} ${it.village} ${it.mandal} ${it.district} ${it.notes}") }
    }
    val matchedJobs = remember(jobs, tokens) {
        jobs.filter {
            matchesAll("${it.jobCode} ${it.customerName} ${it.customerPhone} ${it.normalizedPhone} ${it.alternatePhone} ${it.address} ${it.village} ${it.mandal} ${it.district} ${it.applianceType} ${it.brand} ${it.modelNumber} ${it.normalizedModel} ${it.serialNumber} ${it.errorCode} ${it.problemDescription} ${it.diagnosis} ${it.repairNotes} ${it.warrantyDetails} ${it.spareParts.joinToString(" ") { p -> p.partName }}")
        }
    }
    val matchedParts = remember(parts, tokens) {
        parts.filter { matchesAll("${it.name} ${it.brand} ${it.modelNumber} ${it.normalizedModel} ${it.partCode} ${it.applianceType} ${it.specifications}") }
    }
    val matchedVideos = remember(videos, tokens) {
        videos.filter { matchesAll("${it.title} ${it.brand} ${it.modelNumber} ${it.errorCode} ${it.sparePartName} ${it.applianceType}") }
    }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Universal Smart Search", subtitle = "Multi-term • TE/EN • +91 • Models", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Try: LG Naidupeta E1 or Samsung 4E", color = extras.subtitleIce.copy(alpha = 0.7f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = neonTextFieldColors(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tokens.isEmpty()) {
                item { EmptyStatePanel("Search everything at once", "Combine words like 'Ramesh AC', 'LG E1 Naidupeta', or paste a phone/model number with hyphens or +91.") }
            }
            if (matchedCustomers.isNotEmpty()) {
                item { Text("Customers (${matchedCustomers.size})", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold) }
                items(matchedCustomers, key = { "c_${it.id}" }) { c ->
                    GlassCard(onClick = { onOpenCustomer(c.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                        Text("${c.phone} • ${c.village} ${c.mandal}".trim(), style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                }
            }
            if (matchedJobs.isNotEmpty()) {
                item { Text("Service Jobs (${matchedJobs.size})", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold) }
                items(matchedJobs, key = { "j_${it.id}" }) { j ->
                    GlassCard(onClick = { onOpenInvoice(j) }, modifier = Modifier.fillMaxWidth()) {
                        Text("${j.jobCode} • ${j.customerName}", style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                        Text("${j.brand} ${j.applianceType} ${j.modelNumber} (${j.errorCode})".trim(), style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                }
            }
            if (matchedParts.isNotEmpty()) {
                item { Text("Spare Parts (${matchedParts.size})", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold) }
                items(matchedParts, key = { "p_${it.id}" }) { p ->
                    GlassCard(onClick = onOpenSpareParts, modifier = Modifier.fillMaxWidth()) {
                        Text("${p.name} (${p.brand})", style = MaterialTheme.typography.titleSmall, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                        Text("${p.partCode} • Qty ${p.quantity} • MRP ${formatInr(p.mrp)}", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                }
            }
            if (matchedVideos.isNotEmpty()) {
                item { Text("Videos (${matchedVideos.size})", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold) }
                items(matchedVideos, key = { "v_${it.id}" }) { v ->
                    GlassCard(onClick = onOpenVideos, modifier = Modifier.fillMaxWidth()) {
                        Text(v.title, style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                        Text("${v.platform} • ${v.brand} ${v.errorCode}".trim(), style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                }
            }
            if (tokens.isNotEmpty() && matchedCustomers.isEmpty() && matchedJobs.isEmpty() && matchedParts.isEmpty() && matchedVideos.isEmpty()) {
                item { EmptyStatePanel("No matching records", "Try fewer terms or check spelling.") }
            }
            item { BrandCreditFooter() }
        }
    }
}

// SCREEN 12 — PROFESSIONAL INVOICE
@Composable
fun InvoiceScreen(
    selectedJob: ServiceJob?,
    allJobs: List<ServiceJob>,
    onSelectJob: (ServiceJob) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalHappyHomeExtras.current
    val job = selectedJob ?: allJobs.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Professional Invoice", onBack = onBack)
        if (job == null) {
            EmptyStatePanel("No invoices available", "Create a service job to generate branded invoices.", modifier = Modifier.padding(16.dp))
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (allJobs.size > 1) {
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        allJobs.take(12).forEach { j ->
                            val isSelected = j.id == job.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectJob(j) },
                                label = { Text(j.invoiceNumber.ifBlank { j.jobCode }, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                                colors = neonChipColors(),
                                border = neonChipBorder(isSelected)
                            )
                        }
                    }
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp, neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "HAPPY HOME",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            shadow = if (extras.isDark) Shadow(
                                color = extras.neonPinkGlow,
                                offset = Offset(0f, 0f),
                                blurRadius = 16f
                            ) else null
                        ),
                        color = extras.neonPink,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Your Complete Appliance Service Management Hub.", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Column {
                            Text("Invoice: ${job.invoiceNumber.ifBlank { job.jobCode }}", style = MaterialTheme.typography.titleSmall, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                            Text("Date: ${formatDate(job.jobDateMillis)}", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                        }
                        StatusPill(job.paymentStatus, if (job.paymentStatus == "PAID") extras.priceGreen else extras.warning, if (job.paymentStatus == "PAID") extras.successContainer else extras.warningContainer)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Customer: ${job.customerName}", style = MaterialTheme.typography.titleMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                    Text(job.customerPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    val addr = listOf(job.address, job.village, job.mandal, job.district).filter { it.isNotBlank() }.joinToString(", ")
                    if (addr.isNotBlank()) Text(addr, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    Spacer(Modifier.height(10.dp))
                    Text("${job.applianceType} • ${job.brand} ${job.modelNumber} ${if (job.errorCode.isNotBlank()) "(${job.errorCode})" else ""}".trim(), style = MaterialTheme.typography.bodyMedium, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                    if (job.problemDescription.isNotBlank()) Text("Problem: ${job.problemDescription}", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    if (job.repairNotes.isNotBlank()) Text("Repair: ${job.repairNotes}", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    Spacer(Modifier.height(10.dp))
                    Text("Spare Parts", style = MaterialTheme.typography.titleSmall, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    if (job.spareParts.isEmpty()) Text("No spare parts used", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                    job.spareParts.forEach { p ->
                        MetricRow("${p.partName} × ${p.qty}", formatInr(p.price * p.qty), MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    MetricRow("Spare Parts Total", formatInr(job.sparePartsTotal), MaterialTheme.colorScheme.onSurface)
                    MetricRow("Service Charge", formatInr(job.serviceAmount), MaterialTheme.colorScheme.onSurface)
                    if (job.discount > 0) MetricRow("Discount", "-${formatInr(job.discount)}", extras.warning)
                    MetricRow("Grand Total", formatInr(job.grandTotal), extras.priceGreen)
                    MetricRow("Paid Amount", formatInr(job.paidAmount), extras.priceGreen)
                    MetricRow("Pending Amount", formatInr(job.pendingAmount), if (job.pendingAmount > 0) MaterialTheme.colorScheme.error else extras.priceGreen)
                    if (job.warrantyDetails.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Warranty: ${job.warrantyDetails}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(12.dp))
                    CompactBrandBadge()
                }
            }
            item {
                val msg = remember(job) { buildInvoiceText(job) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { openWhatsApp(context, job.customerPhone, msg) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("WhatsApp")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            generateInvoicePdf(context, job)?.let { pdf ->
                                shareFile(context, pdf, "application/pdf", "Share HAPPY HOME Invoice PDF")
                            }
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("PDF")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            generateInvoicePdf(context, job)?.let { pdf ->
                                printPdfFile(context, pdf, "HAPPY_HOME_${job.jobCode}")
                            }
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("Print")
                    }
                    OutlinedButton(onClick = { copyToClipboard(context, "Invoice", msg) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("Copy")
                    }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}

// SCREEN 13 — PAYMENT HISTORY
@Composable
fun PaymentsScreen(
    payments: List<PaymentRecord>,
    jobs: List<ServiceJob>,
    onRecordPayment: (PaymentRecord, ServiceJob?) -> Unit,
    onBack: () -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.secondary) {
                Icon(Icons.Default.Add, contentDescription = "Record Payment")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(title = "Payment History", subtitle = "${payments.size} transactions", onBack = onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(payments.sortedByDescending { it.paymentDateMillis }, key = { it.id }) { p ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.customerName, style = MaterialTheme.typography.titleMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                                Text("${p.invoiceNumber.ifBlank { "Ledger" }} • ${formatDate(p.paymentDateMillis)}", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatInr(p.amount), style = MaterialTheme.typography.titleMedium, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                                StatusPill(p.method, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            }
                        }
                        if (p.notes.isNotBlank()) Text(p.notes, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    if (showAdd) {
        var selectedJob by remember { mutableStateOf(jobs.firstOrNull { it.pendingAmount > 0 } ?: jobs.firstOrNull()) }
        var amount by remember { mutableStateOf(selectedJob?.pendingAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
        var method by remember { mutableStateOf("UPI") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        jobs.take(10).forEach { j ->
                            FilterChip(selected = selectedJob?.id == j.id, onClick = {
                                selectedJob = j
                                if (j.pendingAmount > 0) amount = j.pendingAmount.toString()
                            }, label = { Text(j.customerName.take(14)) })
                        }
                    }
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(selected = method == m.name, onClick = { method = m.name }, label = { Text(m.labelEn) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes / UTR") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val target = selectedJob
                    if (amt > 0 && target != null) {
                        onRecordPayment(
                            PaymentRecord(
                                jobId = target.id,
                                invoiceNumber = target.invoiceNumber.ifBlank { target.jobCode },
                                customerId = target.customerId,
                                customerName = target.customerName,
                                amount = amt,
                                method = method,
                                notes = notes.trim()
                            ),
                            target
                        )
                        showAdd = false
                    }
                }) { Text("Save Payment") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

// SCREEN 14 — WARRANTY & FOLLOW-UP CENTER
@Composable
fun WarrantyCenterScreen(
    jobs: List<ServiceJob>,
    reminders: List<ReminderRecord>,
    onSaveReminder: (ReminderRecord) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val extras = LocalHappyHomeExtras.current
    val now = System.currentTimeMillis()
    var tab by remember { mutableStateOf("REMINDERS") }
    var showAdd by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ReminderRecord?>(null) }
    val dissolvingIds = remember { mutableStateListOf<String>() }
    val hiddenIds = remember { mutableStateListOf<String>() }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, contentDescription = "Add Reminder")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(title = "Warranty & Follow-Up", onBack = onBack)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "REMINDERS" to "Reminders (${reminders.count { !it.completed && it.id !in hiddenIds }})",
                    "ACTIVE" to "Active",
                    "EXPIRING" to "Expiring",
                    "EXPIRED" to "Expired"
                ).forEach { (k, lbl) ->
                    val isSelected = tab == k
                    FilterChip(
                        selected = isSelected,
                        onClick = { tab = k },
                        label = { Text(lbl, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                        colors = neonChipColors(),
                        border = neonChipBorder(isSelected)
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tab == "REMINDERS") {
                    items(reminders.filter { it.id !in hiddenIds }.sortedBy { it.dueDateMillis }, key = { it.id }) { rem ->
                        val overdue = !rem.completed && rem.dueDateMillis < now
                        val isDissolving = rem.id in dissolvingIds
                        ParticleDissolveItem(
                            itemKey = rem.id,
                            isDissolving = isDissolving,
                            onDissolved = {
                                if (rem.id !in hiddenIds) hiddenIds.add(rem.id)
                                dissolvingIds.remove(rem.id)
                                onDeleteReminder(rem.id)
                            },
                            modifier = Modifier.animateItem()
                        ) {
                        GlassCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, style = MaterialTheme.typography.titleSmall, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                                    Text("${rem.customerName} • Due ${formatDate(rem.dueDateMillis)}", style = MaterialTheme.typography.labelSmall, color = if (overdue) MaterialTheme.colorScheme.error else extras.subtitleIce)
                                }
                                StatusPill(
                                    if (rem.completed) "DONE" else if (overdue) "OVERDUE" else rem.type,
                                    if (rem.completed) extras.priceGreen else if (overdue) MaterialTheme.colorScheme.error else extras.warning,
                                    if (rem.completed) extras.successContainer else if (overdue) MaterialTheme.colorScheme.errorContainer else extras.warningContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.End, Alignment.CenterVertically) {
                                if (rem.customerPhone.isNotBlank()) {
                                    IconButton(onClick = { openDialer(context, rem.customerPhone) }, enabled = !isDissolving) { Icon(Icons.Default.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary) }
                                    IconButton(onClick = { openWhatsApp(context, rem.customerPhone, "Hello ${rem.customerName}, reminder from HAPPY HOME: ${rem.title}") }, enabled = !isDissolving) { Icon(Icons.Default.Chat, contentDescription = "WhatsApp", tint = extras.priceGreen) }
                                }
                                IconButton(onClick = { onSaveReminder(rem.copy(completed = !rem.completed)) }, enabled = !isDissolving) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Complete", tint = if (rem.completed) extras.priceGreen else extras.subtitleIce)
                                }
                                IconButton(onClick = { deleteCandidate = rem }, enabled = !isDissolving) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                        }
                    }
                } else {
                    val filteredW = jobs.filter { j ->
                        if (j.warrantyExpiryMillis <= 0L) return@filter false
                        val diff = j.warrantyExpiryMillis - now
                        when (tab) {
                            "ACTIVE" -> diff > 14 * 86_400_000L
                            "EXPIRING" -> diff in 0..(14 * 86_400_000L)
                            else -> diff < 0
                        }
                    }
                    if (filteredW.isEmpty()) item { EmptyStatePanel("No warranties in this category", "Warranty dates are calculated automatically from service job warranty days.") }
                    items(filteredW, key = { it.id }) { j ->
                        GlassCard(Modifier.fillMaxWidth()) {
                            Text("${j.customerName} — ${j.brand} ${j.applianceType}", style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.SemiBold)
                            Text("Expires: ${formatDate(j.warrantyExpiryMillis)} • ${j.warrantyDetails}", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                        }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var custName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("FOLLOW_UP") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(custName, { custName = it }, label = { Text("Customer Name") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderType.entries.forEach { t ->
                            FilterChip(selected = type == t.name, onClick = { type = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveReminder(ReminderRecord(title = title.trim(), customerName = custName.trim(), customerPhone = phone.trim(), type = type, dueDateMillis = now + 86_400_000L))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
    deleteCandidate?.let { rem ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Reminder?") },
            text = { Text("Remove \"${rem.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    if (rem.id !in dissolvingIds) dissolvingIds.add(rem.id)
                    deleteCandidate = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}

// SCREEN 15 — BUSINESS EXPENSE MANAGER
@Composable
fun ExpensesScreen(
    expenses: List<ExpenseRecord>,
    onSaveExpense: (ExpenseRecord) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onBack: () -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var showAdd by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ExpenseRecord?>(null) }
    val dissolvingIds = remember { mutableStateListOf<String>() }
    val hiddenIds = remember { mutableStateListOf<String>() }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.error) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(title = "Business Expenses", subtitle = "Non-stock: ${formatInr(expenses.filter { !it.inventoryPurchase && it.id !in hiddenIds }.sumOf { it.amount })}", onBack = onBack)
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(expenses.filter { it.id !in hiddenIds }.sortedByDescending { it.expenseDateMillis }, key = { it.id }) { e ->
                    val isDissolving = e.id in dissolvingIds
                    ParticleDissolveItem(
                        itemKey = e.id,
                        isDissolving = isDissolving,
                        onDissolved = {
                            if (e.id !in hiddenIds) hiddenIds.add(e.id)
                            dissolvingIds.remove(e.id)
                            onDeleteExpense(e.id)
                        },
                        modifier = Modifier.animateItem()
                    ) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ExpenseCategory.fromRaw(e.category).labelEn, style = MaterialTheme.typography.titleMedium, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                                Text(formatDate(e.expenseDateMillis) + if (e.inventoryPurchase) " • Inventory Restock" else "", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            }
                            Text(formatInr(e.amount), style = MaterialTheme.typography.titleMedium, color = if (e.inventoryPurchase) extras.warning else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { deleteCandidate = e }, enabled = !isDissolving) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                        }
                        if (e.notes.isNotBlank()) Text(e.notes, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    deleteCandidate?.let { exp ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Expense?") },
            text = { Text("Remove ${ExpenseCategory.fromRaw(exp.category).labelEn} (${formatInr(exp.amount)})?") },
            confirmButton = {
                Button(onClick = {
                    if (exp.id !in dissolvingIds) dissolvingIds.add(exp.id)
                    deleteCandidate = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }

    if (showAdd) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var category by remember { mutableStateOf("PETROL") }
        var amount by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var invPurchase by remember { mutableStateOf(false) }
        var receiptPath by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch { saveCompressedImage(context, uri)?.let { receiptPath = it } }
        }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { c ->
                            FilterChip(selected = category == c.name, onClick = {
                                category = c.name
                                invPurchase = c.name == "PARTS_PURCHASE"
                            }, label = { Text(c.labelEn) })
                        }
                    }
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount ₹ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = invPurchase, onCheckedChange = { invPurchase = it })
                        Text("Inventory purchase (prevents double-count)", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text(if (receiptPath.isBlank()) "Attach Receipt" else "Receipt Attached")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onSaveExpense(ExpenseRecord(category = category, amount = amt, notes = notes.trim(), inventoryPurchase = invPurchase, receiptPhotoPath = receiptPath))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
