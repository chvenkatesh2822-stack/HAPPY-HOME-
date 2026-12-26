package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppCopy
import com.example.core.attemptAutoSignIn
import com.example.core.formatDate
import com.example.core.formatInr
import com.example.core.onGoogleSignInClicked
import com.example.data.model.JobStatus
import com.example.data.model.ReminderRecord
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.data.repository.SyncStatus
import com.example.ui.DashboardMetrics
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.CompactBrandBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.RevenueLineChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalHappyHomeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// SCREEN 01 — LOGIN & USER PROFILE GATE
@Composable
fun LoginScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalAppCopy.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_workshop) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_happy_home_logo) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0E17), Color(0xFF0F172A), Color(0xFF0A0E17))
                )
            )
    ) {
        AsyncImage(
            model = R.drawable.img_hero_workshop,
            contentDescription = null,
            placeholder = previewHero,
            error = previewHero,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x660A0E17),
                        0.32f to Color(0xDD0A0E17),
                        1f to Color(0xFF0A0E17)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(48.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val loginExtras = LocalHappyHomeExtras.current
                AsyncImage(
                    model = R.drawable.ic_happy_home_logo,
                    contentDescription = "HAPPY HOME Logo",
                    placeholder = previewLogo,
                    error = previewLogo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, loginExtras.neonPinkBorder, RoundedCornerShape(24.dp))
                )
                Text(
                    text = "HAPPY HOME",
                    style = MaterialTheme.typography.displaySmall.copy(
                        shadow = Shadow(
                            color = loginExtras.neonPinkGlow,
                            offset = Offset(0f, 0f),
                            blurRadius = 22f
                        )
                    ),
                    color = loginExtras.neonPink,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = copy.tagline,
                    style = MaterialTheme.typography.bodyLarge,
                    color = loginExtras.subtitleIce,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FeatureBadge(Icons.Default.Build, "Spare Parts")
                            FeatureBadge(Icons.Default.PlayCircleOutline, "Repair Videos")
                            FeatureBadge(Icons.Default.AutoAwesome, "AI Support")
                        }
                        errorMsg?.takeIf { it.isNotBlank() }?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(
                            onClick = {
                                isLoading = true
                                errorMsg = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMsg = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = copy.signInGoogle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Join our Technician Community • Free to explore • Built for every technician",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            BrandCreditFooter()
        }
    }
}

