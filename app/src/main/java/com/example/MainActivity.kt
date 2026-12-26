package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppCopy
import com.example.core.LocalAppCopy
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.model.Customer
import com.example.data.model.ServiceJob
import com.example.data.model.isAdminUser
import com.example.data.repository.HappyHomeRepository
import com.example.ui.MainViewModel
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AddEditJobScreen
import com.example.ui.screens.AdminApprovalInboxScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiPartScannerScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.Customer360Screen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.InvoiceScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.PartFinderScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.RepairVideosScreen
import com.example.ui.screens.ServiceJobsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SparePartsInventoryScreen
import com.example.ui.screens.StockHistoryScreen
import com.example.ui.screens.TechnicianProfileHubScreen
import com.example.ui.screens.UniversalSearchScreen
import com.example.ui.screens.WarrantyCenterScreen
import com.example.ui.theme.HappyHomeTheme
import com.example.ui.theme.LocalHappyHomeExtras
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed class AppRoute {
    // 5 Primary Bottom Tabs
    data object Home : AppRoute()
    data object SpareParts : AppRoute()
    data object Videos : AppRoute()
    data object AiAssistant : AppRoute()
    data object Settings : AppRoute()

    // Secondary Screens (Completing all 20 screens)
    data object JobsList : AppRoute()
    data class AddEditJob(val jobId: String? = null, val customerId: String? = null) : AppRoute()
    data class Customer360(val customerId: String) : AppRoute()
    data object Analytics : AppRoute()
    data object Search : AppRoute()
    data class Invoice(val jobId: String? = null) : AppRoute()
    data object Payments : AppRoute()
    data object Warranties : AppRoute()
    data object Expenses : AppRoute()
    data object AiScanner : AppRoute()
    data object PartFinder : AppRoute()
    data object StockHistory : AppRoute()
    data object BackupRestore : AppRoute()
    data object ProfileHub : AppRoute()
    data object Marketplace : AppRoute()
    data object AdminInbox : AppRoute()
}

private data class PrimaryTabItem(
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: (AppCopy) -> String,
    val testTag: String
)

private val primaryTabs = listOf(
    PrimaryTabItem(AppRoute.Home, Icons.Filled.Home, Icons.Outlined.Home, { it.tabHome }, "tab_home"),
    PrimaryTabItem(AppRoute.SpareParts, Icons.Filled.Build, Icons.Outlined.Build, { it.tabParts }, "tab_parts"),
    PrimaryTabItem(AppRoute.Videos, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, { it.tabVideos }, "tab_videos"),
    PrimaryTabItem(AppRoute.AiAssistant, Icons.Filled.SmartToy, Icons.Outlined.SmartToy, { it.tabAi }, "tab_ai"),
    PrimaryTabItem(AppRoute.Settings, Icons.Filled.Settings, Icons.Outlined.Settings, { it.tabSettings }, "tab_settings")
)

private val technicianTabs = listOf(
    PrimaryTabItem(AppRoute.SpareParts, Icons.Filled.Build, Icons.Outlined.Build, { it.tabParts }, "tab_parts"),
    PrimaryTabItem(AppRoute.Marketplace, Icons.Filled.Storefront, Icons.Outlined.Storefront, { it.tabMarket }, "tab_market"),
    PrimaryTabItem(AppRoute.Videos, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, { it.tabVideos }, "tab_videos"),
    PrimaryTabItem(AppRoute.AiAssistant, Icons.Filled.SmartToy, Icons.Outlined.SmartToy, { it.tabAi }, "tab_ai")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            HappyHomeRoot()
        }
    }
}

@Composable
private fun HappyHomeRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        HappyHomeTheme(darkTheme = true, language = "en") {
            CompositionLocalProvider(LocalAppCopy provides AppCopy(isTelugu = false)) {
                LoginScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        }
    } else {
        val uid = user.uid
        val isAdmin = user.isEmailVerified && isAdminUser(user.email)
        key(uid, isAdmin) {
            AuthenticatedHappyHomeApp(uid = uid, isAdmin = isAdmin)
        }
    }
}

