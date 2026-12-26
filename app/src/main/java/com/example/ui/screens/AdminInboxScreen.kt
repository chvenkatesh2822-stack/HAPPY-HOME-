package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.copyToClipboard
import com.example.core.decodeBase64Bitmap
import com.example.core.formatDateTime
import com.example.core.formatInr
import com.example.core.isSafeHttpUrl
import com.example.core.openExternalUrl
import com.example.data.model.MarketplaceListing
import com.example.data.model.PartSuggestion
import com.example.data.model.PaymentRequest
import com.example.data.model.VideoSuggestion
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.theme.LocalHappyHomeExtras
import com.example.ui.theme.PartTitleYellow

// Strictly Admin-only unified Approval Inbox & Payment Verification Panel
@Composable
fun AdminApprovalInboxScreen(
    paymentRequests: List<PaymentRequest>,
    partSuggestions: List<PartSuggestion>,
    marketplaceListings: List<MarketplaceListing>,
    videoSuggestions: List<VideoSuggestion>,
    onApprovePayment: (PaymentRequest) -> Unit,
    onRejectPayment: (String) -> Unit,
    onApprovePart: (PartSuggestion, Boolean) -> Unit,
    onRejectPart: (String) -> Unit,
    onApproveListing: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    onApproveVideo: (VideoSuggestion) -> Unit,
    onRejectVideo: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val extras = LocalHappyHomeExtras.current
    var tab by remember { mutableStateOf("PAYMENTS") }
    var zoomedScreenshot by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }

    val pendingPayments = remember(paymentRequests) {
        paymentRequests.filter { it.status == "pending" }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val pendingParts = remember(partSuggestions) {
        partSuggestions.filter { it.status == "pending" }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val pendingListings = remember(marketplaceListings) {
        marketplaceListings.filter { it.status == "pending" }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val pendingVideos = remember(videoSuggestions) {
        videoSuggestions.filter { it.status == "PENDING" }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val totalPending = pendingPayments.size + pendingParts.size + pendingListings.size + pendingVideos.size

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(
            title = "Admin Approval Inbox",
            subtitle = "$totalPending pending items across all queues",
            onBack = onBack
        )

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "PAYMENTS" to "Payments (${pendingPayments.size})",
                "PARTS" to "Parts (${pendingParts.size})",
                "MARKET" to "Market (${pendingListings.size})",
                "VIDEOS" to "Videos (${pendingVideos.size})"
            ).forEach { (key, label) ->
                val sel = tab == key
                FilterChip(
                    selected = sel,
                    onClick = { tab = key },
                    label = { Text(label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                    colors = neonChipColors(),
                    border = neonChipBorder(sel),
                    modifier = Modifier.testTag("inbox_tab_$key")
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                "PAYMENTS" -> {
                    if (pendingPayments.isEmpty()) {
                        item { EmptyStatePanel("No pending payments", "Technician UPI UTR verification requests appear here.") }
                    }
                    items(pendingPayments, key = { it.id }) { req ->
                        val shotBmp = remember(req.screenshotBase64) { decodeBase64Bitmap(req.screenshotBase64) }
                        GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = if (req.planType == "MONTHLY_PRO") "PRO ₹${req.amount}" else "UNLOCK ₹${req.amount}",
                                        color = Color(0xFF0A0E17),
                                        containerColor = extras.priceGreen
                                    )
                                    Text(
                                        text = if (req.planType == "MONTHLY_PRO") "Monthly Pro" else "Single Contact",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.subtitleIce
                                    )
                                }
                                Text(formatDateTime(req.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(req.userEmail.ifBlank { req.userName }, style = MaterialTheme.typography.titleMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                            if (req.listingTitle.isNotBlank()) {
                                Text("Listing: ${req.listingTitle}", style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                            }
                            if (req.utrNumber.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("UTR: ${req.utrNumber}", style = MaterialTheme.typography.titleSmall, color = PartTitleYellow, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { copyToClipboard(context, "UTR", req.utrNumber) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy UTR", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            } else {
                                Text("UTR: Not entered (verify via screenshot)", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce.copy(alpha = 0.78f))
                            }

                            // Clickable Payment Screenshot thumbnail -> opens full-screen zoom viewer
                            if (shotBmp != null) {
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0A0E17))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .clickable { zoomedScreenshot = (req.userEmail.ifBlank { "Payment Screenshot" } to shotBmp) }
                                        .testTag("payment_screenshot_thumb_${req.id}")
                                ) {
                                    Image(
                                        bitmap = shotBmp.asImageBitmap(),
                                        contentDescription = "Tap to zoom payment screenshot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xCC0A0E17),
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Text("Tap to zoom", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApprovePayment(req) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                    modifier = Modifier.weight(1f).testTag("approve_payment_${req.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Unlock", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onRejectPayment(req.id) },
                                    modifier = Modifier.testTag("reject_payment_${req.id}")
                                ) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                "PARTS" -> {
                    if (pendingParts.isEmpty()) {
                        item { EmptyStatePanel("No pending part submissions", "Community spare parts and problem reports appear here.") }
                    }
                    items(pendingParts, key = { it.id }) { sug ->
                        var addToCatalog by remember(sug.id) { mutableStateOf(sug.mrp > 0.0) }
                        val bmp = remember(sug.photoBase64) { decodeBase64Bitmap(sug.photoBase64) }
                        GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), contentDescription = sug.partName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(sug.partName, style = MaterialTheme.typography.titleMedium, color = PartTitleYellow, fontWeight = FontWeight.Bold)
                            Text(listOf(sug.applianceType, sug.brand, sug.modelNumber).filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                            Text("MRP: ${formatInr(sug.mrp, true)}", style = MaterialTheme.typography.titleSmall, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                            Text("From: ${sug.submittedByName.ifBlank { sug.submittedByEmail }} (${sug.submittedByEmail})", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            if (sug.problemNotes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(sug.problemNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = addToCatalog, onCheckedChange = { addToCatalog = it })
                                Text("Also add to public Spare Parts catalog", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApprovePart(sug, addToCatalog) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                    modifier = Modifier.weight(1f).testTag("approve_part_${sug.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Publish")
                                }
                                OutlinedButton(onClick = { onRejectPart(sug.id) }, modifier = Modifier.testTag("reject_part_${sug.id}")) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                "MARKET" -> {
                    if (pendingListings.isEmpty()) {
                        item { EmptyStatePanel("No pending marketplace posts", "Technician Buy & Sell listings awaiting approval appear here.") }
                    }
                    items(pendingListings, key = { it.id }) { item ->
                        val bmp = remember(item.photoBase64) { decodeBase64Bitmap(item.photoBase64) }
                        GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(item.listingType, Color(0xFF0A0E17), if (item.listingType == "BUY") MaterialTheme.colorScheme.primary else extras.priceGreen)
                                StatusPill(item.condition, extras.subtitleIce, MaterialTheme.colorScheme.surfaceContainerHigh)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = PartTitleYellow, fontWeight = FontWeight.Bold)
                            Text(listOf(item.applianceType, item.brand, item.modelNumber, item.cityArea).filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                            Text("Price: ${formatInr(item.price)}", style = MaterialTheme.typography.titleSmall, color = extras.priceGreen, fontWeight = FontWeight.Bold)
                            Text("Seller: ${item.sellerName} (${item.sellerEmail})", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            if (item.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApproveListing(item.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                    modifier = Modifier.weight(1f).testTag("approve_listing_${item.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Publish")
                                }
                                OutlinedButton(onClick = { onDeleteListing(item.id) }, modifier = Modifier.testTag("reject_listing_${item.id}")) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                "VIDEOS" -> {
                    if (pendingVideos.isEmpty()) {
                        item { EmptyStatePanel("No pending video suggestions", "Technician video links and topics appear here.") }
                    }
                    items(pendingVideos, key = { it.id }) { s ->
                        GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                            Text("From: ${s.submittedByName.ifBlank { s.submittedByEmail }} (${s.submittedByEmail})", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            val creditPreview = listOf(
                                s.creatorName.takeIf { it.isNotBlank() },
                                s.creatorYoutube.takeIf { it.isNotBlank() }?.let { "YT: $it" },
                                s.creatorInstagram.takeIf { it.isNotBlank() }?.let { "IG: $it" }
                            ).filterNotNull().joinToString(" • ")
                            if (creditPreview.isNotBlank()) {
                                Text("Credit: $creditPreview", style = MaterialTheme.typography.labelSmall, color = extras.neonPinkSoft, fontWeight = FontWeight.SemiBold)
                            }
                            val meta = listOf(s.applianceType, s.brand, s.modelNumber, s.errorCode).filter { it.isNotBlank() }.joinToString(" • ")
                            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = extras.subtitleIce)
                            if (s.url.isNotBlank() && isSafeHttpUrl(s.url)) {
                                TextButton(onClick = { openExternalUrl(context, s.url) }) {
                                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.url, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (s.noteToAdmin.isNotBlank()) Text("\"${s.noteToAdmin}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApproveVideo(s) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extras.priceGreen, contentColor = Color(0xFF0A0E17)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Publish")
                                }
                                OutlinedButton(onClick = { onRejectVideo(s.id) }) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            item { BrandCreditFooter() }
        }
    }

    zoomedScreenshot?.let { (label, bmp) ->
        FullScreenZoomImageDialog(
            title = label,
            bitmap = bmp,
            onDismiss = { zoomedScreenshot = null }
        )
    }
}

@Composable
private fun FullScreenZoomImageDialog(
    title: String,
    bitmap: Bitmap,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF505070D))
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xAA0A0E17))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Pinch to zoom & drag to inspect UTR / amount", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_zoom_screenshot")) {
                    Icon(Icons.Default.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }
        }
    }
}
