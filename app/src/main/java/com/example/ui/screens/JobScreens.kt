package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.LocalAppCopy
import com.example.core.createTempCameraUri
import com.example.core.fetchRealCurrentLocation
import com.example.core.formatDate
import com.example.core.formatInr
import com.example.core.normalizeModel
import com.example.core.normalizePhone
import com.example.core.openDialer
import com.example.core.openMaps
import com.example.core.openWhatsApp
import com.example.core.saveCompressedImage
import com.example.data.model.ApplianceType
import com.example.data.model.Customer
import com.example.data.model.JobSparePartItem
import com.example.data.model.JobStatus
import com.example.data.model.PaymentRecord
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import androidx.compose.runtime.mutableStateListOf
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.ParticleDissolveItem
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceInputIconButton
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import kotlinx.coroutines.launch
import java.io.File

// SCREEN 03 — SERVICE JOB MANAGEMENT
@Composable
fun ServiceJobsScreen(
    jobs: List<ServiceJob>,
    onBack: () -> Unit,
    onAddJob: () -> Unit,
    onEditJob: (ServiceJob) -> Unit,
    onDeleteJob: (String) -> Unit,
    onOpenCustomer: (String) -> Unit,
    onOpenInvoice: (ServiceJob) -> Unit
) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var sortByNewest by remember { mutableStateOf(true) }
    var deleteCandidate by remember { mutableStateOf<ServiceJob?>(null) }
    val dissolvingIds = remember { mutableStateListOf<String>() }
    val hiddenIds = remember { mutableStateListOf<String>() }

    val filtered = remember(jobs, query, filter, sortByNewest, hiddenIds.toList()) {
        val q = query.trim().lowercase()
        val normQ = normalizeModel(q)
        val phoneQ = normalizePhone(q)
        jobs.filter { job ->
            val visible = job.id !in hiddenIds
            val matchStatus = filter == "ALL" || job.status == filter
            val matchQuery = q.isBlank() ||
                job.customerName.lowercase().contains(q) ||
                job.brand.lowercase().contains(q) ||
                job.errorCode.lowercase().contains(q) ||
                job.village.lowercase().contains(q) ||
                job.jobCode.lowercase().contains(q) ||
                (normQ.isNotBlank() && job.normalizedModel.contains(normQ)) ||
                (phoneQ.isNotBlank() && job.normalizedPhone.contains(phoneQ))
            visible && matchStatus && matchQuery
        }.let { list ->
            if (sortByNewest) list.sortedByDescending { it.jobDateMillis }
            else list.sortedByDescending { it.pendingAmount }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddJob,
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("jobs_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Job")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(
                title = copy.allJobs,
                subtitle = "${filtered.size} records",
                onBack = onBack,
                actions = {
                    TextButton(onClick = { sortByNewest = !sortByNewest }) {
                        Text(
                            if (sortByNewest) "Newest" else "Pending ₹",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search customer, model, phone, error...", color = extras.subtitleIce.copy(alpha = 0.7f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = neonTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "PENDING" to "Pending", "IN_PROGRESS" to "In Progress", "COMPLETED" to "Completed", "WARRANTY" to "Warranty")
                    .forEach { (key, lbl) ->
                        val isSelected = filter == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { filter = key },
                            label = { Text(lbl, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = neonChipColors(),
                            border = neonChipBorder(isSelected)
                        )
                    }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No service jobs found",
                            subtitle = "Create your first job card to track repairs and invoices.",
                            actionLabel = copy.newJob,
                            onAction = onAddJob
                        )
                    }
                }
                items(filtered, key = { it.id }) { job ->
                    val st = JobStatus.fromRaw(job.status)
                    val stColor = when (st) {
                        JobStatus.COMPLETED -> extras.success
                        JobStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                        JobStatus.WARRANTY -> MaterialTheme.colorScheme.tertiary
                        JobStatus.PENDING -> extras.warning
                    }
                    val isDissolving = job.id in dissolvingIds
                    ParticleDissolveItem(
                        itemKey = job.id,
                        isDissolving = isDissolving,
                        onDissolved = {
                            if (job.id !in hiddenIds) hiddenIds.add(job.id)
                            dissolvingIds.remove(job.id)
                            onDeleteJob(job.id)
                        },
                        modifier = Modifier.animateItem()
                    ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${job.jobCode} • ${job.customerName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extras.brightPinkTitle,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${job.applianceType} • ${job.brand} ${job.modelNumber}".trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.subtitleIce
                                )
                            }
                            StatusPill(if (copy.isTelugu) st.labelTe else st.labelEn, stColor, stColor.copy(alpha = 0.16f))
                        }
                        if (job.problemDescription.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                job.problemDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Total ${formatInr(job.grandTotal)}", style = MaterialTheme.typography.labelLarge, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                            Text("Pending ${formatInr(job.pendingAmount)}", style = MaterialTheme.typography.labelMedium, color = if (job.pendingAmount > 0.0) MaterialTheme.colorScheme.error else extras.success)
                            Text(formatDate(job.jobDateMillis), style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (job.customerId.isNotBlank()) {
                                IconButton(onClick = { onOpenCustomer(job.customerId) }, enabled = !isDissolving) {
                                    Icon(Icons.Default.Person, contentDescription = "Customer 360", tint = extras.neonPinkSoft)
                                }
                            }
                            IconButton(onClick = { onOpenInvoice(job) }, enabled = !isDissolving) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = "Invoice", tint = extras.partYellow)
                            }
                            IconButton(onClick = { onEditJob(job) }, enabled = !isDissolving) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Job", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { deleteCandidate = job }, enabled = !isDissolving) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Job", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    deleteCandidate?.let { job ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Service Job?") },
            text = { Text("Remove ${job.jobCode} for ${job.customerName}?") },
            confirmButton = {
                Button(onClick = {
                    if (job.id !in dissolvingIds) dissolvingIds.add(job.id)
                    deleteCandidate = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
        )
    }
}

// SCREEN 04 — ADD / EDIT SERVICE JOB
@Composable
fun AddEditJobScreen(
    existingJob: ServiceJob?,
    prefillCustomer: Customer?,
    sparePartsInventory: List<SparePart>,
    language: String,
    onBack: () -> Unit,
    onSave: (ServiceJob, List<JobSparePartItem>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalAppCopy.current

    var customerName by remember { mutableStateOf(existingJob?.customerName ?: prefillCustomer?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existingJob?.customerPhone ?: prefillCustomer?.phone.orEmpty()) }
    var altPhone by remember { mutableStateOf(existingJob?.alternatePhone ?: prefillCustomer?.alternatePhone.orEmpty()) }
    var address by remember { mutableStateOf(existingJob?.address ?: prefillCustomer?.address.orEmpty()) }
    var village by remember { mutableStateOf(existingJob?.village ?: prefillCustomer?.village.orEmpty()) }
    var mandal by remember { mutableStateOf(existingJob?.mandal ?: prefillCustomer?.mandal.orEmpty()) }
    var district by remember { mutableStateOf(existingJob?.district ?: prefillCustomer?.district.orEmpty()) }

    var applianceType by remember { mutableStateOf(existingJob?.applianceType ?: "AC") }
    var brand by remember { mutableStateOf(existingJob?.brand.orEmpty()) }
    var modelNumber by remember { mutableStateOf(existingJob?.modelNumber.orEmpty()) }
    var serialNumber by remember { mutableStateOf(existingJob?.serialNumber.orEmpty()) }
    var errorCode by remember { mutableStateOf(existingJob?.errorCode.orEmpty()) }
    var problem by remember { mutableStateOf(existingJob?.problemDescription.orEmpty()) }
    var diagnosis by remember { mutableStateOf(existingJob?.diagnosis.orEmpty()) }
    var repairNotes by remember { mutableStateOf(existingJob?.repairNotes.orEmpty()) }
    var status by remember { mutableStateOf(existingJob?.status ?: "PENDING") }

    val selectedParts = remember {
        mutableStateListOf<JobSparePartItem>().apply {
            existingJob?.spareParts?.let { addAll(it) }
        }
    }
    var showPartPicker by remember { mutableStateOf(false) }

    var serviceAmountText by remember { mutableStateOf((existingJob?.serviceAmount ?: 0.0).let { if (it > 0) it.toString() else "" }) }
    var discountText by remember { mutableStateOf((existingJob?.discount ?: 0.0).let { if (it > 0) it.toString() else "" }) }
    var paidAmountText by remember { mutableStateOf((existingJob?.paidAmount ?: 0.0).let { if (it > 0) it.toString() else "" }) }
    var warrantyDaysText by remember { mutableStateOf((existingJob?.warrantyDays ?: 90L).toString()) }
    var warrantyDetails by remember { mutableStateOf(existingJob?.warrantyDetails.orEmpty()) }

    var gpsLat by remember { mutableStateOf(existingJob?.gpsLat ?: prefillCustomer?.gpsLat) }
    var gpsLng by remember { mutableStateOf(existingJob?.gpsLng ?: prefillCustomer?.gpsLng) }
    var gpsMapsUrl by remember { mutableStateOf(existingJob?.gpsMapsUrl ?: prefillCustomer?.gpsMapsUrl.orEmpty()) }
    var gpsMsg by remember { mutableStateOf("") }

    val photoPaths = remember {
        mutableStateListOf<String>().apply { existingJob?.photoPaths?.let { addAll(it) } }
    }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                saveCompressedImage(context, uri)?.let { photoPaths.add(it) }
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            scope.launch {
                saveCompressedImage(context, uri)?.let { photoPaths.add(it) }
            }
        }
    }
    val locationPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        if (perms.values.any { it }) {
            scope.launch {
                fetchRealCurrentLocation(context)
                    .onSuccess {
                        gpsLat = it.lat; gpsLng = it.lng; gpsMapsUrl = it.mapsUrl
                        gpsMsg = "Captured: %.5f, %.5f".format(it.lat, it.lng)
                    }
                    .onFailure { gpsMsg = it.localizedMessage ?: "GPS unavailable" }
            }
        } else gpsMsg = "Location permission denied"
    }

    val partsTotal = selectedParts.sumOf { it.price * it.qty }
    val serviceAmt = serviceAmountText.toDoubleOrNull() ?: 0.0
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val grandTotal = (partsTotal + serviceAmt - discount).coerceAtLeast(0.0)
    val paid = paidAmountText.toDoubleOrNull() ?: 0.0
    val pending = grandTotal - paid

    Column(modifier = Modifier.fillMaxSize()) {
        HappyHomeTopBar(
            title = if (existingJob == null) copy.newJob else "Edit Job ${existingJob.jobCode}",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Customer Details", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(customerName, { customerName = it }, label = { Text("Customer Name *") }, modifier = Modifier.fillMaxWidth().testTag("job_customer_name"), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phone, { phone = it }, label = { Text("Phone *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(altPhone, { altPhone = it }, label = { Text("Alt Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(address, { address = it }, label = { Text("Address / Street") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(village, { village = it }, label = { Text("Village") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(mandal, { mandal = it }, label = { Text("Mandal") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(district, { district = it }, label = { Text("District") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine) {
                                scope.launch {
                                    fetchRealCurrentLocation(context)
                                        .onSuccess {
                                            gpsLat = it.lat; gpsLng = it.lng; gpsMapsUrl = it.mapsUrl
                                            gpsMsg = "Captured: %.5f, %.5f".format(it.lat, it.lng)
                                        }
                                        .onFailure { gpsMsg = it.localizedMessage ?: "GPS unavailable" }
                                }
                            } else {
                                locationPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        }) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Capture GPS")
                        }
                        if (gpsMapsUrl.isNotBlank()) {
                            TextButton(onClick = { openMaps(context, gpsMapsUrl) }) {
                                Text("Open Map")
                            }
                        }
                    }
                    if (gpsMsg.isNotBlank()) {
                        Text(gpsMsg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appliance & Diagnosis", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = applianceType == t.name, onClick = { applianceType = t.name }, label = { Text(if (copy.isTelugu) t.labelTe else t.labelEn) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(errorCode, { errorCode = it }, label = { Text("Error Code") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(modelNumber, { modelNumber = it }, label = { Text("Model Number") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(serialNumber, { serialNumber = it }, label = { Text("Serial No.") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = problem,
                        onValueChange = { problem = it },
                        label = { Text("Problem Description (TE/EN)") },
                        trailingIcon = { VoiceInputIconButton(language) { problem = (problem + " " + it).trim() } },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = diagnosis,
                        onValueChange = { diagnosis = it },
                        label = { Text("Diagnosis") },
                        trailingIcon = { VoiceInputIconButton(language) { diagnosis = (diagnosis + " " + it).trim() } },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = repairNotes,
                        onValueChange = { repairNotes = it },
                        label = { Text("Repair Notes") },
                        trailingIcon = { VoiceInputIconButton(language) { repairNotes = (repairNotes + " " + it).trim() } },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Job Status", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobStatus.entries.forEach { s ->
                            FilterChip(selected = status == s.name, onClick = { status = s.name }, label = { Text(if (copy.isTelugu) s.labelTe else s.labelEn) })
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Spare Parts Used", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showPartPicker = true }) { Text("+ Add Part") }
                    }
                    selectedParts.forEachIndexed { idx, p ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.partName, style = MaterialTheme.typography.bodyMedium)
                                Text("Qty ${p.qty} × ${formatInr(p.price)} = ${formatInr(p.price * p.qty)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = { selectedParts.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Financial Summary", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Spare Parts Total", style = MaterialTheme.typography.bodyMedium)
                        Text(formatInr(partsTotal), style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(serviceAmountText, { serviceAmountText = it }, label = { Text("Service ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(discountText, { discountText = it }, label = { Text("Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(paidAmountText, { paidAmountText = it }, label = { Text("Paid Amount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(formatInr(grandTotal), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Pending Amount", style = MaterialTheme.typography.bodyMedium)
                        Text(formatInr(pending), style = MaterialTheme.typography.titleSmall, color = if (pending > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(warrantyDaysText, { warrantyDaysText = it }, label = { Text("Warranty Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(warrantyDetails, { warrantyDetails = it }, label = { Text("Warranty Note") }, modifier = Modifier.weight(1.5f), singleLine = true)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Photos", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val uri = createTempCameraUri(context)
                            pendingCameraUri = uri
                            runCatching { cameraLauncher.launch(uri) }
                        }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera")
                        }
                        OutlinedButton(onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }
                    if (photoPaths.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            photoPaths.forEach { p ->
                                AsyncImage(
                                    model = File(p),
                                    contentDescription = "Job photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (customerName.isBlank() || phone.isBlank()) return@Button
                        val job = ServiceJob(
                            id = existingJob?.id.orEmpty(),
                            jobCode = existingJob?.jobCode.orEmpty(),
                            invoiceNumber = existingJob?.invoiceNumber.orEmpty(),
                            customerId = existingJob?.customerId ?: prefillCustomer?.id.orEmpty(),
                            customerName = customerName.trim(),
                            customerPhone = phone.trim(),
                            alternatePhone = altPhone.trim(),
                            address = address.trim(),
                            village = village.trim(),
                            mandal = mandal.trim(),
                            district = district.trim(),
                            applianceType = applianceType,
                            brand = brand.trim(),
                            modelNumber = modelNumber.trim(),
                            serialNumber = serialNumber.trim(),
                            errorCode = errorCode.trim(),
                            problemDescription = problem.trim(),
                            diagnosis = diagnosis.trim(),
                            repairNotes = repairNotes.trim(),
                            status = status,
                            spareParts = selectedParts.toList(),
                            sparePartsTotal = partsTotal,
                            serviceAmount = serviceAmt,
                            discount = discount,
                            grandTotal = grandTotal,
                            paidAmount = paid,
                            pendingAmount = pending,
                            warrantyDays = warrantyDaysText.toLongOrNull() ?: 0L,
                            warrantyDetails = warrantyDetails.trim(),
                            photoPaths = photoPaths.toList(),
                            gpsLat = gpsLat,
                            gpsLng = gpsLng,
                            gpsMapsUrl = gpsMapsUrl,
                            jobDateMillis = existingJob?.jobDateMillis ?: System.currentTimeMillis()
                        )
                        onSave(job, existingJob?.spareParts ?: emptyList())
                    },
                    enabled = customerName.isNotBlank() && phone.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_job_button")
                ) {
                    Text(copy.save, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                BrandCreditFooter()
            }
        }
    }

    if (showPartPicker) {
        AlertDialog(
            onDismissRequest = { showPartPicker = false },
            title = { Text("Select Spare Part") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sparePartsInventory, key = { it.id }) { part ->
                        GlassCard(
                            onClick = {
                                selectedParts.add(JobSparePartItem(part.id, part.name, 1L, part.sellingPrice))
                                showPartPicker = false
                            },
                            contentPadding = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(part.name, style = MaterialTheme.typography.titleSmall)
                            Text("${part.brand} • Qty ${part.quantity} • ${formatInr(part.sellingPrice)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPartPicker = false }) { Text("Close") } }
        )
    }
}

// SCREEN 05 — CUSTOMER 360 PROFILE
@Composable
fun Customer360Screen(
    customer: Customer,
    jobs: List<ServiceJob>,
    payments: List<PaymentRecord>,
    onBack: () -> Unit,
    onNewJob: (Customer) -> Unit,
    onOpenInvoice: (ServiceJob) -> Unit
) {
    val context = LocalContext.current
    val extras = LocalHappyHomeExtras.current
    val customerJobs = remember(jobs, customer) {
        jobs.filter { it.customerId == customer.id || it.normalizedPhone == customer.normalizedPhone }
            .sortedByDescending { it.jobDateMillis }
    }
    val customerPayments = remember(payments, customer) {
        payments.filter { it.customerId == customer.id || it.customerName.equals(customer.name, ignoreCase = true) }
            .sortedByDescending { it.paymentDateMillis }
    }
    val outstanding = customerJobs.sumOf { it.pendingAmount.coerceAtLeast(0.0) }
    val appliances = customerJobs.map { "${it.brand} ${it.applianceType} (${it.modelNumber})".trim() }.distinct()
    val photos = customerJobs.flatMap { it.photoPaths }.distinct()

    Column(modifier = Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = customer.name, subtitle = "Customer 360 Profile", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(customer.name, style = MaterialTheme.typography.headlineSmall)
                    Text(customer.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    val addr = listOf(customer.address, customer.village, customer.mandal, customer.district)
                        .filter { it.isNotBlank() }.joinToString(", ")
                    if (addr.isNotBlank()) {
                        Text(addr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            Text("Outstanding Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatInr(outstanding), style = MaterialTheme.typography.headlineSmall, color = if (outstanding > 0) MaterialTheme.colorScheme.error else extras.success)
                        }
                        Text("${customerJobs.size} Jobs", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openDialer(context, customer.phone) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Call")
                        }
                        OutlinedButton(onClick = { openWhatsApp(context, customer.phone, "Hello ${customer.name}, greetings from HAPPY HOME Appliance Service.") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("WA")
                        }
                        OutlinedButton(onClick = { openMaps(context, customer.gpsMapsUrl, addr) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Map")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onNewJob(customer) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text("New Job for ${customer.name}")
                    }
                }
            }
            if (appliances.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Registered Appliances", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        appliances.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (photos.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Service Photos", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            photos.forEach { p ->
                                AsyncImage(File(p), contentDescription = "Photo", contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)))
                            }
                        }
                    }
                }
            }
            item { Text("Service History", style = MaterialTheme.typography.titleMedium) }
            items(customerJobs, key = { it.id }) { j ->
                GlassCard(onClick = { onOpenInvoice(j) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("${j.jobCode} • ${j.applianceType}", style = MaterialTheme.typography.titleSmall)
                        Text(formatInr(j.grandTotal), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (j.problemDescription.isNotBlank()) Text(j.problemDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (j.warrantyDetails.isNotBlank()) Text("Warranty: ${j.warrantyDetails}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (customerPayments.isNotEmpty()) {
                item { Text("Payment History", style = MaterialTheme.typography.titleMedium) }
                items(customerPayments, key = { it.id }) { p ->
                    GlassCard(contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("${p.method} • ${formatDate(p.paymentDateMillis)}", style = MaterialTheme.typography.bodySmall)
                            Text(formatInr(p.amount), style = MaterialTheme.typography.titleSmall, color = extras.success)
                        }
                    }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}
