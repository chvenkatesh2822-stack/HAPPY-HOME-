package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppCopy
import com.example.core.decodeBase64Bitmap
import com.example.core.encodeQrImageToBase64
import com.example.core.formatDateTime
import com.example.core.saveCompressedImage
import com.example.core.shareFile
import com.example.core.writeExportFile
import com.example.data.model.ApplianceType
import com.example.data.model.AppSettings
import com.example.data.model.BackupHistoryEntry
import com.example.data.model.Customer
import com.example.data.model.ExpenseRecord
import com.example.data.model.PaymentRecord
import com.example.data.model.PublicPaymentConfig
import com.example.data.model.RepairVideo
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.data.model.TechnicianProfile
import com.example.data.repository.SyncStatus
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// SCREEN 09 — SETTINGS
@Composable
fun SettingsScreen(
    profile: TechnicianProfile,
    settings: AppSettings,
    syncStatus: SyncStatus,
    isAdmin: Boolean = false,
    paymentConfig: PublicPaymentConfig = PublicPaymentConfig(),
    onSavePaymentConfig: (PublicPaymentConfig, () -> Unit) -> Unit = { _, _ -> },
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenProfileHub: () -> Unit,
    onOpenBackup: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = saveCompressedImage(context, uri, maxDim = 1600)
                if (saved != null) onUpdateSettings { it.copy(wallpaperPath = saved) }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = copy.tabSettings, subtitle = "HAPPY HOME • Preferences & Sync")
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(onClick = onOpenProfileHub, neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage(
                            model = profile.photoUrl.ifBlank { R.drawable.img_technician_avatar },
                            contentDescription = "Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(CircleShape).border(1.5.dp, extras.neonPinkBorder, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.technicianName, style = MaterialTheme.typography.titleMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                            Text(profile.email.ifBlank { profile.businessName }, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                        }
                        Icon(Icons.Default.Person, contentDescription = "Open Profile Hub", tint = extras.neonPinkSoft)
                    }
                }
            }

            if (isAdmin) {
                item {
                    PaymentQrSetupCard(
                        config = paymentConfig,
                        onSave = onSavePaymentConfig
                    )
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance & Language", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Neon Dark Theme", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = settings.darkMode, onCheckedChange = { dark -> onUpdateSettings { it.copy(darkMode = dark) } })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Language", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val enSelected = settings.language == "en"
                        val teSelected = settings.language == "te"
                        FilterChip(
                            selected = enSelected,
                            onClick = { onUpdateSettings { it.copy(language = "en") } },
                            label = { Text("English", fontWeight = if (enSelected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = neonChipColors(),
                            border = neonChipBorder(enSelected)
                        )
                        FilterChip(
                            selected = teSelected,
                            onClick = { onUpdateSettings { it.copy(language = "te") } },
                            label = { Text("తెలుగు (Telugu)", fontWeight = if (teSelected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = neonChipColors(),
                            border = neonChipBorder(teSelected)
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Background Wallpaper", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp)); Text("Pick Image")
                        }
                        if (settings.wallpaperPath.isNotBlank()) {
                            TextButton(onClick = { onUpdateSettings { it.copy(wallpaperPath = "") } }) { Text("Reset Wallpaper", color = extras.neonPinkSoft) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Dark Overlay: ${(settings.overlayAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = extras.subtitleIce)
                    Slider(
                        value = settings.overlayAlpha.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(overlayAlpha = v.toDouble()) } },
                        valueRange = 0.2f..0.95f
                    )
                    Text("Blur Radius: ${settings.blurRadius.toInt()}dp", style = MaterialTheme.typography.labelMedium, color = extras.subtitleIce)
                    Slider(
                        value = settings.blurRadius.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(blurRadius = v.toDouble()) } },
                        valueRange = 0f..22f
                    )
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Firebase AI Logic & Cloud Sync", style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    val syncText = when {
                        syncStatus.hasPendingWrites -> "Pending writes queued for upload"
                        syncStatus.fromCache -> "Offline mode (reading local cache)"
                        else -> "Synced with Cloud Firestore"
                    }
                    val syncIcon = when {
                        syncStatus.hasPendingWrites -> Icons.Default.CloudUpload
                        syncStatus.fromCache -> Icons.Default.CloudOff
                        else -> Icons.Default.CloudDone
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(syncIcon, contentDescription = null, tint = if (syncStatus.fromCache) extras.warning else extras.priceGreen)
                        Text(syncText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Gemini AI: Managed via Firebase AI Logic (No API key needed)", extras.priceGreen, extras.successContainer)
                    Spacer(Modifier.height(6.dp))
                    Text("Primary: gemini-4-hydrogen • Fallback: gemini-3.5-flash-lite • Protected by App Check.", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                }
            }

            item {
                GlassCard(onClick = onOpenBackup, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            Text("Backup, Restore & CSV Export", style = MaterialTheme.typography.titleMedium, color = extras.partYellow, fontWeight = FontWeight.SemiBold)
                            Text("Preserve customers, jobs, parts, payments & videos", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                        }
                        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(copy.signOut, fontWeight = FontWeight.Bold)
                }
            }

            item { BrandCreditFooter() }
        }
    }
}

@Composable
private fun PaymentQrSetupCard(
    config: PublicPaymentConfig,
    onSave: (PublicPaymentConfig, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalHappyHomeExtras.current

    var upiId by remember(config.upiId) { mutableStateOf(config.upiId) }
    var payeeName by remember(config.payeeName) { mutableStateOf(config.payeeName) }
    var qrBase64 by remember(config.qrImageBase64) { mutableStateOf(config.qrImageBase64) }
    var encodingError by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val qrPreviewBmp = remember(qrBase64) { decodeBase64Bitmap(qrBase64) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isProcessing = true
            encodingError = null
            scope.launch {
                val encoded = encodeQrImageToBase64(context, uri)
                if (encoded != null) {
                    qrBase64 = encoded
                } else {
                    encodingError = "Could not compress this image. Choose a clearer QR screenshot."
                }
                isProcessing = false
            }
        }
    }

    GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth().testTag("admin_payment_qr_card")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.QrCode2, contentDescription = null, tint = extras.neonPink, modifier = Modifier.size(22.dp))
            Column {
                Text(
                    "Payment & QR Code Setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = extras.brightPinkTitle,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Admin only • Upload PhonePe or Slice QR Code for Unlock & Pro payments",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.subtitleIce
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Live QR Preview on crisp white surface so scanners read cleanly
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (qrPreviewBmp != null) Color.White else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(180.dp)
            ) {
                if (qrPreviewBmp != null) {
                    Image(
                        bitmap = qrPreviewBmp.asImageBitmap(),
                        contentDescription = "Uploaded UPI QR Code Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(10.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = extras.subtitleIce.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isProcessing) "Processing QR..." else "No QR uploaded yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.subtitleIce
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            OutlinedButton(
                onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !isProcessing,
                modifier = Modifier.testTag("upload_qr_code_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (qrPreviewBmp == null) "Upload QR Code" else "Replace QR Code")
            }
            if (qrBase64.isNotBlank()) {
                TextButton(
                    onClick = { qrBase64 = "" },
                    modifier = Modifier.testTag("remove_qr_code_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove QR", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        encodingError?.let { err ->
            Spacer(Modifier.height(4.dp))
            Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = upiId,
            onValueChange = { if (it.length <= 120) upiId = it },
            label = { Text("UPI ID * (e.g. name@ybl, name@oksbi)") },
            singleLine = true,
            colors = neonTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("admin_upi_id_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = payeeName,
            onValueChange = { if (it.length <= 120) payeeName = it },
            label = { Text("Payee Name * (e.g. HAPPY HOMES)") },
            singleLine = true,
            colors = neonTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("admin_payee_name_input")
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSave(
                    PublicPaymentConfig(
                        upiId = upiId.trim(),
                        payeeName = payeeName.trim().ifBlank { "HAPPY HOMES" },
                        qrImageBase64 = qrBase64
                    )
                ) {}
            },
            enabled = upiId.trim().contains("@") && upiId.trim().length >= 3 && payeeName.isNotBlank() && !isProcessing,
            colors = ButtonDefaults.buttonColors(containerColor = extras.neonPink, contentColor = Color(0xFF0A0E17)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_payment_qr_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save Payment & QR Settings", fontWeight = FontWeight.Bold)
        }
    }
}

// SCREEN 19 — BACKUP & RESTORE
@Composable
fun BackupRestoreScreen(
    customers: List<Customer>,
    jobs: List<ServiceJob>,
    parts: List<SparePart>,
    payments: List<PaymentRecord>,
    expenses: List<ExpenseRecord>,
    videos: List<RepairVideo>,
    history: List<BackupHistoryEntry>,
    onLogBackup: (String, String, Long) -> Unit,
    onRestoreBundle: (List<Customer>, List<SparePart>, List<ServiceJob>, List<ExpenseRecord>, List<RepairVideo>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var restoreError by remember { mutableStateOf<String?>(null) }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    pendingRestoreJson = text
                    restoreError = null
                }
            }.onFailure { restoreError = "Unable to read backup file" }
        }
    }

    val totalCount = (customers.size + jobs.size + parts.size + payments.size + expenses.size + videos.size).toLong()

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Backup & Restore", subtitle = "$totalCount cloud records", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Export Data", style = MaterialTheme.typography.titleMedium, color = LocalHappyHomeExtras.current.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                    Text("Customers: ${customers.size} • Jobs: ${jobs.size} • Parts: ${parts.size} • Payments: ${payments.size} • Expenses: ${expenses.size} • Videos: ${videos.size}", style = MaterialTheme.typography.labelSmall, color = LocalHappyHomeExtras.current.subtitleIce)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        val root = JSONObject().apply {
                            put("app", "HAPPY HOME")
                            put("exportedAt", System.currentTimeMillis())
                            put("customers", JSONArray().apply {
                                customers.forEach { c ->
                                    put(JSONObject().apply {
                                        put("name", c.name); put("phone", c.phone); put("village", c.village)
                                        put("mandal", c.mandal); put("district", c.district); put("address", c.address)
                                    })
                                }
                            })
                            put("spare_parts", JSONArray().apply {
                                parts.forEach { p ->
                                    put(JSONObject().apply {
                                        put("name", p.name); put("brand", p.brand); put("modelNumber", p.modelNumber)
                                        put("partCode", p.partCode); put("applianceType", p.applianceType)
                                        put("mrp", p.mrp); put("purchasePrice", p.purchasePrice)
                                        put("sellingPrice", p.sellingPrice); put("quantity", p.quantity)
                                    })
                                }
                            })
                            put("service_jobs", JSONArray().apply {
                                jobs.forEach { j ->
                                    put(JSONObject().apply {
                                        put("jobCode", j.jobCode); put("customerName", j.customerName)
                                        put("customerPhone", j.customerPhone); put("applianceType", j.applianceType)
                                        put("brand", j.brand); put("modelNumber", j.modelNumber)
                                        put("errorCode", j.errorCode); put("status", j.status)
                                        put("serviceAmount", j.serviceAmount); put("discount", j.discount)
                                        put("paidAmount", j.paidAmount)
                                    })
                                }
                            })
                            put("expenses", JSONArray().apply {
                                expenses.forEach { e ->
                                    put(JSONObject().apply {
                                        put("category", e.category); put("amount", e.amount)
                                        put("notes", e.notes); put("inventoryPurchase", e.inventoryPurchase)
                                    })
                                }
                            })
                            put("videos", JSONArray().apply {
                                videos.forEach { v ->
                                    put(JSONObject().apply {
                                        put("title", v.title); put("platform", v.platform)
                                        put("originalUrl", v.originalUrl); put("applianceType", v.applianceType)
                                        put("brand", v.brand); put("modelNumber", v.modelNumber)
                                        put("errorCode", v.errorCode); put("sparePartName", v.sparePartName)
                                        put("creatorName", v.creatorName); put("creatorYoutube", v.creatorYoutube)
                                        put("creatorInstagram", v.creatorInstagram)
                                    })
                                }
                            })
                        }
                        val file = writeExportFile(context, "happy_home_backup.json", root.toString(2))
                        shareFile(context, file, "application/json", "Export HAPPY HOME JSON Backup")
                        onLogBackup("JSON", "Exported $totalCount records", totalCount)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text("Export Full JSON Backup")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val csv = buildString {
                            appendLine("JobCode,Customer,Phone,Appliance,Brand,Model,Error,Status,Total,Paid,Pending")
                            jobs.forEach { j ->
                                appendLine("\"${j.jobCode}\",\"${j.customerName}\",\"${j.customerPhone}\",\"${j.applianceType}\",\"${j.brand}\",\"${j.modelNumber}\",\"${j.errorCode}\",\"${j.status}\",${j.grandTotal},${j.paidAmount},${j.pendingAmount}")
                            }
                        }
                        val file = writeExportFile(context, "happy_home_jobs.csv", csv)
                        shareFile(context, file, "text/csv", "Export Jobs CSV")
                        onLogBackup("CSV", "Exported ${jobs.size} jobs CSV", jobs.size.toLong())
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Export Service Jobs CSV")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { restorePicker.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text("Restore from JSON Backup")
                    }
                    restoreError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
            item { Text("Backup History", style = MaterialTheme.typography.titleMedium, color = LocalHappyHomeExtras.current.neonPinkSoft, fontWeight = FontWeight.SemiBold) }
            items(history.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }, key = { it.id }) { b ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(b.summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        StatusPill(b.format, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    }
                    Text(formatDateTime(b.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = LocalHappyHomeExtras.current.subtitleIce)
                }
            }
            item { BrandCreditFooter() }
        }
    }

    pendingRestoreJson?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Confirm Restore") },
            text = { Text("Validated backup file ready. Import records into your HAPPY HOME cloud workspace?") },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        val obj = JSONObject(raw)
                        val cArr = obj.optJSONArray("customers") ?: JSONArray()
                        val pArr = obj.optJSONArray("spare_parts") ?: JSONArray()
                        val jArr = obj.optJSONArray("service_jobs") ?: JSONArray()
                        val eArr = obj.optJSONArray("expenses") ?: JSONArray()
                        val vArr = obj.optJSONArray("videos") ?: JSONArray()
                        val cList = (0 until cArr.length()).mapNotNull { i -> cArr.optJSONObject(i)?.let { Customer(name = it.optString("name"), phone = it.optString("phone"), village = it.optString("village"), mandal = it.optString("mandal"), district = it.optString("district"), address = it.optString("address")) } }
                        val pList = (0 until pArr.length()).mapNotNull { i -> pArr.optJSONObject(i)?.let { SparePart(name = it.optString("name"), brand = it.optString("brand"), modelNumber = it.optString("modelNumber"), partCode = it.optString("partCode"), applianceType = it.optString("applianceType", "AC"), mrp = it.optDouble("mrp", 0.0), purchasePrice = it.optDouble("purchasePrice", 0.0), sellingPrice = it.optDouble("sellingPrice", 0.0), quantity = it.optLong("quantity", 0L)) } }
                        val jList = (0 until jArr.length()).mapNotNull { i -> jArr.optJSONObject(i)?.let { ServiceJob(jobCode = it.optString("jobCode"), customerName = it.optString("customerName"), customerPhone = it.optString("customerPhone"), applianceType = it.optString("applianceType", "AC"), brand = it.optString("brand"), modelNumber = it.optString("modelNumber"), errorCode = it.optString("errorCode"), status = it.optString("status", "PENDING"), serviceAmount = it.optDouble("serviceAmount", 0.0), discount = it.optDouble("discount", 0.0), paidAmount = it.optDouble("paidAmount", 0.0)) } }
                        val eList = (0 until eArr.length()).mapNotNull { i -> eArr.optJSONObject(i)?.let { ExpenseRecord(category = it.optString("category", "OTHER"), amount = it.optDouble("amount", 1.0), notes = it.optString("notes"), inventoryPurchase = it.optBoolean("inventoryPurchase", false)) } }
                        val vList = (0 until vArr.length()).mapNotNull { i -> vArr.optJSONObject(i)?.let { RepairVideo(title = it.optString("title"), platform = it.optString("platform", "YOUTUBE"), originalUrl = it.optString("originalUrl"), applianceType = it.optString("applianceType", "AC"), brand = it.optString("brand"), modelNumber = it.optString("modelNumber"), errorCode = it.optString("errorCode"), sparePartName = it.optString("sparePartName"), creatorName = it.optString("creatorName"), creatorYoutube = it.optString("creatorYoutube"), creatorInstagram = it.optString("creatorInstagram")) } }
                        onRestoreBundle(cList, pList, jList, eList, vList)
                    }.onFailure { restoreError = "Invalid JSON backup structure" }
                    pendingRestoreJson = null
                }) { Text("Restore Now") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") } }
        )
    }
}

