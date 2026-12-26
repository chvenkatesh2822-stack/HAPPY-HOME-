package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.core.LocalAppCopy
import com.example.core.createTempCameraUri
import com.example.core.decodeBase64Bitmap
import com.example.core.encodeUriToBase64Thumbnail
import com.example.core.formatDateTime
import com.example.core.formatInr
import com.example.core.loadScaledBitmap
import com.example.core.normalizeModel
import com.example.core.openGoogleImageSearch
import com.example.core.saveCompressedImage
import com.example.data.model.ApplianceType
import com.example.data.model.MrpAuditEntry
import com.example.data.model.PartSuggestion
import com.example.data.model.SparePart
import com.example.data.model.StockMovement
import com.example.data.repository.PartFinderSuggestion
import com.example.data.repository.ScannedPartResult
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.EditMrpDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.ParticleDissolveItem
import com.example.ui.components.SilentMrpText
import com.example.ui.components.StatusPill
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import com.example.ui.theme.PartTitleYellow
import com.example.ui.theme.SubtitleLightGray
import kotlinx.coroutines.launch
import java.io.File

// SCREEN 06 — SPARE PARTS INVENTORY (with silent 4000ms MRP security)
@Composable
fun SparePartsInventoryScreen(
    parts: List<SparePart>,
    isAdmin: Boolean = false,
    currentUserUid: String = "",
    language: String = "en",
    partSuggestions: List<PartSuggestion> = emptyList(),
    onSavePart: (SparePart) -> Unit,
    onDeletePart: (String) -> Unit,
    onUpdateMrp: (SparePart, Double) -> Unit,
    onAdjustStock: (SparePart, Long, String, String) -> Unit,
    onSubmitPartSuggestion: (PartSuggestion, () -> Unit) -> Unit = { _, _ -> },
    onOpenAdminInbox: () -> Unit = {},
    onOpenScanner: () -> Unit,
    onOpenPartFinder: () -> Unit,
    onOpenStockHistory: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ALL") }
    var showCommunityTips by remember { mutableStateOf(false) }
    var editPartDialog by remember { mutableStateOf<SparePart?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSuggestPartDialog by remember { mutableStateOf(false) }
    var mrpEditTarget by remember { mutableStateOf<SparePart?>(null) }
    var stockDialogPart by remember { mutableStateOf<Pair<SparePart, Boolean>?>(null) }
    var deleteCandidate by remember { mutableStateOf<SparePart?>(null) }
    val dissolvingIds = remember { mutableStateListOf<String>() }
    val hiddenIds = remember { mutableStateListOf<String>() }

    val pendingPartSuggestionsCount = remember(partSuggestions) {
        partSuggestions.count { it.status == "pending" }
    }
    val visibleSuggestions = remember(partSuggestions, query, category, currentUserUid, isAdmin) {
        val q = query.trim().lowercase()
        partSuggestions.filter { s ->
            val allowed = s.status == "approved" || s.submittedByUid == currentUserUid
            val catOk = category == "ALL" || s.applianceType == category
            val qOk = q.isBlank() ||
                s.partName.lowercase().contains(q) ||
                s.brand.lowercase().contains(q) ||
                s.modelNumber.lowercase().contains(q) ||
                s.problemNotes.lowercase().contains(q)
            allowed && catOk && qOk
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val filtered = remember(parts, query, category, hiddenIds.toList()) {
        val q = query.trim().lowercase()
        val nq = normalizeModel(q)
        parts.filter { p ->
            val visible = p.id !in hiddenIds
            val catOk = category == "ALL" || p.applianceType == category
            val qOk = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.brand.lowercase().contains(q) ||
                p.partCode.lowercase().contains(q) ||
                (nq.isNotBlank() && p.normalizedModel.contains(nq))
            visible && catOk && qOk
        }.sortedBy { it.name.lowercase() }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("parts_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Spare Part")
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showSuggestPartDialog = true },
                    containerColor = extras.neonPink,
                    contentColor = Color(0xFF0A0E17),
                    icon = { Icon(Icons.Default.Lightbulb, contentDescription = null) },
                    text = {
                        Text(
                            if (language == "te") "పార్ట్ / సమస్య సూచించండి" else "Suggest Part / Problem",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("parts_suggest_fab")
                )
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(
                title = copy.tabParts,
                subtitle = if (isAdmin) {
                    "${filtered.size} items • ${parts.count { it.quantity <= it.lowStockThreshold }} low stock"
                } else {
                    "${filtered.size} items • Viewer"
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = onOpenScanner) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "AI Scanner", tint = extras.success)
                        }
                        IconButton(onClick = onOpenPartFinder) {
                            Icon(Icons.Default.TravelExplore, contentDescription = "Part Finder", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onOpenStockHistory) {
                            Icon(Icons.Default.History, contentDescription = "Stock History", tint = extras.neonPinkSoft)
                        }
                    } else {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("parts_lang_toggle")
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = "Toggle Language", modifier = Modifier.size(18.dp), tint = extras.neonPinkSoft)
                            Spacer(Modifier.width(4.dp))
                            Text(if (language == "te") "EN" else "తె", color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("parts_sign_out")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search part name, brand, code, model...", color = extras.subtitleIce.copy(alpha = 0.72f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = neonTextFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = category == "ALL",
                    onClick = { category = "ALL" },
                    label = { Text("All") },
                    colors = neonChipColors(),
                    border = neonChipBorder(category == "ALL")
                )
                ApplianceType.entries.forEach { t ->
                    val sel = category == t.name
                    FilterChip(
                        selected = sel,
                        onClick = { category = t.name },
                        label = { Text(if (copy.isTelugu) t.labelTe else t.labelEn) },
                        colors = neonChipColors(),
                        border = neonChipBorder(sel)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            // Toggle between Spare Parts Catalog & Approved Community Knowledge/Problems
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showCommunityTips,
                    onClick = { showCommunityTips = false },
                    label = { Text("Catalog (${filtered.size})") },
                    colors = neonChipColors(),
                    border = neonChipBorder(!showCommunityTips)
                )
                FilterChip(
                    selected = showCommunityTips,
                    onClick = { showCommunityTips = true },
                    label = { Text("Tips & Problems (${visibleSuggestions.size})") },
                    colors = neonChipColors(),
                    border = neonChipBorder(showCommunityTips),
                    modifier = Modifier.testTag("parts_community_tab")
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isAdmin && pendingPartSuggestionsCount > 0) {
                    item {
                        GlassCard(neonAccent = true, onClick = onOpenAdminInbox, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "$pendingPartSuggestionsCount Part / Problem submissions pending",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = extras.brightPinkTitle,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Tap to review in Admin Approval Inbox", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                                }
                                StatusPill("Review", Color(0xFF0A0E17), extras.neonPink)
                            }
                        }
                    }
                }
                if (showCommunityTips) {
                    item {
                        OutlinedButton(
                            onClick = { showSuggestPartDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("parts_suggest_inline_btn")
                        ) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = extras.neonPink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (language == "te") "కొత్త స్పేర్ పార్ట్ / సమస్య షేర్ చేయండి" else "Suggest Spare Part / Share Problem", color = extras.neonPinkSoft)
                        }
                    }
                    if (visibleSuggestions.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "No community tips yet",
                                subtitle = "Submit a spare part with problem & solution notes. It appears here once approved by Admin.",
                                actionLabel = "Suggest Part / Problem",
                                onAction = { showSuggestPartDialog = true }
                            )
                        }
                    }
                    items(visibleSuggestions, key = { it.id }) { sug ->
                        val bmp = remember(sug.photoBase64) { decodeBase64Bitmap(sug.photoBase64) }
                        GlassCard(neonAccent = sug.status == "pending", modifier = Modifier.fillMaxWidth()) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = sug.partName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(sug.partName, style = MaterialTheme.typography.titleMedium, color = PartTitleYellow, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = if (sug.status == "approved") "VERIFIED" else "PENDING",
                                    color = if (sug.status == "approved") extras.priceGreen else extras.warning,
                                    containerColor = if (sug.status == "approved") extras.successContainer else extras.warningContainer
                                )
                            }
                            Text(
                                listOf(sug.applianceType, sug.brand, sug.modelNumber).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = SubtitleLightGray
                            )
                            if (sug.mrp > 0.0) {
                                Spacer(Modifier.height(4.dp))
                                Text("MRP: ${formatInr(sug.mrp, true)}", style = MaterialTheme.typography.titleSmall, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                            }
                            if (sug.problemNotes.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(sug.problemNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Shared by ${sug.submittedByName.ifBlank { "Technician" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.subtitleIce.copy(alpha = 0.78f)
                            )
                        }
                    }
                    item { BrandCreditFooter() }
                    return@LazyColumn
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No spare parts found",
                            subtitle = if (isAdmin) {
                                "Add parts manually or scan labels using AI Spare Parts Scanner."
                            } else {
                                "The Admin has not published matching spare parts yet."
                            },
                            actionLabel = if (isAdmin) "Scan with AI" else null,
                            onAction = if (isAdmin) onOpenScanner else null
                        )
                    }
                }
                items(filtered, key = { it.id }) { part ->
                    val isLow = part.quantity <= part.lowStockThreshold
                    val isDissolving = part.id in dissolvingIds
                    ParticleDissolveItem(
                        itemKey = part.id,
                        isDissolving = isDissolving,
                        onDissolved = {
                            if (part.id !in hiddenIds) hiddenIds.add(part.id)
                            dissolvingIds.remove(part.id)
                            onDeletePart(part.id)
                        },
                        modifier = Modifier.animateItem()
                    ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (part.photoPath.isNotBlank() && File(part.photoPath).exists()) {
                                AsyncImage(
                                    model = File(part.photoPath),
                                    contentDescription = part.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = part.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PartTitleYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = listOf(part.brand, part.partCode, part.modelNumber)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SubtitleLightGray
                                )
                            }
                            StatusPill(
                                text = "Qty ${part.quantity}",
                                color = if (isLow) MaterialTheme.colorScheme.error else extras.success,
                                containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer else extras.successContainer
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.Start, Alignment.CenterVertically) {
                            if (isAdmin) {
                                // CRITICAL: Silent 4000ms uninterrupted press-and-hold ONLY — zero hints/animations/sounds
                                SilentMrpText(
                                    partId = part.id,
                                    mrpValue = part.mrp,
                                    color = extras.priceGreen,
                                    onUnlockEditMrp = { mrpEditTarget = part }
                                )
                            } else {
                                // Technicians see read-only MRP with zero hold-to-edit trigger
                                Text(
                                    text = "MRP: ${formatInr(part.mrp, true)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extras.priceGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (isAdmin) {
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { stockDialogPart = part to true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("In", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(onClick = { stockDialogPart = part to false }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Out", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editPartDialog = part }, enabled = !isDissolving) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Part",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { deleteCandidate = part }, enabled = !isDissolving) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Part", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    if (isAdmin && (showAddDialog || editPartDialog != null)) {
        SparePartEditorDialog(
            existing = editPartDialog,
            onDismiss = { showAddDialog = false; editPartDialog = null },
            onSave = {
                onSavePart(it)
                showAddDialog = false
                editPartDialog = null
            }
        )
    }

    if (isAdmin) {
        mrpEditTarget?.let { target ->
            EditMrpDialog(
                partName = target.name,
                currentMrp = target.mrp,
                onDismiss = { mrpEditTarget = null },
                onConfirm = { newMrp ->
                    onUpdateMrp(target, newMrp)
                    mrpEditTarget = null
                }
            )
        }

        stockDialogPart?.let { (part, isIn) ->
            var qtyTxt by remember { mutableStateOf("1") }
            var reason by remember { mutableStateOf(if (isIn) "Stock purchase" else "Counter sale / used") }
            AlertDialog(
                onDismissRequest = { stockDialogPart = null },
                title = { Text(if (isIn) "Stock In — ${part.name}" else "Stock Out — ${part.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(qtyTxt, { qtyTxt = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        OutlinedTextField(reason, { reason = it }, label = { Text("Reason / Note") }, singleLine = true)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val q = qtyTxt.toLongOrNull() ?: 0L
                        if (q > 0L) {
                            onAdjustStock(part, if (isIn) q else -q, if (isIn) "IN" else "OUT", reason)
                        }
                        stockDialogPart = null
                    }) { Text("Confirm") }
                },
                dismissButton = { TextButton(onClick = { stockDialogPart = null }) { Text("Cancel") } }
            )
        }

        deleteCandidate?.let { part ->
            AlertDialog(
                onDismissRequest = { deleteCandidate = null },
                title = { Text("Delete Spare Part?") },
                text = { Text("Remove ${part.name} from inventory?") },
                confirmButton = {
                    Button(onClick = {
                        if (part.id !in dissolvingIds) dissolvingIds.add(part.id)
                        deleteCandidate = null
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
            )
        }
    }

    if (showSuggestPartDialog) {
        SuggestPartDialog(
            language = language,
            onDismiss = { showSuggestPartDialog = false },
            onSubmit = { sug ->
                onSubmitPartSuggestion(sug) { showSuggestPartDialog = false }
            }
        )
    }
}

@Composable
private fun SuggestPartDialog(
    language: String,
    onDismiss: () -> Unit,
    onSubmit: (PartSuggestion) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var partName by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var appliance by remember { mutableStateOf("AC") }
    var mrpText by remember { mutableStateOf("") }
    var problemNotes by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var photoPreview by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val b64 = encodeUriToBase64Thumbnail(context, uri)
                if (b64 != null) {
                    photoBase64 = b64
                    photoPreview = decodeBase64Bitmap(b64)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language == "te") "పార్ట్ / సమస్య సూచించండి" else "Suggest Spare Part / Share Problem") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text(
                        "Submitted items stay hidden until Admin approves and publishes them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    OutlinedTextField(
                        partName, { partName = it },
                        label = { Text("Part Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_part_name_input")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(model, { model = it }, label = { Text("Model Number") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = appliance == t.name, onClick = { appliance = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        mrpText, { mrpText = it },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        problemNotes, { if (it.length <= 2000) problemNotes = it },
                        label = { Text("Problem / Solution Notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_part_notes_input")
                    )
                }
                item {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoPreview == null) "Attach Photo" else "Change Photo")
                    }
                    photoPreview?.let { bmp ->
                        Spacer(Modifier.height(6.dp))
                        Image(bmp.asImageBitmap(), contentDescription = "Preview", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        PartSuggestion(
                            partName = partName.trim(),
                            brand = brand.trim(),
                            modelNumber = model.trim(),
                            applianceType = appliance,
                            mrp = mrpText.toDoubleOrNull() ?: 0.0,
                            problemNotes = problemNotes.trim(),
                            photoBase64 = photoBase64
                        )
                    )
                },
                enabled = partName.isNotBlank(),
                modifier = Modifier.testTag("suggest_part_submit_btn")
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SparePartEditorDialog(
    existing: SparePart?,
    onDismiss: () -> Unit,
    onSave: (SparePart) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var brand by remember { mutableStateOf(existing?.brand.orEmpty()) }
    var model by remember { mutableStateOf(existing?.modelNumber.orEmpty()) }
    var code by remember { mutableStateOf(existing?.partCode.orEmpty()) }
    var appliance by remember { mutableStateOf(existing?.applianceType ?: "AC") }
    var mrpText by remember { mutableStateOf(existing?.mrp?.toString().orEmpty()) }
    var qtyText by remember { mutableStateOf((existing?.quantity ?: 1L).toString()) }
    var specs by remember { mutableStateOf(existing?.specifications.orEmpty()) }
    var photoPath by remember { mutableStateOf(existing?.photoPath.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { saveCompressedImage(context, uri)?.let { photoPath = it } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Spare Part" else "Edit Spare Part") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(name, { name = it }, label = { Text("Part Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(code, { code = it }, label = { Text("Part Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item { OutlinedTextField(model, { model = it }, label = { Text("Model Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = appliance == t.name, onClick = { appliance = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                }
                // MRP is editable ONLY when creating a NEW part; for saved parts MRP is protected by 4000ms silent press-and-hold
                if (existing == null) {
                    item {
                        OutlinedTextField(mrpText, { mrpText = it }, label = { Text("MRP (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                item { OutlinedTextField(qtyText, { qtyText = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(specs, { specs = it }, label = { Text("Specifications") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoPath.isBlank()) "Attach Part Photo" else "Change Photo")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    onSave(
                        SparePart(
                            id = existing?.id.orEmpty(),
                            name = name.trim(),
                            brand = brand.trim(),
                            modelNumber = model.trim(),
                            partCode = code.trim(),
                            applianceType = appliance,
                            mrp = existing?.mrp ?: (mrpText.toDoubleOrNull() ?: 0.0),
                            purchasePrice = existing?.purchasePrice ?: 0.0,
                            sellingPrice = existing?.sellingPrice ?: 0.0,
                            quantity = qtyText.toLongOrNull() ?: 0L,
                            specifications = specs.trim(),
                            photoPath = photoPath
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// SCREEN 16 — AI SPARE PARTS SCANNER
@Composable
fun AiPartScannerScreen(
    scanResult: ScannedPartResult?,
    busy: Boolean,
    error: String?,
    onScanBitmap: (Bitmap) -> Unit,
    onSavePart: (SparePart) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var savedPhotoPath by remember { mutableStateOf("") }
    var pendingCamUri by remember { mutableStateOf<android.net.Uri?>(null) }

    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var mrp by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var appliance by remember { mutableStateOf("AC") }
    var specs by remember { mutableStateOf("") }

    LaunchedEffect(scanResult) {
        if (scanResult != null) {
            name = scanResult.partName
            brand = scanResult.brand
            model = scanResult.modelNumber
            code = scanResult.partCode
            mrp = scanResult.printedMrp
            appliance = scanResult.applianceType
            specs = scanResult.specifications
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = loadScaledBitmap(uri.toString(), context)
                savedPhotoPath = saveCompressedImage(context, uri).orEmpty()
                if (bmp != null) {
                    previewBitmap = bmp
                    onScanBitmap(bmp)
                }
            }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCamUri
        if (ok && uri != null) {
            scope.launch {
                val bmp = loadScaledBitmap(uri.toString(), context)
                savedPhotoPath = saveCompressedImage(context, uri).orEmpty()
                if (bmp != null) {
                    previewBitmap = bmp
                    onScanBitmap(bmp)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "AI Spare Parts Scanner", subtitle = "Gemini Vision Label Extractor", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Capture or pick a spare part label/box photo. Unreadable MRP prices stay blank — never invented.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val uri = createTempCameraUri(context)
                            pendingCamUri = uri
                            runCatching { camera.launch(uri) }
                        }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp)); Text("Camera")
                        }
                        OutlinedButton(onClick = {
                            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp)); Text("Gallery")
                        }
                    }
                    previewBitmap?.let { bmp ->
                        Spacer(Modifier.height(12.dp))
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Scanned preview", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)))
                    }
                    if (busy) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Analyzing label with Gemini Vision...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Manual Review & Confirmation", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(name, { name = it }, label = { Text("Part Name *") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(code, { code = it }, label = { Text("Part Code") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(model, { model = it }, label = { Text("Model Number") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = appliance == t.name, onClick = { appliance = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(mrp, { mrp = it }, label = { Text("Printed MRP ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(specs, { specs = it }, label = { Text("Visible Specifications") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (name.isBlank()) return@Button
                            onSavePart(
                                SparePart(
                                    name = name.trim(), brand = brand.trim(), modelNumber = model.trim(),
                                    partCode = code.trim(), applianceType = appliance,
                                    mrp = mrp.toDoubleOrNull() ?: 0.0,
                                    quantity = qty.toLongOrNull() ?: 1L,
                                    specifications = specs.trim(), photoPath = savedPhotoPath
                                )
                            )
                            onClear()
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Confirm & Save to Inventory") }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}

// SCREEN 17 — MODEL NUMBER & PART FINDER
@Composable
fun PartFinderScreen(
    summary: String,
    suggestions: List<PartFinderSuggestion>,
    busy: Boolean,
    error: String?,
    onFind: (String, String, String, String, String, Bitmap?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalHappyHomeExtras.current
    var appliance by remember { mutableStateOf("AC") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var errorCode by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { attachedBitmap = loadScaledBitmap(uri.toString(), context) }
    }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Model & Part Finder", subtitle = "AI suggestions (unverified)", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = appliance == t.name, onClick = { appliance = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(brand, { brand = it }, label = { Text("Brand (e.g. LG, Samsung)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(model, { model = it }, label = { Text("Model Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(serial, { serial = it }, label = { Text("Serial No.") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(errorCode, { errorCode = it }, label = { Text("Error Code") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text(if (attachedBitmap == null) "Photo" else "Attached")
                        }
                        Button(
                            onClick = { onFind(appliance, brand, model, serial, errorCode, attachedBitmap) },
                            enabled = !busy && (brand.isNotBlank() || model.isNotBlank() || errorCode.isNotBlank() || attachedBitmap != null),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            else Text("Find Compatible Parts")
                        }
                    }
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (summary.isNotBlank()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        StatusPill("UNVERIFIED — Confirm physically before ordering", extras.warning, extras.warningContainer)
                        Spacer(Modifier.height(8.dp))
                        Text(summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(suggestions) { s ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(s.partName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (s.partCode.isNotBlank()) StatusPill(s.partCode, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(s.reason, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("⚠ ${s.caution}", style = MaterialTheme.typography.labelSmall, color = extras.warning)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { openGoogleImageSearch(context, s.searchQuery) }) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("Google Image Search")
                    }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}

// SCREEN 18 — STOCK MOVEMENT HISTORY & MRP AUDIT LOG
@Composable
fun StockHistoryScreen(
    movements: List<StockMovement>,
    mrpAudit: List<MrpAuditEntry>,
    onBack: () -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var showAudit by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(title = "Stock & MRP Audit Trail", onBack = onBack)
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !showAudit, onClick = { showAudit = false }, label = { Text("Stock Movements (${movements.size})") })
            FilterChip(selected = showAudit, onClick = { showAudit = true }, label = { Text("MRP Audit (${mrpAudit.size})") })
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showAudit) {
                if (movements.isEmpty()) {
                    item { EmptyStatePanel("No stock movements yet", "Stock In, Out, and Job Part Usage appear here automatically.") }
                }
                items(movements.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }, key = { it.id }) { m ->
                    val isAdd = m.addedQty > 0L
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(m.partName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(m.type, if (isAdd) extras.success else extras.warning, if (isAdd) extras.successContainer else extras.warningContainer)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Prev: ${m.previousQty}  •  +${m.addedQty} / -${m.removedQty}  •  Now: ${m.currentQty}", style = MaterialTheme.typography.bodySmall)
                        if (m.reason.isNotBlank()) Text(m.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDateTime(m.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                if (mrpAudit.isEmpty()) {
                    item { EmptyStatePanel("No MRP audit records", "Changes to protected MRP values are recorded permanently here.") }
                }
                items(mrpAudit.sortedByDescending { it.changedAt?.toDate()?.time ?: 0L }, key = { it.id }) { a ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(a.partName, style = MaterialTheme.typography.titleSmall)
                        Text("Old: ${formatInr(a.oldMrp, true)}  →  New: ${formatInr(a.newMrp, true)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text("${a.changedByEmail.ifBlank { a.changedByUid }} • ${formatDateTime(a.changedAt?.toDate()?.time ?: 0L)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { BrandCreditFooter() }
        }
    }
}