@Composable
private fun FeatureBadge(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// SCREEN 02 — HOME DASHBOARD
@Composable
fun DashboardScreen(
    technicianName: String,
    photoUrl: String,
    metrics: DashboardMetrics,
    jobs: List<ServiceJob>,
    parts: List<SparePart>,
    reminders: List<ReminderRecord>,
    syncStatus: SyncStatus,
    onOpenSearch: () -> Unit,
    onOpenJobs: () -> Unit,
    onAddJob: () -> Unit,
    onOpenJobDetail: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenPartFinder: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenWarranties: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenStockHistory: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfileHub: () -> Unit,
    onOpenSpareParts: () -> Unit,
    pendingApprovalsCount: Int = 0,
    onOpenMarketplace: () -> Unit = {},
    onOpenAdminInbox: () -> Unit = {}
) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    val lowStock = remember(parts) { parts.filter { it.quantity <= it.lowStockThreshold } }
    val upcoming = remember(reminders) { reminders.filter { !it.completed }.sortedBy { it.dueDateMillis }.take(4) }
    val recentJobs = remember(jobs) { jobs.sortedByDescending { it.jobDateMillis }.take(5) }

    val chartData = remember(jobs) {
        val dayFmt = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        val now = System.currentTimeMillis()
        val buckets = (5 downTo 0).map { offset ->
            val dayStart = now - offset * 86_400_000L
            val label = dayFmt.format(Date(dayStart))
            val sum = jobs.filter {
                val diff = dayStart - it.jobDateMillis
                diff in 0 until 86_400_000L
            }.sumOf { it.grandTotal }.toFloat()
            label to sum
        }
        buckets.map { it.first } to buckets.map { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        item {
            GlassCard(cornerRadius = 22.dp, contentPadding = 0.dp, neonAccent = true) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_hero_workshop,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.58f)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "HAPPY HOME",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        shadow = if (extras.isDark) Shadow(
                                            color = extras.neonPinkGlow,
                                            offset = Offset(0f, 0f),
                                            blurRadius = 18f
                                        ) else null
                                    ),
                                    color = extras.neonPink,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = copy.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.subtitleIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = onOpenProfileHub,
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                AsyncImage(
                                    model = photoUrl.ifBlank { R.drawable.img_technician_avatar },
                                    contentDescription = "Technician Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .border(1.75.dp, extras.neonPinkBorder, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompactBrandBadge()
                            val syncIcon = when {
                                syncStatus.hasPendingWrites -> Icons.Default.CloudUpload
                                syncStatus.fromCache -> Icons.Default.CloudOff
                                else -> Icons.Default.CloudDone
                            }
                            val syncLabel = when {
                                syncStatus.hasPendingWrites -> "Syncing"
                                syncStatus.fromCache -> "Offline"
                                else -> "Synced"
                            }
                            val syncColor = when {
                                syncStatus.hasPendingWrites -> extras.warning
                                syncStatus.fromCache -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> extras.success
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(syncIcon, contentDescription = syncLabel, tint = syncColor, modifier = Modifier.size(14.dp))
                                Text(syncLabel, style = MaterialTheme.typography.labelSmall, color = syncColor)
                            }
                        }
                    }
                }
            }
        }

        // Global Smart Search Trigger
        item {
            Surface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(16.dp),
                color = extras.glassCard,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.2.dp, extras.neonPinkBorder.copy(alpha = 0.55f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("dashboard_search_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = copy.searchHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.subtitleIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 6 Live KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(copy.todaysJobs, metrics.todaysJobs.toString(), Icons.Default.WorkOutline, MaterialTheme.colorScheme.primary, Modifier.weight(1f), onOpenJobs)
                    KpiCard(copy.pendingJobs, metrics.pendingJobs.toString(), Icons.Default.Warning, extras.warning, Modifier.weight(1f), onOpenJobs)
                    KpiCard(copy.completedJobs, metrics.completedJobs.toString(), Icons.Default.CheckCircle, extras.success, Modifier.weight(1f), onOpenJobs)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(copy.todaysCollection, formatInr(metrics.todaysCollection), Icons.Default.Payments, extras.success, Modifier.weight(1f), onOpenPayments)
                    KpiCard(copy.pendingAmount, formatInr(metrics.pendingAmount), Icons.Default.Wallet, MaterialTheme.colorScheme.error, Modifier.weight(1f), onOpenPayments)
                }
                GlassCard(onClick = onOpenAnalytics, neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(copy.monthlyRevenue, style = MaterialTheme.typography.labelMedium, color = extras.subtitleIce)
                            Text(
                                text = formatInr(metrics.monthlyRevenue),
                                style = MaterialTheme.typography.headlineMedium,
                                color = extras.priceGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = extras.priceGreen, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        if (pendingApprovalsCount > 0) {
            item {
                GlassCard(neonAccent = true, onClick = onOpenAdminInbox, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Inbox, contentDescription = null, tint = extras.neonPink, modifier = Modifier.size(24.dp))
                            Column {
                                Text("Admin Approval Inbox", style = MaterialTheme.typography.titleSmall, color = extras.brightPinkTitle, fontWeight = FontWeight.Bold)
                                Text("$pendingApprovalsCount pending payments, parts, listings & videos", style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                            }
                        }
                        StatusPill("$pendingApprovalsCount", Color(0xFF0A0E17), extras.neonPink)
                    }
                }
            }
        }

        // Quick Actions Ribbon (Reaches all screens + Marketplace & Admin Inbox)
        item {
            Text(copy.quickActions, style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(copy.newJob, Icons.Default.AddCircle, MaterialTheme.colorScheme.primary, onAddJob, "qa_new_job")
                QuickActionTile(copy.tabMarket, Icons.Default.Storefront, extras.neonPink, onOpenMarketplace, "qa_marketplace")
                QuickActionTile(copy.approvalsInbox, Icons.Default.Inbox, extras.warning, onOpenAdminInbox, "qa_admin_inbox")
                QuickActionTile(copy.allJobs, Icons.Default.WorkOutline, MaterialTheme.colorScheme.primary, onOpenJobs, "qa_all_jobs")
                QuickActionTile(copy.scanPart, Icons.Default.CameraAlt, extras.success, onOpenScanner, "qa_scanner")
                QuickActionTile(copy.partFinder, Icons.Default.TravelExplore, extras.info, onOpenPartFinder, "qa_part_finder")
                QuickActionTile(copy.invoices, Icons.Default.ReceiptLong, extras.warning, onOpenInvoices, "qa_invoices")
                QuickActionTile(copy.payments, Icons.Default.Payments, extras.success, onOpenPayments, "qa_payments")
                QuickActionTile(copy.warranties, Icons.Default.VerifiedUser, extras.info, onOpenWarranties, "qa_warranties")
                QuickActionTile(copy.expenses, Icons.Default.Wallet, MaterialTheme.colorScheme.error, onOpenExpenses, "qa_expenses")
                QuickActionTile(copy.analytics, Icons.Default.Analytics, MaterialTheme.colorScheme.tertiary, onOpenAnalytics, "qa_analytics")
                QuickActionTile(copy.stockHistory, Icons.Default.History, MaterialTheme.colorScheme.primary, onOpenStockHistory, "qa_stock_history")
                QuickActionTile(copy.backup, Icons.Default.Backup, extras.success, onOpenBackup, "qa_backup")
                QuickActionTile(copy.profileHub, Icons.Default.Person, extras.info, onOpenProfileHub, "qa_profile")
            }
        }

        // Revenue Chart
        item {
            GlassCard(onClick = onOpenAnalytics, modifier = Modifier.fillMaxWidth()) {
                Text(copy.revenueTrend, style = MaterialTheme.typography.titleMedium)
                Text("Last 6 days job billing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RevenueLineChart(
                    labels = chartData.first,
                    values = chartData.second,
                    lineColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Low Stock Alerts
        if (lowStock.isNotEmpty()) {
            item {
                GlassCard(onClick = onOpenSpareParts, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(copy.lowStockAlerts, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        StatusPill("${lowStock.size} items", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
                    }
                    Spacer(Modifier.height(8.dp))
                    lowStock.take(4).forEach { part ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${part.name} (${part.brand})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("Qty: ${part.quantity}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Upcoming Reminders
        if (upcoming.isNotEmpty()) {
            item {
                GlassCard(onClick = onOpenWarranties, modifier = Modifier.fillMaxWidth()) {
                    Text(copy.upcomingReminders, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    upcoming.forEach { rem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatDate(rem.dueDateMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(rem.type, extras.warning, extras.warningContainer)
                        }
                    }
                }
            }
        }

        // Recent Jobs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(copy.recentJobs, style = MaterialTheme.typography.titleMedium, color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenJobs)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        items(recentJobs, key = { it.id }) { job ->
            val st = JobStatus.fromRaw(job.status)
            val stColor = when (st) {
                JobStatus.COMPLETED -> extras.success
                JobStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                JobStatus.WARRANTY -> extras.neonPinkSoft
                JobStatus.PENDING -> extras.warning
            }
            val stBg = stColor.copy(alpha = 0.16f)
            GlassCard(
                onClick = { onOpenJobDetail(job.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            job.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = extras.brightPinkTitle,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${job.applianceType} • ${job.brand} ${job.modelNumber} ${if (job.errorCode.isNotBlank()) "(${job.errorCode})" else ""}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.subtitleIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(if (copy.isTelugu) st.labelTe else st.labelEn, stColor, stBg)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${job.village.ifBlank { job.mandal }} • ${formatDate(job.jobDateMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.subtitleIce
                    )
                    Text(
                        formatInr(job.grandTotal),
                        style = MaterialTheme.typography.titleSmall,
                        color = extras.priceGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item { BrandCreditFooter() }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(onClick = onClick, contentPadding = 12.dp, modifier = modifier) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalHappyHomeExtras.current.subtitleIce,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val extras = LocalHappyHomeExtras.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = extras.glassCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, extras.glassBorder),
        modifier = Modifier
            .width(86.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extras.subtitleIce,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