// SCREEN 20 — TECHNICIAN PROFILE & BUSINESS HUB
@Composable
fun TechnicianProfileHubScreen(
    profile: TechnicianProfile,
    onSave: (TechnicianProfile) -> Unit,
    onBack: () -> Unit
) {
    var name by remember(profile.technicianName) { mutableStateOf(profile.technicianName) }
    var biz by remember(profile.businessName) { mutableStateOf(profile.businessName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var address by remember(profile.address) { mutableStateOf(profile.address) }
    var village by remember(profile.village) { mutableStateOf(profile.village) }
    var mandal by remember(profile.mandal) { mutableStateOf(profile.mandal) }
    var district by remember(profile.district) { mutableStateOf(profile.district) }
    val specs = remember(profile.specializations) {
        mutableStateListOf<String>().apply { addAll(profile.specializations) }
    }

    val extras = LocalHappyHomeExtras.current
    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Technician Profile & Hub", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage(
                            model = profile.photoUrl.ifBlank { R.drawable.img_technician_avatar },
                            contentDescription = "Technician Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(CircleShape).border(2.dp, extras.neonPinkBorder, CircleShape)
                        )
                        Column {
                            Text(biz.ifBlank { "HAPPY HOME" }, style = MaterialTheme.typography.titleLarge, color = extras.neonPink, fontWeight = FontWeight.Bold)
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = extras.subtitleIce)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(name, { name = it }, label = { Text("Technician Name") }, colors = neonTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(biz, { biz = it }, label = { Text("Business Name") }, colors = neonTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, colors = neonTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(email, { email = it }, label = { Text("Email") }, colors = neonTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(address, { address = it }, label = { Text("Workshop Address") }, colors = neonTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(village, { village = it }, label = { Text("Village") }, colors = neonTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(mandal, { mandal = it }, label = { Text("Mandal") }, colors = neonTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(district, { district = it }, label = { Text("District") }, colors = neonTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Text("Specializations", style = MaterialTheme.typography.labelLarge, color = extras.neonPinkSoft)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApplianceType.entries.forEach { t ->
                            val selected = specs.contains(t.name)
                            FilterChip(
                                selected = selected,
                                onClick = { if (selected) specs.remove(t.name) else specs.add(t.name) },
                                label = { Text("${t.labelEn} Technician", fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                                colors = neonChipColors(),
                                border = neonChipBorder(selected)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSave(
                                profile.copy(
                                    technicianName = name.trim(),
                                    businessName = biz.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    address = address.trim(),
                                    village = village.trim(),
                                    mandal = mandal.trim(),
                                    district = district.trim(),
                                    specializations = specs.toList()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Save Technician Profile") }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}
