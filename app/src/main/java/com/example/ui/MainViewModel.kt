package com.example.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.startOfDayMillis
import com.example.core.startOfMonthMillis
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AppSettings
import com.example.data.model.BackupHistoryEntry
import com.example.data.model.Customer
import com.example.data.model.ExpenseRecord
import com.example.data.model.JobSparePartItem
import com.example.data.model.MarketplaceContact
import com.example.data.model.MarketplaceListing
import com.example.data.model.MrpAuditEntry
import com.example.data.model.PartSuggestion
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentRequest
import com.example.data.model.PublicPaymentConfig
import com.example.data.model.ReminderRecord
import com.example.data.model.RepairVideo
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.data.model.StockMovement
import com.example.data.model.TechnicianProfile
import com.example.data.model.UserEntitlement
import com.example.data.model.VideoComment
import com.example.data.model.VideoLike
import com.example.data.model.VideoSuggestion
import com.example.data.repository.AiRepository
import com.example.data.repository.HappyHomeRepository
import com.example.data.repository.PartFinderSuggestion
import com.example.data.repository.ScannedPartResult
import com.example.data.repository.SyncStatus
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val todaysJobs: Int = 0,
    val pendingJobs: Int = 0,
    val completedJobs: Int = 0,
    val todaysCollection: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val monthlyRevenue: Double = 0.0
)

