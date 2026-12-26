package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.LocalAppCopy
import com.example.core.copyToClipboard
import com.example.core.decodeBase64Bitmap
import com.example.core.encodeScreenshotToBase64
import com.example.core.encodeUriToBase64Thumbnail
import com.example.core.formatDate
import com.example.core.formatInr
import com.example.core.openDialer
import com.example.core.openUpiPayIntent
import com.example.core.openWhatsApp
import com.example.core.saveBitmapToGallery
import com.example.data.model.ApplianceType
import com.example.data.model.MONETIZATION_PAYEE_NAME
import com.example.data.model.MONETIZATION_UPI_ID
import com.example.data.model.MONTHLY_PRO_PRICE_INR
import com.example.data.model.MarketplaceContact
import com.example.data.model.MarketplaceListing
import com.example.data.model.PaymentRequest
import com.example.data.model.PublicPaymentConfig
import com.example.data.model.SINGLE_UNLOCK_PRICE_INR
import com.example.data.model.UserEntitlement
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import com.example.ui.theme.PartTitleYellow
import kotlinx.coroutines.launch

@Composable
fun MarketplaceScreen(
    listings: List<MarketplaceListing>,
    isAdmin: Boolean,
    currentUserUid: String,
    language: String,
    entitlement: UserEntitlement,
    unlockedListingIds: Set<String>,
    sellerContacts: Map<String, MarketplaceContact>,
    paymentRequests: List<PaymentRequest>,
    paymentConfig: PublicPaymentConfig = PublicPaymentConfig(),
    onBack: (() -> Unit)? = null,
    onCreateListing: (MarketplaceListing, String, String, () -> Unit) -> Unit,
    onApproveListing: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    onRequestContactLoad: (String) -> Unit,
    onSubmitPayment: (String, String, String, String, String, () -> Unit) -> Unit,
    onNotify: (String) -> Unit = {},
    onOpenAdminInbox: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paywallTarget by remember { mutableStateOf<MarketplaceListing?>(null) }
    var showProPaywall by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val isProActive = entitlement.proActive && entitlement.proExpiryMillis > now
    val myPendingPayments = remember(paymentRequests, currentUserUid) {
        paymentRequests.filter { it.userId == currentUserUid }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(3)
    }

    val filtered = remember(listings, query, filter, currentUserUid, isAdmin) {
        val q = query.trim().lowercase()
        listings.filter { item ->
            val visible = isAdmin || item.status == "approved" || item.sellerUid == currentUserUid
            val fOk = when (filter) {
                "ALL" -> true
                "SELL" -> item.listingType == "SELL"
                "BUY" -> item.listingType == "BUY"
                "MINE" -> item.sellerUid == currentUserUid
                else -> item.applianceType == filter
            }
            val qOk = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.brand.lowercase().contains(q) ||
                item.modelNumber.lowercase().contains(q) ||
                item.cityArea.lowercase().contains(q)
            visible && fOk && qOk
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val pendingCount = remember(listings) { listings.count { it.status == "pending" } }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = extras.neonPink,
                contentColor = Color(0xFF0A0E17),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = {
                    Text(
                        if (language == "te") "పోస్ట్ చేయండి" else "Post Buy / Sell",
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.testTag("marketplace_post_fab")
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(
                title = if (language == "te") "మార్కెట్‌ప్లేస్ (కొనుగోలు & అమ్మకం)" else "Buy & Sell Marketplace",
                subtitle = if (isAdmin) "${filtered.size} listings • $pendingCount pending" else "${filtered.size} technician listings",
                onBack = onBack,
                actions = {
                    if (!isAdmin) {
                        TextButton(onClick = onToggleLanguage, modifier = Modifier.testTag("market_lang_toggle")) {
                            Icon(Icons.Default.Translate, contentDescription = "Language", modifier = Modifier.size(18.dp), tint = extras.neonPinkSoft)
                            Spacer(Modifier.width(4.dp))
                            Text(if (language == "te") "EN" else "తె", color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("market_sign_out")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )

            // Search bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search part, brand, model, city...", color = extras.subtitleIce.copy(alpha = 0.72f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = neonTextFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))

            // Filters
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "SELL" to "For Sale", "BUY" to "Wanted", "MINE" to "My Posts", "AC" to "AC", "REFRIGERATOR" to "Fridge", "WASHING_MACHINE" to "WM", "PCB" to "PCB")
                    .forEach { (k, label) ->
                        val sel = filter == k
                        FilterChip(
                            selected = sel,
                            onClick = { filter = k },
                            label = { Text(label) },
                            colors = neonChipColors(),
                            border = neonChipBorder(sel)
                        )
                    }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Admin quick pending banner
                if (isAdmin && pendingCount > 0) {
                    item {
                        GlassCard(neonAccent = true, onClick = onOpenAdminInbox, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("$pendingCount Marketplace listings awaiting review", style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                                    Text("Tap to open Admin Approval Inbox", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                                }
                                StatusPill("Review", Color(0xFF0A0E17), extras.neonPink)
                            }
                        }
                    }
                }

                // Pro membership / Revenue Lock status card for non-admin users
                if (!isAdmin) {
                    item {
                        GlassCard(neonAccent = isProActive, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isProActive) Icons.Default.WorkspacePremium else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (isProActive) extras.priceGreen else extras.neonPink,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isProActive) "PRO Active" else "Free Technician Plan",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isProActive) extras.priceGreen else extras.brightPinkTitle,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isProActive) {
                                                "Unlimited contact unlocks until ${formatDate(entitlement.proExpiryMillis)}"
                                            } else {
                                                "Browse freely • Unlock seller contacts from ₹$SINGLE_UNLOCK_PRICE_INR"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.subtitleIce
                                        )
                                    }
                                }
                                if (!isProActive) {
                                    Button(
                                        onClick = { showProPaywall = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = extras.neonPink, contentColor = Color(0xFF0A0E17)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("marketplace_upgrade_pro_button")
                                    ) {
                                        Text("Go Pro", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (myPendingPayments.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                myPendingPayments.forEach { req ->
                                    val badgeColor = when (req.status) {
                                        "approved" -> extras.priceGreen
                                        "rejected" -> MaterialTheme.colorScheme.error
                                        else -> extras.warning
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${if (req.planType == "MONTHLY_PRO") "Pro Plan" else "Contact Unlock"} • UTR: ${req.utrNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.subtitleIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(req.status.uppercase(), badgeColor, badgeColor.copy(alpha = 0.16f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No listings yet",
                            subtitle = "Be the first technician to list an AC, Fridge, Washing Machine, or PCB part for sale or request to buy.",
                            actionLabel = "Post Buy / Sell",
                            onAction = { showCreateDialog = true }
                        )
                    }
                }

                items(filtered, key = { it.id }) { listing ->
                    val isOwner = listing.sellerUid == currentUserUid
                    val isUnlocked = listing.id in unlockedListingIds
                    val canSeeContact = isAdmin || isOwner || isProActive || isUnlocked
                    val contact = sellerContacts[listing.id]
                    val photoBmp = remember(listing.photoBase64) { decodeBase64Bitmap(listing.photoBase64) }

                    // Automatically fetch protected contact ONLY if viewer is authorized
                    LaunchedEffect(listing.id, canSeeContact) {
                        if (canSeeContact && contact == null) {
                            onRequestContactLoad(listing.id)
                        }
                    }

                    GlassCard(
                        neonAccent = listing.status == "pending",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp.asImageBitmap(),
                                contentDescription = listing.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (listing.listingType == "BUY") "WANTED" else "FOR SALE",
                                color = if (listing.listingType == "BUY") Color(0xFF0A0E17) else Color(0xFF0A0E17),
                                containerColor = if (listing.listingType == "BUY") MaterialTheme.colorScheme.primary else extras.priceGreen
                            )
                            StatusPill(
                                text = listing.condition,
                                color = extras.subtitleIce,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            if (listing.status != "approved") {
                                StatusPill(
                                    text = listing.status.uppercase(),
                                    color = extras.warning,
                                    containerColor = extras.warningContainer
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = listing.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PartTitleYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                val meta = listOf(listing.applianceType, listing.brand, listing.modelNumber)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                                }
                            }
                            Text(
                                text = formatInr(listing.price),
                                style = MaterialTheme.typography.titleLarge,
                                color = extras.priceGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (listing.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(listing.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${listing.cityArea} • ${listing.sellerName.ifBlank { "Technician" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.subtitleIce
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // CONTACT LOCK: Phone & WhatsApp NEVER shown unless Admin, owner, active Pro, or unlocked!
                        if (canSeeContact) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extras.successContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, extras.priceGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = extras.priceGreen, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (contact != null) "Seller: ${contact.phone}" else "Loading contact...",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = extras.priceGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (contact != null) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { openDialer(context, contact.phone) },
                                                modifier = Modifier.weight(1f).testTag("market_call_${listing.id}")
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(copy.call)
                                            }
                                            Button(
                                                onClick = {
                                                    openWhatsApp(
                                                        context,
                                                        contact.whatsapp.ifBlank { contact.phone },
                                                        "Hi, I saw your listing on HAPPY HOME Marketplace: ${listing.title} (${formatInr(listing.price)})"
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                                modifier = Modifier.weight(1f).testTag("market_wa_${listing.id}")
                                            ) {
                                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(copy.whatsapp)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, extras.neonPinkBorder.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = extras.neonPink, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text("Seller Contact Locked", style = MaterialTheme.typography.labelMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                                            Text("Phone & WhatsApp hidden", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                                        }
                                    }
                                    Button(
                                        onClick = { paywallTarget = listing },
                                        colors = ButtonDefaults.buttonColors(containerColor = extras.neonPink, contentColor = Color(0xFF0A0E17)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("marketplace_unlock_${listing.id}")
                                    ) {
                                        Text("Unlock Contact", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (isAdmin) {
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (listing.status == "pending") {
                                    TextButton(onClick = { onApproveListing(listing.id) }) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = extras.priceGreen, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve", color = extras.priceGreen)
                                    }
                                }
                                IconButton(onClick = { onDeleteListing(listing.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete listing", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    if (showCreateDialog) {
        CreateMarketplaceListingDialog(
            isAdmin = isAdmin,
            language = language,
            onDismiss = { showCreateDialog = false },
            onSubmit = { listing, phone, wa ->
                onCreateListing(listing, phone, wa) { showCreateDialog = false }
            }
        )
    }

    if (paywallTarget != null || showProPaywall) {
        val target = paywallTarget
        PaywallModal(
            targetListing = target,
            paymentConfig = paymentConfig,
            onNotify = onNotify,
            onDismiss = { paywallTarget = null; showProPaywall = false },
            onSubmitPayment = { planType, utr, screenshotB64 ->
                onSubmitPayment(
                    planType,
                    utr,
                    target?.id.orEmpty(),
                    target?.title.orEmpty(),
                    screenshotB64
                ) {
                    paywallTarget = null
                    showProPaywall = false
                }
            }
        )
    }
}

@Composable
private fun CreateMarketplaceListingDialog(
    isAdmin: Boolean,
    language: String,
    onDismiss: () -> Unit,
    onSubmit: (MarketplaceListing, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var listingType by remember { mutableStateOf("SELL") }
    var title by remember { mutableStateOf("") }
    var appliance by remember { mutableStateOf("AC") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("USED") }
    var priceText by remember { mutableStateOf("") }
    var cityArea by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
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
        title = { Text(if (language == "te") "మార్కెట్ లిస్టింగ్ పోస్ట్ చేయండి" else "Post Buy / Sell Listing") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isAdmin) {
                    item {
                        Text(
                            "Admin will verify & publish your listing. Your phone number stays hidden from free viewers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = listingType == "SELL", onClick = { listingType = "SELL" }, label = { Text("Sell Part") })
                        FilterChip(selected = listingType == "BUY", onClick = { listingType = "BUY" }, label = { Text("Want to Buy") })
                    }
                }
                item { OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("market_title_input")) }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ApplianceType.entries.forEach { t ->
                            FilterChip(selected = appliance == t.name, onClick = { appliance = t.name }, label = { Text(t.labelEn) })
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brand") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = condition == "NEW", onClick = { condition = "NEW" }, label = { Text("New") })
                        FilterChip(selected = condition == "USED", onClick = { condition = "USED" }, label = { Text("Used") })
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(priceText, { priceText = it }, label = { Text("Price (₹) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cityArea, { cityArea = it }, label = { Text("City / Area *") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Your Phone * (locked privately)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(whatsapp, { whatsapp = it }, label = { Text("WhatsApp (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(description, { if (it.length <= 1500) description = it }, label = { Text("Details / Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoPreview == null) "Attach Photo" else "Change Photo")
                    }
                    photoPreview?.let { bmp ->
                        Spacer(Modifier.height(6.dp))
                        Image(bmp.asImageBitmap(), contentDescription = "Selected photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    onSubmit(
                        MarketplaceListing(
                            title = title.trim(),
                            listingType = listingType,
                            applianceType = appliance,
                            brand = brand.trim(),
                            modelNumber = model.trim(),
                            condition = condition,
                            price = price,
                            cityArea = cityArea.trim(),
                            description = description.trim(),
                            photoBase64 = photoBase64
                        ),
                        phone.trim(),
                        whatsapp.trim()
                    )
                },
                enabled = title.isNotBlank() && cityArea.isNotBlank() && phone.trim().length >= 6 && (priceText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("market_submit_button")
            ) { Text(if (isAdmin) "Publish" else "Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PaywallModal(
    targetListing: MarketplaceListing?,
    paymentConfig: PublicPaymentConfig = PublicPaymentConfig(),
    onNotify: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSubmitPayment: (planType: String, utrNumber: String, screenshotBase64: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalHappyHomeExtras.current
    var selectedPlan by remember(targetListing) {
        mutableStateOf(if (targetListing != null) "SINGLE_CONTACT" else "MONTHLY_PRO")
    }
    var utr by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var processingShot by remember { mutableStateOf(false) }
    var shotError by remember { mutableStateOf<String?>(null) }
    var savingQr by remember { mutableStateOf(false) }
    val amount = if (selectedPlan == "MONTHLY_PRO") MONTHLY_PRO_PRICE_INR else SINGLE_UNLOCK_PRICE_INR
    val activeUpiId = paymentConfig.upiId.trim().ifBlank { MONETIZATION_UPI_ID }
    val activePayeeName = paymentConfig.payeeName.trim().ifBlank { MONETIZATION_PAYEE_NAME }
    val liveQrBitmap = remember(paymentConfig.qrImageBase64) {
        decodeBase64Bitmap(paymentConfig.qrImageBase64)
    }
    val screenshotPreview = remember(screenshotBase64) {
        decodeBase64Bitmap(screenshotBase64)
    }
    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            processingShot = true
            shotError = null
            scope.launch {
                val encoded = encodeScreenshotToBase64(context, uri)
                if (encoded != null) {
                    screenshotBase64 = encoded
                } else {
                    shotError = "Could not compress screenshot. Please choose a clearer/smaller image."
                }
                processingShot = false
            }
        }
    }
    val canSubmit = !processingShot && (screenshotBase64.length >= 20 || utr.trim().length >= 6)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD905070D))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(neonAccent = true, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = extras.neonPink, modifier = Modifier.size(24.dp))
                                Text("Unlock Seller Contact", style = MaterialTheme.typography.titleLarge, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = extras.subtitleIce)
                            }
                        }
                        if (targetListing != null) {
                            Text(
                                "Listing: ${targetListing.title} (${formatInr(targetListing.price)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.subtitleIce
                            )
                        }
                    }

                    // Plan selection cards
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (targetListing != null) {
                                PlanOptionCard(
                                    title = "Single Unlock",
                                    price = "₹$SINGLE_UNLOCK_PRICE_INR",
                                    subtitle = "1 seller contact",
                                    selected = selectedPlan == "SINGLE_CONTACT",
                                    onClick = { selectedPlan = "SINGLE_CONTACT" },
                                    modifier = Modifier.weight(1f).testTag("plan_single_unlock")
                                )
                            }
                            PlanOptionCard(
                                title = "Monthly Pro",
                                price = "₹$MONTHLY_PRO_PRICE_INR/mo",
                                subtitle = "Unlimited • 30 days",
                                selected = selectedPlan == "MONTHLY_PRO",
                                onClick = { selectedPlan = "MONTHLY_PRO" },
                                modifier = Modifier.weight(1f).testTag("plan_monthly_pro")
                            )
                        }
                    }

                    // Live UPI QR Code & ID box (loaded publicly from publicConfig/payment)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Pay ₹$amount via UPI", style = MaterialTheme.typography.titleMedium, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = activePayeeName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.subtitleIce,
                                    fontWeight = FontWeight.SemiBold
                                )

                                // Uploaded QR Code on white background (clean quiet zone for scanners)
                                if (liveQrBitmap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        modifier = Modifier.size(188.dp)
                                    ) {
                                        Image(
                                            bitmap = liveQrBitmap.asImageBitmap(),
                                            contentDescription = "Admin UPI QR Code",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(10.dp)
                                        )
                                    }
                                } else {
                                    PlaceholderUpiQrCanvas(modifier = Modifier.size(140.dp))
                                    Text(
                                        text = "Admin has not uploaded a QR image yet — pay using the UPI ID or button below.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.warning
                                    )
                                }

                                // UPI ID row with explicit Copy button
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0A0E17),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeUpiId,
                                            color = extras.subtitleIce,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                copyToClipboard(context, "UPI ID", activeUpiId)
                                                onNotify("UPI ID copied: $activeUpiId")
                                            },
                                            modifier = Modifier.testTag("paywall_copy_upi_button")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Direct UPI App & Save/Download QR buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val launched = openUpiPayIntent(
                                                context = context,
                                                upiId = activeUpiId,
                                                payeeName = activePayeeName,
                                                amount = amount,
                                                note = if (selectedPlan == "MONTHLY_PRO") "HAPPY HOME Pro Plan" else "HAPPY HOME Contact Unlock"
                                            )
                                            if (!launched) {
                                                onNotify("No UPI app found. Scan the QR or copy UPI ID.")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f).testTag("paywall_upi_app_button")
                                    ) {
                                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Pay via UPI App", maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                    if (liveQrBitmap != null) {
                                        OutlinedButton(
                                            onClick = {
                                                savingQr = true
                                                scope.launch {
                                                    val res = saveBitmapToGallery(context, liveQrBitmap, "HAPPY_HOME_UPI_QR")
                                                    res.onSuccess { onNotify(it) }
                                                        .onFailure { onNotify("Could not save QR image") }
                                                    savingQr = false
                                                }
                                            },
                                            enabled = !savingQr,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.testTag("paywall_save_qr_button")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = "Download QR", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (savingQr) "Saving..." else "Download QR", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Payment Screenshot Upload (PhonePe / Slice receipt)
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (screenshotPreview != null) extras.priceGreen.copy(alpha = 0.6f) else extras.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Upload PhonePe / Slice Payment Screenshot",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extras.brightPinkTitle,
                                    fontWeight = FontWeight.Bold
                                )
                                if (screenshotPreview != null) {
                                    Image(
                                        bitmap = screenshotPreview.asImageBitmap(),
                                        contentDescription = "Payment screenshot preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0A0E17))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            screenshotPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !processingShot,
                                        modifier = Modifier.weight(1f).testTag("paywall_upload_screenshot_button")
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            when {
                                                processingShot -> "Processing..."
                                                screenshotPreview != null -> "Change Screenshot"
                                                else -> "Upload Payment Screenshot"
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (screenshotBase64.isNotBlank()) {
                                        TextButton(
                                            onClick = { screenshotBase64 = "" },
                                            modifier = Modifier.testTag("paywall_remove_screenshot_button")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove screenshot", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Remove", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                shotError?.let { err ->
                                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    // Optional UTR input (12 digits)
                    item {
                        OutlinedTextField(
                            value = utr,
                            onValueChange = { if (it.length <= 60) utr = it },
                            label = { Text("UTR / Transaction ID (12 digits, optional)") },
                            placeholder = { Text("e.g. 435912345678") },
                            singleLine = true,
                            colors = neonTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("paywall_utr_input")
                        )
                    }

                    item {
                        Button(
                            onClick = { onSubmitPayment(selectedPlan, utr.trim(), screenshotBase64) },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(containerColor = extras.neonPink, contentColor = Color(0xFF0A0E17)),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("paywall_submit_utr")
                        ) {
                            Text("Submit Payment Proof", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalHappyHomeExtras.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) extras.neonPinkContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) extras.neonPink else extras.glassBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
            Text(price, style = MaterialTheme.typography.titleMedium, color = extras.priceGreen, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
        }
    }
}

@Composable
private fun PlaceholderUpiQrCanvas(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val grid = 9
            val cell = size.width / grid
            val pattern = listOf(
                "111010111",
                "101001101",
                "111010111",
                "000110000",
                "101101101",
                "010011010",
                "111010101",
                "101001011",
                "111011110"
            )
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (pattern[r][c] == '1') {
                        drawRect(
                            color = Color(0xFF0A0E17),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.92f, cell * 0.92f)
                        )
                    }
                }
            }
        }
    }
}