@Composable
private fun AuthenticatedHappyHomeApp(uid: String, isAdmin: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MainViewModel = viewModel(
        key = "${uid}_$isAdmin",
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                MainViewModel(
                    userId = uid,
                    isAdmin = isAdmin,
                    repo = HappyHomeRepository(db)
                )
            }
        }
    )

    val settings by vm.settings.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val jobs by vm.jobs.collectAsStateWithLifecycle()
    val spareParts by vm.spareParts.collectAsStateWithLifecycle()
    val privateSpareParts by vm.privateSpareParts.collectAsStateWithLifecycle()
    val mrpAudit by vm.mrpAudit.collectAsStateWithLifecycle()
    val stockMovements by vm.stockMovements.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val videos by vm.videos.collectAsStateWithLifecycle()
    val videoLikesMap by vm.videoLikesMap.collectAsStateWithLifecycle()
    val videoCommentCounts by vm.videoCommentCounts.collectAsStateWithLifecycle()
    val activeVideoComments by vm.activeVideoComments.collectAsStateWithLifecycle()
    val videoSuggestions by vm.videoSuggestions.collectAsStateWithLifecycle()
    val partSuggestions by vm.partSuggestions.collectAsStateWithLifecycle()
    val marketplaceListings by vm.marketplaceListings.collectAsStateWithLifecycle()
    val paymentRequests by vm.paymentRequests.collectAsStateWithLifecycle()
    val myEntitlement by vm.myEntitlement.collectAsStateWithLifecycle()
    val myUnlockedContacts by vm.myUnlockedContacts.collectAsStateWithLifecycle()
    val paymentConfig by vm.publicPaymentConfig.collectAsStateWithLifecycle()
    val sellerContactsMap by vm.sellerContactsMap.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val messages by vm.activeMessages.collectAsStateWithLifecycle()
    val streamingText by vm.aiStreamingText.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val scannerResult by vm.scannerResult.collectAsStateWithLifecycle()
    val scannerBusy by vm.scannerBusy.collectAsStateWithLifecycle()
    val scannerError by vm.scannerError.collectAsStateWithLifecycle()
    val finderSummary by vm.finderSummary.collectAsStateWithLifecycle()
    val finderSuggestions by vm.finderSuggestions.collectAsStateWithLifecycle()
    val finderBusy by vm.finderBusy.collectAsStateWithLifecycle()
    val finderError by vm.finderError.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val errorMessage by vm.errorMessage.collectAsStateWithLifecycle()
    val infoMessage by vm.infoMessage.collectAsStateWithLifecycle()

    val pendingApprovalsCount = remember(paymentRequests, partSuggestions, marketplaceListings, videoSuggestions) {
        paymentRequests.count { it.status == "pending" } +
            partSuggestions.count { it.status == "pending" } +
            marketplaceListings.count { it.status == "pending" } +
            videoSuggestions.count { it.status == "PENDING" }
    }

    val startTab = if (isAdmin) AppRoute.Home else AppRoute.SpareParts
    val visibleTabs = remember(isAdmin) {
        if (isAdmin) primaryTabs else technicianTabs
    }

    val backStack = remember(isAdmin) { mutableStateListOf<AppRoute>(startTab) }
    val currentRoute = backStack.lastOrNull() ?: startTab

    val isPrimaryRoute = currentRoute is AppRoute.Home ||
        currentRoute is AppRoute.SpareParts ||
        currentRoute is AppRoute.Videos ||
        currentRoute is AppRoute.AiAssistant ||
        currentRoute is AppRoute.Settings ||
        (!isAdmin && currentRoute is AppRoute.Marketplace)

    fun navigateTo(route: AppRoute) {
        if (!isAdmin) {
            // Technicians can only view shared community tabs + Marketplace
            if (route !is AppRoute.SpareParts &&
                route !is AppRoute.Marketplace &&
                route !is AppRoute.Videos &&
                route !is AppRoute.AiAssistant
            ) return
        }
        if (currentRoute != route) backStack.add(route)
    }

    fun selectTab(tab: AppRoute) {
        if (!isAdmin &&
            tab !is AppRoute.SpareParts &&
            tab !is AppRoute.Marketplace &&
            tab !is AppRoute.Videos &&
            tab !is AppRoute.AiAssistant
        ) return
        backStack.clear()
        backStack.add(tab)
    }

    fun popBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        else if (currentRoute != startTab) selectTab(startTab)
    }

    BackHandler(enabled = backStack.size > 1 || currentRoute != startTab) {
        popBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearError()
        }
    }
    LaunchedEffect(infoMessage) {
        infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearInfo()
        }
    }

    val copy = remember(settings.language) { AppCopy(isTelugu = settings.language == "te") }
    val metrics = remember(jobs, payments) { vm.computeMetrics(jobs, payments) }

    HappyHomeTheme(darkTheme = settings.darkMode, language = settings.language) {
        CompositionLocalProvider(LocalAppCopy provides copy) {
            WallpaperBackdrop(settings = settings) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (isPrimaryRoute) {
                            val extras = LocalHappyHomeExtras.current
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    extras.neonPink.copy(alpha = 0.55f),
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                                    extras.neonPink.copy(alpha = 0.55f)
                                                )
                                            )
                                        )
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    visibleTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectTab(tab.route) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = extras.neonPink,
                                                selectedTextColor = extras.neonPinkSoft,
                                                indicatorColor = extras.neonPinkContainer,
                                                unselectedIconColor = extras.subtitleIce.copy(alpha = 0.85f),
                                                unselectedTextColor = extras.subtitleIce.copy(alpha = 0.85f)
                                            ),
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label(copy)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label(copy),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = currentRoute, label = "route") { route ->
                            val safeRoute = if (!isAdmin &&
                                route !is AppRoute.SpareParts &&
                                route !is AppRoute.Marketplace &&
                                route !is AppRoute.Videos &&
                                route !is AppRoute.AiAssistant
                            ) AppRoute.SpareParts else route
                            when (safeRoute) {
                                is AppRoute.Home -> DashboardScreen(
                                    technicianName = profile.technicianName,
                                    photoUrl = profile.photoUrl,
                                    metrics = metrics,
                                    jobs = jobs,
                                    parts = spareParts,
                                    reminders = reminders,
                                    syncStatus = syncStatus,
                                    onOpenSearch = { navigateTo(AppRoute.Search) },
                                    onOpenJobs = { navigateTo(AppRoute.JobsList) },
                                    onAddJob = { navigateTo(AppRoute.AddEditJob()) },
                                    onOpenJobDetail = { id -> navigateTo(AppRoute.AddEditJob(jobId = id)) },
                                    onOpenScanner = { navigateTo(AppRoute.AiScanner) },
                                    onOpenPartFinder = { navigateTo(AppRoute.PartFinder) },
                                    onOpenAnalytics = { navigateTo(AppRoute.Analytics) },
                                    onOpenInvoices = { navigateTo(AppRoute.Invoice()) },
                                    onOpenPayments = { navigateTo(AppRoute.Payments) },
                                    onOpenWarranties = { navigateTo(AppRoute.Warranties) },
                                    onOpenExpenses = { navigateTo(AppRoute.Expenses) },
                                    onOpenStockHistory = { navigateTo(AppRoute.StockHistory) },
                                    onOpenBackup = { navigateTo(AppRoute.BackupRestore) },
                                    onOpenProfileHub = { navigateTo(AppRoute.ProfileHub) },
                                    onOpenSpareParts = { selectTab(AppRoute.SpareParts) },
                                    pendingApprovalsCount = pendingApprovalsCount,
                                    onOpenMarketplace = { navigateTo(AppRoute.Marketplace) },
                                    onOpenAdminInbox = { navigateTo(AppRoute.AdminInbox) }
                                )

                                is AppRoute.SpareParts -> SparePartsInventoryScreen(
                                    parts = spareParts,
                                    isAdmin = isAdmin,
                                    currentUserUid = uid,
                                    language = settings.language,
                                    partSuggestions = partSuggestions,
                                    onSavePart = { vm.saveSparePart(it) },
                                    onDeletePart = { vm.deleteSparePart(it) },
                                    onUpdateMrp = { part, newMrp -> vm.commitMrpEdit(part, newMrp) },
                                    onAdjustStock = { part, delta, type, reason -> vm.adjustStock(part, delta, type, reason) },
                                    onSubmitPartSuggestion = { sug, done -> vm.submitPartSuggestion(sug, done) },
                                    onOpenAdminInbox = { navigateTo(AppRoute.AdminInbox) },
                                    onOpenScanner = { navigateTo(AppRoute.AiScanner) },
                                    onOpenPartFinder = { navigateTo(AppRoute.PartFinder) },
                                    onOpenStockHistory = { navigateTo(AppRoute.StockHistory) },
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onSignOut = { signOutUser(credentialManager, scope) }
                                )

                                is AppRoute.Marketplace -> MarketplaceScreen(
                                    listings = marketplaceListings,
                                    isAdmin = isAdmin,
                                    currentUserUid = uid,
                                    language = settings.language,
                                    entitlement = myEntitlement,
                                    unlockedListingIds = myUnlockedContacts,
                                    sellerContacts = sellerContactsMap,
                                    paymentRequests = paymentRequests,
                                    paymentConfig = paymentConfig,
                                    onBack = if (isAdmin) ({ popBack() }) else null,
                                    onCreateListing = { listing, phone, wa, done ->
                                        vm.createMarketplaceListing(listing, phone, wa, done)
                                    },
                                    onApproveListing = { id -> vm.approveMarketplaceListing(id) },
                                    onDeleteListing = { id -> vm.deleteMarketplaceListing(id) },
                                    onRequestContactLoad = { id -> vm.fetchSellerContactIfAuthorized(id) },
                                    onSubmitPayment = { plan, utr, listingId, title, screenshotB64, done ->
                                        vm.submitPaymentRequest(plan, utr, listingId, title, screenshotB64, done)
                                    },
                                    onNotify = { vm.notify(it) },
                                    onOpenAdminInbox = { navigateTo(AppRoute.AdminInbox) },
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onSignOut = { signOutUser(credentialManager, scope) }
                                )

                                is AppRoute.AdminInbox -> AdminApprovalInboxScreen(
                                    paymentRequests = paymentRequests,
                                    partSuggestions = partSuggestions,
                                    marketplaceListings = marketplaceListings,
                                    videoSuggestions = videoSuggestions,
                                    onApprovePayment = { vm.approvePaymentRequest(it) },
                                    onRejectPayment = { vm.rejectPaymentRequest(it) },
                                    onApprovePart = { sug, addToCat -> vm.approvePartSuggestion(sug, addToCat) },
                                    onRejectPart = { vm.rejectPartSuggestion(it) },
                                    onApproveListing = { vm.approveMarketplaceListing(it) },
                                    onDeleteListing = { vm.deleteMarketplaceListing(it) },
                                    onApproveVideo = { vm.approveVideoSuggestion(it) },
                                    onRejectVideo = { vm.rejectVideoSuggestion(it) },
                                    onBack = { popBack() }
                                )

                                is AppRoute.Videos -> RepairVideosScreen(
                                    videos = videos,
                                    isAdmin = isAdmin,
                                    currentUserUid = uid,
                                    currentUserDisplayName = Firebase.auth.currentUser?.displayName.orEmpty(),
                                    language = settings.language,
                                    likesByVideo = videoLikesMap,
                                    commentCountsByVideo = videoCommentCounts,
                                    activeComments = activeVideoComments,
                                    suggestions = videoSuggestions,
                                    onSaveVideo = { vm.saveVideo(it) },
                                    onDeleteVideo = { vm.deleteVideo(it) },
                                    onToggleLike = { vidId -> vm.toggleVideoLike(vidId) },
                                    onOpenComments = { vidId -> vm.selectVideoForComments(vidId) },
                                    onCloseComments = { vm.clearActiveVideoComments() },
                                    onAddComment = { vidId, text, done -> vm.addVideoComment(vidId, text, done) },
                                    onDeleteComment = { vidId, cid -> vm.deleteVideoComment(vidId, cid) },
                                    onSubmitSuggestion = { sug, done -> vm.submitVideoSuggestion(sug, done) },
                                    onApproveSuggestion = { sug -> vm.approveVideoSuggestion(sug) },
                                    onRejectSuggestion = { sugId -> vm.rejectVideoSuggestion(sugId) },
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onSignOut = { signOutUser(credentialManager, scope) }
                                )

                                is AppRoute.AiAssistant -> AiAssistantScreen(
                                    language = settings.language,
                                    conversations = conversations,
                                    messages = messages,
                                    streamingText = streamingText,
                                    busy = aiBusy,
                                    error = aiError,
                                    isAdmin = isAdmin,
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onSignOut = { signOutUser(credentialManager, scope) },
                                    onSelectConversation = { vm.selectConversation(it) },
                                    onNewChat = { vm.startNewChat() },
                                    onSendMessage = { text, bmp, path -> vm.sendAiMessage(text, bmp, path) }
                                )

                                is AppRoute.Settings -> SettingsScreen(
                                    profile = profile,
                                    settings = settings,
                                    syncStatus = syncStatus,
                                    isAdmin = isAdmin,
                                    paymentConfig = paymentConfig,
                                    onSavePaymentConfig = { cfg, done -> vm.savePublicPaymentConfig(cfg, done) },
                                    onUpdateSettings = { vm.updateSettings(it) },
                                    onOpenProfileHub = { navigateTo(AppRoute.ProfileHub) },
                                    onOpenBackup = { navigateTo(AppRoute.BackupRestore) },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )

                                is AppRoute.JobsList -> ServiceJobsScreen(
                                    jobs = jobs,
                                    onBack = { popBack() },
                                    onAddJob = { navigateTo(AppRoute.AddEditJob()) },
                                    onEditJob = { j -> navigateTo(AppRoute.AddEditJob(jobId = j.id)) },
                                    onDeleteJob = { id -> vm.deleteJob(id) },
                                    onOpenCustomer = { cid -> navigateTo(AppRoute.Customer360(cid)) },
                                    onOpenInvoice = { j -> navigateTo(AppRoute.Invoice(j.id)) }
                                )

                                is AppRoute.AddEditJob -> {
                                    val existingJob = safeRoute.jobId?.let { id -> jobs.firstOrNull { it.id == id } }
                                    val prefillCust = safeRoute.customerId?.let { cid -> customers.firstOrNull { it.id == cid } }
                                    AddEditJobScreen(
                                        existingJob = existingJob,
                                        prefillCustomer = prefillCust,
                                        sparePartsInventory = spareParts,
                                        language = settings.language,
                                        onBack = { popBack() },
                                        onSave = { job, prevParts ->
                                            vm.saveJob(job, prevParts) { popBack() }
                                        }
                                    )
                                }

                                is AppRoute.Customer360 -> {
                                    val cust = customers.firstOrNull { it.id == safeRoute.customerId } ?: Customer(id = safeRoute.customerId, name = "Customer")
                                    Customer360Screen(
                                        customer = cust,
                                        jobs = jobs,
                                        payments = payments,
                                        onBack = { popBack() },
                                        onNewJob = { c -> navigateTo(AppRoute.AddEditJob(customerId = c.id)) },
                                        onOpenInvoice = { j -> navigateTo(AppRoute.Invoice(j.id)) }
                                    )
                                }

                                is AppRoute.Analytics -> AnalyticsScreen(
                                    jobs = jobs,
                                    parts = privateSpareParts.ifEmpty { spareParts },
                                    expenses = expenses,
                                    onBack = { popBack() }
                                )

                                is AppRoute.Search -> UniversalSearchScreen(
                                    customers = customers,
                                    jobs = jobs,
                                    parts = spareParts,
                                    videos = videos,
                                    onBack = { popBack() },
                                    onOpenCustomer = { cid -> navigateTo(AppRoute.Customer360(cid)) },
                                    onOpenInvoice = { j -> navigateTo(AppRoute.Invoice(j.id)) },
                                    onOpenSpareParts = { selectTab(AppRoute.SpareParts) },
                                    onOpenVideos = { selectTab(AppRoute.Videos) }
                                )

                                is AppRoute.Invoice -> {
                                    var selected by remember(safeRoute.jobId, jobs) {
                                        mutableStateOf<ServiceJob?>(
                                            safeRoute.jobId?.let { id -> jobs.firstOrNull { it.id == id } } ?: jobs.firstOrNull()
                                        )
                                    }
                                    InvoiceScreen(
                                        selectedJob = selected,
                                        allJobs = jobs,
                                        onSelectJob = { selected = it },
                                        onBack = { popBack() }
                                    )
                                }

                                is AppRoute.Payments -> PaymentsScreen(
                                    payments = payments,
                                    jobs = jobs,
                                    onRecordPayment = { p, j -> vm.recordPayment(p, j) },
                                    onBack = { popBack() }
                                )

                                is AppRoute.Warranties -> WarrantyCenterScreen(
                                    jobs = jobs,
                                    reminders = reminders,
                                    onSaveReminder = { vm.saveReminder(it) },
                                    onDeleteReminder = { vm.deleteReminder(it) },
                                    onBack = { popBack() }
                                )

                                is AppRoute.Expenses -> ExpensesScreen(
                                    expenses = expenses,
                                    onSaveExpense = { vm.saveExpense(it) },
                                    onDeleteExpense = { vm.deleteExpense(it) },
                                    onBack = { popBack() }
                                )

                                is AppRoute.AiScanner -> AiPartScannerScreen(
                                    scanResult = scannerResult,
                                    busy = scannerBusy,
                                    error = scannerError,
                                    onScanBitmap = { bmp -> vm.scanPart(bmp) },
                                    onSavePart = { vm.saveSparePart(it) { popBack() } },
                                    onClear = { vm.clearScanner() },
                                    onBack = { popBack() }
                                )

                                is AppRoute.PartFinder -> PartFinderScreen(
                                    summary = finderSummary,
                                    suggestions = finderSuggestions,
                                    busy = finderBusy,
                                    error = finderError,
                                    onFind = { app, br, mo, se, er, bmp -> vm.findParts(app, br, mo, se, er, bmp) },
                                    onBack = { popBack() }
                                )

                                is AppRoute.StockHistory -> StockHistoryScreen(
                                    movements = stockMovements,
                                    mrpAudit = mrpAudit,
                                    onBack = { popBack() }
                                )

                                is AppRoute.BackupRestore -> BackupRestoreScreen(
                                    customers = customers,
                                    jobs = jobs,
                                    parts = spareParts,
                                    payments = payments,
                                    expenses = expenses,
                                    videos = videos,
                                    history = backups,
                                    onLogBackup = { fmt, sum, total -> vm.logBackup(fmt, sum, total) },
                                    onRestoreBundle = { c, p, j, e, v -> vm.restoreFromJsonBundle(c, p, j, e, v) {} },
                                    onBack = { popBack() }
                                )

                                is AppRoute.ProfileHub -> TechnicianProfileHubScreen(
                                    profile = profile,
                                    onSave = { vm.saveProfile(it) { popBack() } },
                                    onBack = { popBack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