class MainViewModel(
    val userId: String,
    val isAdmin: Boolean,
    private val repo: HappyHomeRepository,
    val aiRepo: AiRepository = AiRepository()
) : ViewModel() {

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _infoMessage = MutableStateFlow<String?>(null)
    val infoMessage: StateFlow<String?> = _infoMessage.asStateFlow()

    private val _localLanguage = MutableStateFlow("en")

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            _errorMessage.value = (fsErr ?: error).localizedMessage ?: "Cloud sync error"
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val syncStatus: StateFlow<SyncStatus> = repo.observeSyncStatus(isAdmin = isAdmin)
        .catch { emit(SyncStatus(fromCache = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SyncStatus())

    // Strictly Admin-only private business listeners (never attached for Technicians)
    val profile: StateFlow<TechnicianProfile> =
        if (isAdmin) repo.observeProfile().safeState(TechnicianProfile())
        else MutableStateFlow(TechnicianProfile(technicianName = "Technician")).asStateFlow()

    val settings: StateFlow<AppSettings> =
        if (isAdmin) repo.observeSettings().safeState(AppSettings())
        else combine(_localLanguage, flowOf(true)) { lang, dark ->
            AppSettings(darkMode = dark, language = lang)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val customers: StateFlow<List<Customer>> =
        if (isAdmin) repo.observeCustomers().safeState(emptyList())
        else MutableStateFlow(emptyList<Customer>()).asStateFlow()

    val jobs: StateFlow<List<ServiceJob>> =
        if (isAdmin) repo.observeJobs().safeState(emptyList())
        else MutableStateFlow(emptyList<ServiceJob>()).asStateFlow()

    val privateSpareParts: StateFlow<List<SparePart>> =
        if (isAdmin) repo.observePrivateSpareParts().safeState(emptyList())
        else MutableStateFlow(emptyList<SparePart>()).asStateFlow()

    val mrpAudit: StateFlow<List<MrpAuditEntry>> =
        if (isAdmin) repo.observeMrpAudit().safeState(emptyList())
        else MutableStateFlow(emptyList<MrpAuditEntry>()).asStateFlow()

    val stockMovements: StateFlow<List<StockMovement>> =
        if (isAdmin) repo.observeStockMovements().safeState(emptyList())
        else MutableStateFlow(emptyList<StockMovement>()).asStateFlow()

    val payments: StateFlow<List<PaymentRecord>> =
        if (isAdmin) repo.observePayments().safeState(emptyList())
        else MutableStateFlow(emptyList<PaymentRecord>()).asStateFlow()

    val expenses: StateFlow<List<ExpenseRecord>> =
        if (isAdmin) repo.observeExpenses().safeState(emptyList())
        else MutableStateFlow(emptyList<ExpenseRecord>()).asStateFlow()

    val reminders: StateFlow<List<ReminderRecord>> =
        if (isAdmin) repo.observeReminders().safeState(emptyList())
        else MutableStateFlow(emptyList<ReminderRecord>()).asStateFlow()

    val backups: StateFlow<List<BackupHistoryEntry>> =
        if (isAdmin) repo.observeBackups().safeState(emptyList())
        else MutableStateFlow(emptyList<BackupHistoryEntry>()).asStateFlow()

    val videoSuggestions: StateFlow<List<VideoSuggestion>> =
        if (isAdmin) repo.observeVideoSuggestions().safeState(emptyList())
        else MutableStateFlow(emptyList<VideoSuggestion>()).asStateFlow()

    // Shared community collections + user's own private AI chats
    val spareParts: StateFlow<List<SparePart>> = repo.observeSpareParts().safeState(emptyList())
    val videos: StateFlow<List<RepairVideo>> = repo.observeVideos().safeState(emptyList())
    val conversations: StateFlow<List<AiConversation>> = repo.observeConversations().safeState(emptyList())

    // Community Spare Parts/Problem Suggestions, Buy/Sell Marketplace & Monetization
    val partSuggestions: StateFlow<List<PartSuggestion>> =
        repo.observePartSuggestions(isAdmin = isAdmin).safeState(emptyList())
    val marketplaceListings: StateFlow<List<MarketplaceListing>> =
        repo.observeMarketplaceListings(isAdmin = isAdmin).safeState(emptyList())
    val paymentRequests: StateFlow<List<PaymentRequest>> =
        repo.observePaymentRequests(isAdmin = isAdmin).safeState(emptyList())
    val myEntitlement: StateFlow<UserEntitlement> =
        repo.observeMyEntitlement().safeState(UserEntitlement(userId = userId))
    val myUnlockedContacts: StateFlow<Set<String>> =
        repo.observeMyUnlockedContacts().safeState(emptySet())
    val publicPaymentConfig: StateFlow<PublicPaymentConfig> =
        repo.observePublicPaymentConfig().safeState(PublicPaymentConfig())

    private val _sellerContactsMap = MutableStateFlow<Map<String, MarketplaceContact>>(emptyMap())
    val sellerContactsMap: StateFlow<Map<String, MarketplaceContact>> = _sellerContactsMap.asStateFlow()

    // Community engagement state (likes & comments per video)
    private val _videoLikesMap = MutableStateFlow<Map<String, List<VideoLike>>>(emptyMap())
    val videoLikesMap: StateFlow<Map<String, List<VideoLike>>> = _videoLikesMap.asStateFlow()

    private val _videoCommentCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val videoCommentCounts: StateFlow<Map<String, Int>> = _videoCommentCounts.asStateFlow()

    private val _activeVideoComments = MutableStateFlow<List<VideoComment>>(emptyList())
    val activeVideoComments: StateFlow<List<VideoComment>> = _activeVideoComments.asStateFlow()

    private val likeJobs = mutableMapOf<String, Job>()
    private val commentCountJobs = mutableMapOf<String, Job>()
    private var activeCommentJob: Job? = null

    // AI Chat state
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val activeMessages: StateFlow<List<AiMessage>> = _activeMessages.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    // AI Scanner state
    private val _scannerResult = MutableStateFlow<ScannedPartResult?>(null)
    val scannerResult: StateFlow<ScannedPartResult?> = _scannerResult.asStateFlow()
    private val _scannerBusy = MutableStateFlow(false)
    val scannerBusy: StateFlow<Boolean> = _scannerBusy.asStateFlow()
    private val _scannerError = MutableStateFlow<String?>(null)
    val scannerError: StateFlow<String?> = _scannerError.asStateFlow()

    // Part Finder state
    private val _finderSummary = MutableStateFlow("")
    val finderSummary: StateFlow<String> = _finderSummary.asStateFlow()
    private val _finderSuggestions = MutableStateFlow<List<PartFinderSuggestion>>(emptyList())
    val finderSuggestions: StateFlow<List<PartFinderSuggestion>> = _finderSuggestions.asStateFlow()
    private val _finderBusy = MutableStateFlow(false)
    val finderBusy: StateFlow<Boolean> = _finderBusy.asStateFlow()
    private val _finderError = MutableStateFlow<String?>(null)
    val finderError: StateFlow<String?> = _finderError.asStateFlow()

    private var messageObserveJob: Job? = null

    init {
        if (isAdmin) {
            viewModelScope.launch {
                repo.seedInitialSampleDataIfNeeded()
            }
        }
        viewModelScope.launch {
            videos.collect { videoList ->
                val validIds = videoList.map { it.id }.filter { it.isNotBlank() }.toSet()
                // Cancel listeners for removed videos
                likeJobs.keys.toList().filter { it !in validIds }.forEach { id ->
                    likeJobs.remove(id)?.cancel()
                    _videoLikesMap.value = _videoLikesMap.value - id
                }
                commentCountJobs.keys.toList().filter { it !in validIds }.forEach { id ->
                    commentCountJobs.remove(id)?.cancel()
                    _videoCommentCounts.value = _videoCommentCounts.value - id
                }
                // Attach listeners for new videos
                validIds.forEach { vid ->
                    if (!likeJobs.containsKey(vid)) {
                        likeJobs[vid] = viewModelScope.launch {
                            repo.observeVideoLikes(vid).collect { likes ->
                                _videoLikesMap.value = _videoLikesMap.value + (vid to likes)
                            }
                        }
                    }
                    if (!commentCountJobs.containsKey(vid)) {
                        commentCountJobs[vid] = viewModelScope.launch {
                            repo.observeVideoComments(vid).collect { comments ->
                                _videoCommentCounts.value = _videoCommentCounts.value + (vid to comments.size)
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearError() { _errorMessage.value = null }
    fun clearInfo() { _infoMessage.value = null }
    fun notify(msg: String) { _infoMessage.value = msg }

    fun toggleLanguage() {
        val next = if (settings.value.language == "te") "en" else "te"
        if (isAdmin) {
            updateSettings { it.copy(language = next) }
        } else {
            _localLanguage.value = next
        }
    }

    fun selectVideoForComments(videoId: String) {
        activeCommentJob?.cancel()
        _activeVideoComments.value = emptyList()
        activeCommentJob = viewModelScope.launch {
            repo.observeVideoComments(videoId).collect { list ->
                _activeVideoComments.value = list
                _videoCommentCounts.value = _videoCommentCounts.value + (videoId to list.size)
            }
        }
    }

    fun clearActiveVideoComments() {
        activeCommentJob?.cancel()
        activeCommentJob = null
        _activeVideoComments.value = emptyList()
    }

    fun toggleVideoLike(videoId: String) {
        val currentLikes = _videoLikesMap.value[videoId].orEmpty()
        val alreadyLiked = currentLikes.any { it.userId == userId || it.id == userId }
        viewModelScope.launch {
            repo.toggleVideoLike(videoId, alreadyLiked)
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update like" }
        }
    }

    fun addVideoComment(videoId: String, text: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.addVideoComment(videoId, text)
                .onSuccess {
                    _infoMessage.value = "Comment posted"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to post comment" }
        }
    }

    fun deleteVideoComment(videoId: String, commentId: String) {
        viewModelScope.launch {
            repo.deleteVideoComment(videoId, commentId)
                .onSuccess { _infoMessage.value = "Comment removed" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Cannot delete comment" }
        }
    }

    fun submitVideoSuggestion(suggestion: VideoSuggestion, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.submitVideoSuggestion(suggestion)
                .onSuccess {
                    _infoMessage.value = "Suggestion sent to Admin for review!"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to submit suggestion" }
        }
    }

    fun approveVideoSuggestion(suggestion: VideoSuggestion) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.approveVideoSuggestion(suggestion)
                .onSuccess { _infoMessage.value = "Approved & published to Videos library!" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Approval failed" }
        }
    }

    fun rejectVideoSuggestion(suggestionId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.rejectVideoSuggestion(suggestionId)
                .onSuccess { _infoMessage.value = "Suggestion removed" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // Community Spare Parts & Problem Suggestions
    fun submitPartSuggestion(suggestion: PartSuggestion, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.submitPartSuggestion(suggestion)
                .onSuccess {
                    _infoMessage.value = "Submitted for Admin approval!"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Submission failed" }
        }
    }

    fun approvePartSuggestion(suggestion: PartSuggestion, alsoAddToCatalog: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.approvePartSuggestion(suggestion, alsoAddToCatalog)
                .onSuccess {
                    _infoMessage.value = if (alsoAddToCatalog) "Approved & published to Spare Parts!" else "Approved & published to Community Tips!"
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Approval failed" }
        }
    }

    fun rejectPartSuggestion(suggestionId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.rejectPartSuggestion(suggestionId)
                .onSuccess { _infoMessage.value = "Suggestion removed" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // Technician Buy & Sell Marketplace + Protected Contacts
    fun createMarketplaceListing(
        listing: MarketplaceListing,
        sellerPhone: String,
        sellerWhatsApp: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.createMarketplaceListing(listing, sellerPhone, sellerWhatsApp)
                .onSuccess {
                    _infoMessage.value = if (isAdmin) "Listing published!" else "Listing submitted for Admin approval!"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Could not publish listing" }
        }
    }

    fun approveMarketplaceListing(listingId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.approveMarketplaceListing(listingId)
                .onSuccess { _infoMessage.value = "Listing approved & live in Marketplace!" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Approval failed" }
        }
    }

    fun deleteMarketplaceListing(listingId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteMarketplaceListing(listingId)
                .onSuccess {
                    _sellerContactsMap.value = _sellerContactsMap.value - listingId
                    _infoMessage.value = "Listing deleted"
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun fetchSellerContactIfAuthorized(listingId: String) {
        if (_sellerContactsMap.value.containsKey(listingId)) return
        viewModelScope.launch {
            repo.getMarketplaceContact(listingId)
                .onSuccess { contact ->
                    if (contact != null) {
                        _sellerContactsMap.value = _sellerContactsMap.value + (listingId to contact)
                    }
                }
                .onFailure {
                    _errorMessage.value = "Contact is locked. Upgrade to Pro or unlock this contact."
                }
        }
    }

    // Monetization: UPI Payment Requests & Admin Verification
    fun submitPaymentRequest(
        planType: String,
        utrNumber: String,
        listingId: String = "",
        listingTitle: String = "",
        screenshotBase64: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.submitPaymentRequest(planType, utrNumber, listingId, listingTitle, screenshotBase64)
                .onSuccess {
                    _infoMessage.value = "Payment proof submitted! Admin will verify shortly."
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Submission failed" }
        }
    }

    fun approvePaymentRequest(request: PaymentRequest) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.approvePaymentRequest(request)
                .onSuccess {
                    _infoMessage.value = if (request.planType == "MONTHLY_PRO") {
                        "Monthly Pro activated for 30 days!"
                    } else {
                        "Single contact unlocked for user!"
                    }
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Approval failed" }
        }
    }

    fun rejectPaymentRequest(requestId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.rejectPaymentRequest(requestId)
                .onSuccess { _infoMessage.value = "Payment request rejected" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Reject failed" }
        }
    }

    fun savePublicPaymentConfig(config: PublicPaymentConfig, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.savePublicPaymentConfig(config)
                .onSuccess {
                    _infoMessage.value = "Payment & QR Code settings saved!"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save QR settings" }
        }
    }

    fun computeMetrics(jobsList: List<ServiceJob>, paymentsList: List<PaymentRecord>): DashboardMetrics {
        val today = startOfDayMillis()
        val month = startOfMonthMillis()
        val todaysJobs = jobsList.count { it.jobDateMillis >= today }
        val pendingJobs = jobsList.count { it.status == "PENDING" || it.status == "IN_PROGRESS" }
        val completedJobs = jobsList.count { it.status == "COMPLETED" }
        val todaysCollection = paymentsList.filter { it.paymentDateMillis >= today }.sumOf { it.amount }
        val pendingAmount = jobsList.sumOf { it.pendingAmount.coerceAtLeast(0.0) }
        val monthlyRevenue = jobsList.filter { it.jobDateMillis >= month }.sumOf { it.grandTotal }
        return DashboardMetrics(todaysJobs, pendingJobs, completedJobs, todaysCollection, pendingAmount, monthlyRevenue)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        if (!isAdmin) return
        viewModelScope.launch {
            val next = transform(settings.value)
            repo.saveSettings(next).onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveProfile(profile: TechnicianProfile, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveProfile(profile)
                .onSuccess {
                    _infoMessage.value = "Profile saved"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveJob(job: ServiceJob, prevParts: List<JobSparePartItem>, onDone: (String) -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveServiceJob(job, prevParts, spareParts.value)
                .onSuccess { id ->
                    _infoMessage.value = "Service job saved"
                    onDone(id)
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to save job" }
        }
    }

    fun deleteJob(jobId: String, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteDocument("service_jobs", jobId)
                .onSuccess {
                    _infoMessage.value = "Job deleted"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveSparePart(part: SparePart, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveSparePart(part)
                .onSuccess {
                    _infoMessage.value = "Spare part saved"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteSparePart(partId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteSparePart(partId)
                .onSuccess { _infoMessage.value = "Part deleted" }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun commitMrpEdit(part: SparePart, newMrp: Double) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.updateMrpWithAudit(part, newMrp)
                .onSuccess { _infoMessage.value = "MRP updated" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "MRP update failed" }
        }
    }

    fun adjustStock(part: SparePart, delta: Long, type: String, reason: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.adjustStock(part, delta, type, reason)
                .onSuccess { _infoMessage.value = "Stock updated" }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun recordPayment(payment: PaymentRecord, job: ServiceJob?, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.recordPayment(payment, job)
                .onSuccess {
                    _infoMessage.value = "Payment recorded"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveExpense(expense: ExpenseRecord, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveExpense(expense)
                .onSuccess {
                    _infoMessage.value = "Expense saved"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteExpense(id: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteDocument("expenses", id)
                .onSuccess { _infoMessage.value = "Expense removed" }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveReminder(reminder: ReminderRecord, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveReminder(reminder)
                .onSuccess {
                    _infoMessage.value = "Reminder saved"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteReminder(id: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteDocument("reminders", id)
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun saveVideo(video: RepairVideo, onDone: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.saveVideo(video)
                .onSuccess {
                    _infoMessage.value = "Video saved"
                    onDone()
                }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun deleteVideo(id: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteVideo(id)
                .onSuccess { _infoMessage.value = "Video deleted" }
                .onFailure { _errorMessage.value = it.localizedMessage }
        }
    }

    fun startNewChat() {
        messageObserveJob?.cancel()
        _activeConversationId.value = null
        _activeMessages.value = emptyList()
        _aiError.value = null
        _aiStreamingText.value = null
    }

    fun selectConversation(convId: String) {
        _activeConversationId.value = convId
        _aiError.value = null
        messageObserveJob?.cancel()
        messageObserveJob = viewModelScope.launch {
            repo.observeMessages(convId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _aiError.value = (fsErr ?: error).localizedMessage
                }
                .collect { _activeMessages.value = it }
        }
    }

    fun sendAiMessage(prompt: String, bitmap: Bitmap?, localImagePath: String = "") {
        if (prompt.isBlank() && bitmap == null) return
        val cleanPrompt = prompt.ifBlank { "Please analyze this appliance component image and explain the fault and testing steps." }
        viewModelScope.launch {
            _aiBusy.value = true
            _aiError.value = null
            _aiStreamingText.value = ""
            val lang = settings.value.language
            val convId = _activeConversationId.value ?: run {
                val res = repo.createOrUpdateConversation(null, cleanPrompt.take(50), cleanPrompt, lang)
                val newId = res.getOrElse {
                    _aiBusy.value = false
                    _aiStreamingText.value = null
                    _aiError.value = it.localizedMessage ?: "Failed to create chat thread"
                    return@launch
                }
                selectConversation(newId)
                newId
            }

            val history = _activeMessages.value.map { msg ->
                content(role = if (msg.role == "model") "model" else "user") {
                    text(msg.text)
                }
            }

            repo.addAiMessage(convId, "user", cleanPrompt, localImagePath)
            val reply = aiRepo.sendTechnicianMessage(
                history = history,
                userPrompt = cleanPrompt,
                image = bitmap,
                preferTelugu = lang == "te",
                onStreamChunk = { partial -> _aiStreamingText.value = partial }
            )
            _aiStreamingText.value = null
            reply.onSuccess { text ->
                repo.addAiMessage(convId, "model", text)
                repo.createOrUpdateConversation(convId, cleanPrompt.take(50), text.take(120), lang)
            }.onFailure { err ->
                _aiError.value = err.localizedMessage ?: "AI Assistant failed. Please retry."
            }
            _aiBusy.value = false
        }
    }

    fun scanPart(bitmap: Bitmap) {
        if (!isAdmin) return
        viewModelScope.launch {
            _scannerBusy.value = true
            _scannerError.value = null
            _scannerResult.value = null
            aiRepo.scanSparePartImage(bitmap)
                .onSuccess { _scannerResult.value = it }
                .onFailure { _scannerError.value = it.localizedMessage ?: "Scan failed" }
            _scannerBusy.value = false
        }
    }

    fun clearScanner() {
        _scannerResult.value = null
        _scannerError.value = null
    }

    fun findParts(appliance: String, brand: String, model: String, serial: String, errorCode: String, bitmap: Bitmap?) {
        if (!isAdmin) return
        viewModelScope.launch {
            _finderBusy.value = true
            _finderError.value = null
            _finderSuggestions.value = emptyList()
            _finderSummary.value = ""
            aiRepo.findCompatibleParts(appliance, brand, model, serial, errorCode, bitmap)
                .onSuccess { (summary, items) ->
                    _finderSummary.value = summary
                    _finderSuggestions.value = items
                }
                .onFailure { _finderError.value = it.localizedMessage ?: "Part finder failed" }
            _finderBusy.value = false
        }
    }

    fun logBackup(format: String, summary: String, total: Long) {
        if (!isAdmin) return
        viewModelScope.launch {
            repo.logBackup(format, summary, total)
        }
    }

    fun restoreFromJsonBundle(
        customersToAdd: List<Customer>,
        partsToAdd: List<SparePart>,
        jobsToAdd: List<ServiceJob>,
        expensesToAdd: List<ExpenseRecord>,
        videosToAdd: List<RepairVideo>,
        onDone: (String) -> Unit
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            var count = 0L
            customersToAdd.forEach { if (repo.saveCustomer(it).isSuccess) count++ }
            partsToAdd.forEach { if (repo.saveSparePart(it).isSuccess) count++ }
            jobsToAdd.forEach { if (repo.saveServiceJob(it).isSuccess) count++ }
            expensesToAdd.forEach { if (repo.saveExpense(it).isSuccess) count++ }
            videosToAdd.forEach { if (repo.saveVideo(it).isSuccess) count++ }
            repo.logBackup("RESTORE", "Restored $count records from JSON backup", count)
            val msg = "Restored $count records"
            _infoMessage.value = msg
            onDone(msg)
        }
    }
}
