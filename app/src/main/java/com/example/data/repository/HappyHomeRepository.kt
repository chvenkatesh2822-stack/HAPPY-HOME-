package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.core.extractYouTubeId
import com.example.core.isSafeHttpUrl
import com.example.core.normalizeModel
import com.example.core.normalizePhone
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AppSettings
import com.example.data.model.BackupHistoryEntry
import com.example.data.model.Customer
import com.example.data.model.ExpenseRecord
import com.example.data.model.JobSparePartItem
import com.example.data.model.MONTHLY_PRO_PRICE_INR
import com.example.data.model.MarketplaceContact
import com.example.data.model.MarketplaceListing
import com.example.data.model.MrpAuditEntry
import com.example.data.model.PartSuggestion
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentRequest
import com.example.data.model.PublicPaymentConfig
import com.example.data.model.ReminderRecord
import com.example.data.model.RepairVideo
import com.example.data.model.SINGLE_UNLOCK_PRICE_INR
import com.example.data.model.ServiceJob
import com.example.data.model.SparePart
import com.example.data.model.StockMovement
import com.example.data.model.TechnicianProfile
import com.example.data.model.UnlockedContact
import com.example.data.model.UserEntitlement
import com.example.data.model.VideoComment
import com.example.data.model.VideoLike
import com.example.data.model.VideoSuggestion
import com.example.data.model.isAdminUser
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SyncStatus(
    val hasPendingWrites: Boolean = false,
    val fromCache: Boolean = false
)

class HappyHomeRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(com.example.R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud records.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && isAdminUser(user.email)
    }

    private inline fun <reified T> observeRootCollection(colName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(colName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, colName)
                    }
                    throw error
                }
        )
    }

    private inline fun <reified T> observeCollection(colName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$colName"
        emitAll(
            userRoot(uid).collection(colName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSyncStatus(isAdmin: Boolean = false): Flow<SyncStatus> = flow {
        requireUserId()
        val colRef = if (isAdmin) db.collection("spareParts") else db.collection("videos")
        emitAll(
            colRef
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncStatus(
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(SyncStatus(hasPendingWrites = false, fromCache = true))
                }
        )
    }

    fun observeProfile(): Flow<TechnicianProfile> = flow {
        val uid = requireUserId()
        val ref = userRoot(uid).collection("profile").document("main")
        emitAll(
            ref.snapshots()
                .map { snap ->
                    snap.toObject(TechnicianProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: TechnicianProfile(
                            technicianName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Venkatesh Chinthala",
                            email = auth.currentUser?.email.orEmpty(),
                            photoUrl = auth.currentUser?.photoUrl?.toString().orEmpty()
                        )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    throw error
                }
        )
    }

    fun observeSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val ref = userRoot(uid).collection("settings").document("main")
        emitAll(
            ref.snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    throw error
                }
        )
    }

    fun observeCustomers(): Flow<List<Customer>> = observeCollection("customers")
    fun observeJobs(): Flow<List<ServiceJob>> = observeCollection("service_jobs")
    fun observeSpareParts(): Flow<List<SparePart>> = observeRootCollection("spareParts")
    fun observePrivateSpareParts(): Flow<List<SparePart>> = observeCollection("spare_parts")
    fun observeMrpAudit(): Flow<List<MrpAuditEntry>> = observeCollection("mrp_audit_history")
    fun observeStockMovements(): Flow<List<StockMovement>> = observeCollection("stock_movements")
    fun observePayments(): Flow<List<PaymentRecord>> = observeCollection("payments")
    fun observeExpenses(): Flow<List<ExpenseRecord>> = observeCollection("expenses")
    fun observeReminders(): Flow<List<ReminderRecord>> = observeCollection("reminders")
    fun observeVideos(): Flow<List<RepairVideo>> = observeRootCollection("videos")
    fun observeVideoSuggestions(): Flow<List<VideoSuggestion>> = observeRootCollection("videoSuggestions")
    fun observeConversations(): Flow<List<AiConversation>> = observeCollection("ai_conversations")
    fun observeBackups(): Flow<List<BackupHistoryEntry>> = observeCollection("backup_history")

    fun observePartSuggestions(isAdmin: Boolean): Flow<List<PartSuggestion>> = flow {
        val uid = requireUserId()
        val col = db.collection("partSuggestions")
        if (isAdmin) {
            emitAll(
                col.snapshots()
                    .map { snap -> snap.toObjects(PartSuggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { emit(emptyList()) }
            )
        } else {
            val approvedFlow = col.whereEqualTo("status", "approved").snapshots()
                .map { it.toObjects(PartSuggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
            val mineFlow = col.whereEqualTo("submittedByUid", uid).snapshots()
                .map { it.toObjects(PartSuggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
            emitAll(
                combine(approvedFlow, mineFlow) { approved, mine ->
                    (approved + mine).distinctBy { it.id }
                }
            )
        }
    }

    fun observeMarketplaceListings(isAdmin: Boolean): Flow<List<MarketplaceListing>> = flow {
        val uid = requireUserId()
        val col = db.collection("marketplaceListings")
        if (isAdmin) {
            emitAll(
                col.snapshots()
                    .map { snap -> snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { emit(emptyList()) }
            )
        } else {
            val approvedFlow = col.whereEqualTo("status", "approved").snapshots()
                .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
            val mineFlow = col.whereEqualTo("sellerUid", uid).snapshots()
                .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
            emitAll(
                combine(approvedFlow, mineFlow) { approved, mine ->
                    (approved + mine).distinctBy { it.id }
                }
            )
        }
    }

    fun observePaymentRequests(isAdmin: Boolean): Flow<List<PaymentRequest>> = flow {
        val uid = requireUserId()
        val col = db.collection("paymentRequests")
        val query = if (isAdmin) col else col.whereEqualTo("userId", uid)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeMyEntitlement(): Flow<UserEntitlement> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("userEntitlements").document(uid).snapshots()
                .map { snap ->
                    snap.toObject(UserEntitlement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserEntitlement(userId = uid)
                }
                .catch { emit(UserEntitlement(userId = uid)) }
        )
    }

    fun observeMyUnlockedContacts(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("userEntitlements").document(uid).collection("unlockedContacts").snapshots()
                .map { snap ->
                    snap.toObjects(UnlockedContact::class.java)
                        .map { it.listingId.ifBlank { it.id } }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
                .catch { emit(emptySet()) }
        )
    }

    suspend fun getMarketplaceContact(listingId: String): Result<MarketplaceContact?> {
        if (listingId.isBlank()) return Result.success(null)
        return try {
            val snap = db.collection("marketplaceContacts").document(listingId).get().await()
            val contact = snap.toObject(MarketplaceContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(contact)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitPartSuggestion(suggestion: PartSuggestion): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val partName = suggestion.partName.trim().take(160)
        if (partName.isBlank()) return Result.failure(IllegalArgumentException("Part name is required"))
        val safeApp = suggestion.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Technician"
        val userEmail = auth.currentUser?.email.orEmpty().take(160)
        val ref = db.collection("partSuggestions").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                buildMap<String, Any> {
                    put("partName", partName)
                    put("brand", suggestion.brand.trim().take(100))
                    put("modelNumber", suggestion.modelNumber.trim().take(120))
                    put("applianceType", safeApp)
                    put("mrp", suggestion.mrp.coerceAtLeast(0.0))
                    put("problemNotes", suggestion.problemNotes.trim().take(2000))
                    if (suggestion.photoBase64.isNotBlank()) put("photoBase64", suggestion.photoBase64.take(185_000))
                    put("submittedByUid", uid)
                    put("submittedByName", userName.take(120))
                    put("submittedByEmail", userEmail)
                    put("status", "pending")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            ).await()
        }
    }

    suspend fun approvePartSuggestion(suggestion: PartSuggestion, alsoAddToCatalog: Boolean): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can approve spare part suggestions."))
        }
        val sugRef = db.collection("partSuggestions").document(suggestion.id)
        val safeApp = suggestion.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
        val uid = requireUserId()
        return safeWrite(OperationType.WRITE, sugRef.path) {
            val batch = db.batch()
            batch.update(
                sugRef,
                mapOf(
                    "status" to "approved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (alsoAddToCatalog) {
                val partRef = db.collection("spareParts").document()
                val privRef = userRoot(uid).collection("spare_parts").document(partRef.id)
                val pubMap = mapOf(
                    "name" to suggestion.partName.trim().take(160),
                    "brand" to suggestion.brand.trim().take(100),
                    "modelNumber" to suggestion.modelNumber.trim().take(120),
                    "normalizedModel" to normalizeModel(suggestion.modelNumber).take(120),
                    "partCode" to "",
                    "applianceType" to safeApp,
                    "mrp" to suggestion.mrp.coerceAtLeast(0.0),
                    "quantity" to 1L,
                    "lowStockThreshold" to 2L,
                    "specifications" to suggestion.problemNotes.trim().take(1000),
                    "photoPath" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val privMap = pubMap + mapOf("purchasePrice" to 0.0, "sellingPrice" to 0.0)
                batch.set(partRef, pubMap)
                batch.set(privRef, privMap)
            }
            batch.commit().await()
        }
    }

    suspend fun rejectPartSuggestion(suggestionId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can delete part suggestions."))
        }
        val sugRef = db.collection("partSuggestions").document(suggestionId)
        return safeWrite(OperationType.DELETE, sugRef.path) {
            sugRef.delete().await()
        }
    }

    suspend fun createMarketplaceListing(
        listing: MarketplaceListing,
        sellerPhone: String,
        sellerWhatsApp: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val title = listing.title.trim().take(160)
        val cleanPhone = sellerPhone.trim().take(40)
        val cleanCity = listing.cityArea.trim().take(120)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Listing title is required"))
        if (cleanPhone.length < 6) return Result.failure(IllegalArgumentException("Valid phone number is required"))
        if (cleanCity.isBlank()) return Result.failure(IllegalArgumentException("City / Area is required"))

        val safeApp = listing.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
        val safeType = if (listing.listingType == "BUY") "BUY" else "SELL"
        val safeCond = if (listing.condition == "NEW") "NEW" else "USED"
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Technician"
        val userEmail = auth.currentUser?.email.orEmpty().take(160)
        val initialStatus = if (isCurrentUserAdmin()) "approved" else "pending"

        val listingRef = db.collection("marketplaceListings").document()
        val contactRef = db.collection("marketplaceContacts").document(listingRef.id)
        return try {
            val batch = db.batch()
            batch.set(
                listingRef,
                buildMap<String, Any> {
                    put("title", title)
                    put("listingType", safeType)
                    put("applianceType", safeApp)
                    put("brand", listing.brand.trim().take(100))
                    put("modelNumber", listing.modelNumber.trim().take(120))
                    put("condition", safeCond)
                    put("price", listing.price.coerceAtLeast(0.0))
                    put("cityArea", cleanCity)
                    put("description", listing.description.trim().take(1500))
                    if (listing.photoBase64.isNotBlank()) put("photoBase64", listing.photoBase64.take(185_000))
                    put("sellerUid", uid)
                    put("sellerName", userName.take(120))
                    put("sellerEmail", userEmail)
                    put("status", initialStatus)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            )
            // Protected seller contact doc — NEVER returned to free/locked users!
            batch.set(
                contactRef,
                mapOf(
                    "listingId" to listingRef.id,
                    "sellerUid" to uid,
                    "phone" to cleanPhone,
                    "whatsapp" to sellerWhatsApp.trim().ifBlank { cleanPhone }.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(listingRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, listingRef.path)
            Result.failure(e)
        }
    }

    suspend fun approveMarketplaceListing(listingId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can approve listings."))
        }
        val ref = db.collection("marketplaceListings").document(listingId)
        return safeWrite(OperationType.UPDATE, ref.path) {
            ref.update(mapOf("status" to "approved", "updatedAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun deleteMarketplaceListing(listingId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can delete listings."))
        }
        val listingRef = db.collection("marketplaceListings").document(listingId)
        val contactRef = db.collection("marketplaceContacts").document(listingId)
        return safeWrite(OperationType.DELETE, listingRef.path) {
            val batch = db.batch()
            batch.delete(listingRef)
            batch.delete(contactRef)
            batch.commit().await()
        }
    }

    suspend fun submitPaymentRequest(
        planType: String,
        utrNumber: String,
        listingId: String = "",
        listingTitle: String = "",
        screenshotBase64: String = ""
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanUtr = utrNumber.trim().take(60)
        val cleanShot = screenshotBase64.trim()
        if (cleanShot.length > 395_000) {
            return Result.failure(IllegalArgumentException("Screenshot image is too large. Please pick a smaller image."))
        }
        if (cleanShot.length < 20 && cleanUtr.length < 6) {
            return Result.failure(IllegalArgumentException("Please upload a payment screenshot or enter a valid 12-digit UTR."))
        }
        val isPro = planType == "MONTHLY_PRO"
        if (!isPro && listingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing listing for single contact unlock"))
        }
        val amount = if (isPro) MONTHLY_PRO_PRICE_INR else SINGLE_UNLOCK_PRICE_INR
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Technician"
        val userEmail = auth.currentUser?.email.orEmpty().take(160)
        val ref = db.collection("paymentRequests").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                buildMap<String, Any> {
                    put("userId", uid)
                    put("userEmail", userEmail)
                    put("userName", userName.take(120))
                    put("planType", if (isPro) "MONTHLY_PRO" else "SINGLE_CONTACT")
                    put("amount", amount)
                    if (!isPro) put("listingId", listingId.take(128))
                    if (listingTitle.isNotBlank()) put("listingTitle", listingTitle.take(160))
                    if (cleanUtr.isNotBlank()) put("utrNumber", cleanUtr)
                    if (cleanShot.isNotBlank()) put("screenshotBase64", cleanShot)
                    put("status", "pending")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            ).await()
        }
    }

    suspend fun approvePaymentRequest(request: PaymentRequest): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can approve payment requests."))
        }
        val reqRef = db.collection("paymentRequests").document(request.id)
        val now = System.currentTimeMillis()
        val thirtyDaysMs = 30L * 86_400_000L
        return safeWrite(OperationType.UPDATE, reqRef.path) {
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf("status" to "approved", "updatedAt" to FieldValue.serverTimestamp())
            )
            if (request.planType == "MONTHLY_PRO") {
                val entRef = db.collection("userEntitlements").document(request.userId)
                batch.set(
                    entRef,
                    mapOf(
                        "userId" to request.userId,
                        "proActive" to true,
                        "proExpiryMillis" to (now + thirtyDaysMs),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (request.listingId.isNotBlank()) {
                val unlockRef = db.collection("userEntitlements")
                    .document(request.userId)
                    .collection("unlockedContacts")
                    .document(request.listingId)
                batch.set(
                    unlockRef,
                    mapOf(
                        "listingId" to request.listingId,
                        "unlockedAtMillis" to now
                    )
                )
            }
            batch.commit().await()
        }
    }

    suspend fun rejectPaymentRequest(requestId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can reject payment requests."))
        }
        val reqRef = db.collection("paymentRequests").document(requestId)
        return safeWrite(OperationType.UPDATE, reqRef.path) {
            reqRef.update(mapOf("status" to "rejected", "updatedAt" to FieldValue.serverTimestamp())).await()
        }
    }

    fun observePublicPaymentConfig(): Flow<PublicPaymentConfig> = flow {
        val uid = requireUserId()
        val ref = db.collection("publicConfig").document("payment")
        emitAll(
            ref.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PublicPaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PublicPaymentConfig()
                    } else {
                        PublicPaymentConfig()
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    emit(PublicPaymentConfig())
                }
        )
    }

    suspend fun savePublicPaymentConfig(config: PublicPaymentConfig): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can update Payment & QR settings."))
        }
        val cleanUpi = config.upiId.trim().take(120)
        val cleanPayee = config.payeeName.trim().ifBlank { "HAPPY HOMES" }.take(120)
        if (cleanUpi.length < 3 || !cleanUpi.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@ybl or name@oksbi)"))
        }
        if (config.qrImageBase64.length > 395_000) {
            return Result.failure(IllegalArgumentException("QR image is too large. Please select a clearer/smaller image."))
        }
        val ref = db.collection("publicConfig").document("payment")
        return safeWrite(OperationType.WRITE, ref.path) {
            ref.set(
                mapOf(
                    "upiId" to cleanUpi,
                    "payeeName" to cleanPayee,
                    "qrImageBase64" to config.qrImageBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeVideoLikes(videoId: String): Flow<List<VideoLike>> = flow {
        val uid = requireUserId()
        if (videoId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "videos/$videoId/likes"
        emitAll(
            db.collection("videos").document(videoId).collection("likes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeVideoComments(videoId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        if (videoId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeMessages(convId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/ai_conversations/$convId/messages"
        emitAll(
            userRoot(uid).collection("ai_conversations").document(convId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private suspend fun safeWrite(op: OperationType, path: String, block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }

    suspend fun saveProfile(profile: TechnicianProfile): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ref = userRoot(uid).collection("profile").document("main")
        return safeWrite(OperationType.WRITE, ref.path) {
            val snap = ref.get().await()
            val data = mapOf(
                "technicianName" to profile.technicianName.trim().take(120).ifBlank { "Venkatesh Chinthala" },
                "businessName" to profile.businessName.trim().take(120).ifBlank { "HAPPY HOME" },
                "phone" to profile.phone.trim().take(40),
                "email" to profile.email.trim().take(160),
                "address" to profile.address.trim().take(300),
                "village" to profile.village.trim().take(100),
                "mandal" to profile.mandal.trim().take(100),
                "district" to profile.district.trim().take(100),
                "specializations" to profile.specializations.take(10),
                "photoUrl" to profile.photoUrl.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) ref.update(data).await()
            else ref.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun saveSettings(settings: AppSettings): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ref = userRoot(uid).collection("settings").document("main")
        return safeWrite(OperationType.WRITE, ref.path) {
            val snap = ref.get().await()
            val data = mapOf(
                "darkMode" to settings.darkMode,
                "language" to if (settings.language == "te") "te" else "en",
                "wallpaperPath" to settings.wallpaperPath.take(1000),
                "overlayAlpha" to settings.overlayAlpha.coerceIn(0.0, 1.0),
                "blurRadius" to settings.blurRadius.coerceIn(0.0, 25.0),
                "seeded" to settings.seeded,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) ref.update(data).await()
            else ref.set(data + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun saveCustomer(customer: Customer): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val col = userRoot(uid).collection("customers")
        val ref = if (customer.id.isNotBlank()) col.document(customer.id) else col.document()
        return try {
            val map = buildMap<String, Any> {
                put("name", customer.name.trim().take(140))
                put("phone", customer.phone.trim().take(40))
                put("normalizedPhone", normalizePhone(customer.phone).take(40))
                put("alternatePhone", customer.alternatePhone.trim().take(40))
                put("normalizedAltPhone", normalizePhone(customer.alternatePhone).take(40))
                put("address", customer.address.trim().take(400))
                put("village", customer.village.trim().take(120))
                put("mandal", customer.mandal.trim().take(120))
                put("district", customer.district.trim().take(120))
                put("notes", customer.notes.trim().take(1000))
                customer.gpsLat?.let { put("gpsLat", it.coerceIn(-90.0, 90.0)) }
                customer.gpsLng?.let { put("gpsLng", it.coerceIn(-180.0, 180.0)) }
                if (customer.gpsMapsUrl.isNotBlank()) put("gpsMapsUrl", customer.gpsMapsUrl.take(500))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (customer.id.isNotBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveServiceJob(
        job: ServiceJob,
        previousParts: List<JobSparePartItem> = emptyList(),
        existingPartsInventory: List<SparePart> = emptyList()
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val col = userRoot(uid).collection("service_jobs")
        val ref = if (job.id.isNotBlank()) col.document(job.id) else col.document()
        return try {
            val partsTotal = job.spareParts.sumOf { (it.price.coerceAtLeast(0.0)) * it.qty.coerceAtLeast(0L) }
            val serviceAmt = job.serviceAmount.coerceAtLeast(0.0)
            val disc = job.discount.coerceAtLeast(0.0)
            val grandTotal = (partsTotal + serviceAmt - disc).coerceAtLeast(0.0)
            val paid = job.paidAmount.coerceAtLeast(0.0)
            val pending = (grandTotal - paid)
            val payStatus = when {
                grandTotal > 0 && pending <= 0.01 -> "PAID"
                paid > 0.01 -> "PARTIAL"
                else -> "UNPAID"
            }

            // Ensure a customer record exists
            val resolvedCustomerId = if (job.customerId.isNotBlank()) {
                job.customerId
            } else {
                val custRes = saveCustomer(
                    Customer(
                        name = job.customerName,
                        phone = job.customerPhone,
                        alternatePhone = job.alternatePhone,
                        address = job.address,
                        village = job.village,
                        mandal = job.mandal,
                        district = job.district,
                        gpsLat = job.gpsLat,
                        gpsLng = job.gpsLng,
                        gpsMapsUrl = job.gpsMapsUrl
                    )
                )
                custRes.getOrDefault("")
            }

            val expiryMillis = if (job.warrantyDays > 0L) {
                job.jobDateMillis + job.warrantyDays * 86_400_000L
            } else job.warrantyExpiryMillis

            val partsList = job.spareParts.take(50).map {
                mapOf(
                    "partId" to it.partId,
                    "partName" to it.partName.take(160),
                    "qty" to it.qty.coerceAtLeast(1L),
                    "price" to it.price.coerceAtLeast(0.0)
                )
            }

            val map = buildMap<String, Any> {
                put("jobCode", job.jobCode.ifBlank { "HH-${System.currentTimeMillis().toString().takeLast(5)}" }.take(60))
                put("invoiceNumber", job.invoiceNumber.ifBlank { "INV-${System.currentTimeMillis().toString().takeLast(6)}" }.take(60))
                put("customerId", resolvedCustomerId.take(128))
                put("customerName", job.customerName.trim().take(140))
                put("customerPhone", job.customerPhone.trim().take(40))
                put("normalizedPhone", normalizePhone(job.customerPhone).take(40))
                put("alternatePhone", job.alternatePhone.trim().take(40))
                put("address", job.address.trim().take(400))
                put("village", job.village.trim().take(120))
                put("mandal", job.mandal.trim().take(120))
                put("district", job.district.trim().take(120))
                put("applianceType", job.applianceType)
                put("brand", job.brand.trim().take(100))
                put("modelNumber", job.modelNumber.trim().take(120))
                put("normalizedModel", normalizeModel(job.modelNumber).take(120))
                put("serialNumber", job.serialNumber.trim().take(120))
                put("errorCode", job.errorCode.trim().take(80))
                put("problemDescription", job.problemDescription.trim().take(2000))
                put("diagnosis", job.diagnosis.trim().take(2000))
                put("repairNotes", job.repairNotes.trim().take(2000))
                put("status", job.status)
                put("spareParts", partsList)
                put("sparePartsTotal", partsTotal)
                put("serviceAmount", serviceAmt)
                put("discount", disc)
                put("grandTotal", grandTotal)
                put("paidAmount", paid)
                put("pendingAmount", pending)
                put("paymentStatus", payStatus)
                put("warrantyDays", job.warrantyDays.coerceIn(0L, 3650L))
                put("warrantyExpiryMillis", expiryMillis.coerceAtLeast(0L))
                put("warrantyDetails", job.warrantyDetails.trim().take(500))
                put("photoPaths", job.photoPaths.take(20))
                job.gpsLat?.let { put("gpsLat", it.coerceIn(-90.0, 90.0)) }
                job.gpsLng?.let { put("gpsLng", it.coerceIn(-180.0, 180.0)) }
                if (job.gpsMapsUrl.isNotBlank()) put("gpsMapsUrl", job.gpsMapsUrl.take(500))
                put("jobDateMillis", job.jobDateMillis)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (job.id.isNotBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()

            // Delta-based stock deduction with idempotency key per (job, part, qtyDelta)
            val prevMap = previousParts.filter { it.partId.isNotBlank() }.groupBy { it.partId }.mapValues { it.value.sumOf { p -> p.qty } }
            val nextMap = job.spareParts.filter { it.partId.isNotBlank() }.groupBy { it.partId }.mapValues { it.value.sumOf { p -> p.qty } }
            val allPartIds = (prevMap.keys + nextMap.keys)
            for (partId in allPartIds) {
                val delta = (nextMap[partId] ?: 0L) - (prevMap[partId] ?: 0L)
                if (delta == 0L) continue
                val invPart = existingPartsInventory.firstOrNull { it.id == partId } ?: continue
                val newQty = (invPart.quantity - delta).coerceAtLeast(0L)
                val idemKey = "job_${ref.id}_${partId}_${nextMap[partId] ?: 0L}"
                val movementRef = userRoot(uid).collection("stock_movements").document(idemKey)
                val existingMovement = movementRef.get().await()
                if (!existingMovement.exists()) {
                    val batch = db.batch()
                    batch.update(
                        userRoot(uid).collection("spare_parts").document(partId),
                        mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    batch.update(
                        db.collection("spareParts").document(partId),
                        mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    batch.set(
                        movementRef,
                        mapOf(
                            "partId" to partId,
                            "partName" to invPart.name,
                            "type" to if (delta > 0) "JOB_USAGE" else "ADJUSTMENT",
                            "previousQty" to invPart.quantity,
                            "addedQty" to if (delta < 0) -delta else 0L,
                            "removedQty" to if (delta > 0) delta else 0L,
                            "currentQty" to newQty,
                            "relatedJobId" to ref.id,
                            "reason" to "Job ${job.jobCode.ifBlank { ref.id.take(6) }}",
                            "idempotencyKey" to idemKey,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ref = userRoot(uid).collection(collection).document(docId)
        return safeWrite(OperationType.DELETE, ref.path) {
            ref.delete().await()
        }
    }

    suspend fun saveSparePart(part: SparePart): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val publicCol = db.collection("spareParts")
        val publicRef = if (part.id.isNotBlank()) publicCol.document(part.id) else publicCol.document()
        val privateRef = userRoot(uid).collection("spare_parts").document(publicRef.id)
        return try {
            val publicMap = mapOf(
                "name" to part.name.trim().take(160),
                "brand" to part.brand.trim().take(100),
                "modelNumber" to part.modelNumber.trim().take(120),
                "normalizedModel" to normalizeModel(part.modelNumber).take(120),
                "partCode" to part.partCode.trim().take(100),
                "applianceType" to part.applianceType,
                "mrp" to part.mrp.coerceAtLeast(0.0),
                "quantity" to part.quantity.coerceAtLeast(0L),
                "lowStockThreshold" to part.lowStockThreshold.coerceAtLeast(0L),
                "specifications" to part.specifications.trim().take(1000),
                "photoPath" to part.photoPath.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Keep wholesale buy/sell prices ONLY in Admin's private subcollection
            val privateMap = publicMap + mapOf(
                "purchasePrice" to part.purchasePrice.coerceAtLeast(0.0),
                "sellingPrice" to part.sellingPrice.coerceAtLeast(0.0)
            )
            val batch = db.batch()
            if (part.id.isNotBlank()) {
                val pubSnap = publicRef.get().await()
                val privSnap = privateRef.get().await()
                if (pubSnap.exists()) batch.update(publicRef, publicMap)
                else batch.set(publicRef, publicMap + ("createdAt" to FieldValue.serverTimestamp()))
                if (privSnap.exists()) batch.update(privateRef, privateMap)
                else batch.set(privateRef, privateMap + ("createdAt" to FieldValue.serverTimestamp()))
            } else {
                batch.set(publicRef, publicMap + ("createdAt" to FieldValue.serverTimestamp()))
                batch.set(privateRef, privateMap + ("createdAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(publicRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, publicRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSparePart(partId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val publicRef = db.collection("spareParts").document(partId)
        val privateRef = userRoot(uid).collection("spare_parts").document(partId)
        return safeWrite(OperationType.DELETE, publicRef.path) {
            val batch = db.batch()
            batch.delete(publicRef)
            batch.delete(privateRef)
            batch.commit().await()
        }
    }

    // Called ONLY after the uninterrupted 4000ms silent press-and-hold gate (Admin only)
    suspend fun updateMrpWithAudit(part: SparePart, newMrp: Double): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val email = auth.currentUser?.email.orEmpty()
        val publicRef = db.collection("spareParts").document(part.id)
        val privateRef = userRoot(uid).collection("spare_parts").document(part.id)
        val auditRef = userRoot(uid).collection("mrp_audit_history").document()
        return safeWrite(OperationType.UPDATE, publicRef.path) {
            val updateMap = mapOf(
                "mrp" to newMrp.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.update(publicRef, updateMap)
            val privSnap = privateRef.get().await()
            if (privSnap.exists()) batch.update(privateRef, updateMap)
            batch.set(
                auditRef,
                mapOf(
                    "partId" to part.id,
                    "partName" to part.name.take(160),
                    "oldMrp" to part.mrp.coerceAtLeast(0.0),
                    "newMrp" to newMrp.coerceAtLeast(0.0),
                    "changedByUid" to uid,
                    "changedByEmail" to email.take(160),
                    "changedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun adjustStock(
        part: SparePart,
        delta: Long,
        movementType: String,
        reason: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val publicRef = db.collection("spareParts").document(part.id)
        val privateRef = userRoot(uid).collection("spare_parts").document(part.id)
        val moveRef = userRoot(uid).collection("stock_movements").document()
        return safeWrite(OperationType.UPDATE, publicRef.path) {
            val newQty = (part.quantity + delta).coerceAtLeast(0L)
            val updateMap = mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
            val batch = db.batch()
            batch.update(publicRef, updateMap)
            val privSnap = privateRef.get().await()
            if (privSnap.exists()) batch.update(privateRef, updateMap)
            batch.set(
                moveRef,
                mapOf(
                    "partId" to part.id,
                    "partName" to part.name.take(160),
                    "type" to movementType,
                    "previousQty" to part.quantity,
                    "addedQty" to if (delta > 0) delta else 0L,
                    "removedQty" to if (delta < 0) -delta else 0L,
                    "currentQty" to newQty,
                    "relatedJobId" to "",
                    "reason" to reason.trim().take(500),
                    "idempotencyKey" to UUID.randomUUID().toString(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun recordPayment(payment: PaymentRecord, job: ServiceJob?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val idem = payment.idempotencyKey.ifBlank { "pay_${UUID.randomUUID()}" }
        val payRef = userRoot(uid).collection("payments").document(idem)
        return safeWrite(OperationType.CREATE, payRef.path) {
            val existing = payRef.get().await()
            if (existing.exists()) return@safeWrite
            val batch = db.batch()
            batch.set(
                payRef,
                mapOf(
                    "jobId" to payment.jobId.take(128),
                    "invoiceNumber" to payment.invoiceNumber.take(60),
                    "customerId" to payment.customerId.take(128),
                    "customerName" to payment.customerName.trim().take(140),
                    "amount" to payment.amount.coerceAtLeast(0.01),
                    "method" to payment.method,
                    "paymentDateMillis" to payment.paymentDateMillis,
                    "notes" to payment.notes.trim().take(500),
                    "idempotencyKey" to idem,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (job != null && job.id.isNotBlank()) {
                val newPaid = (job.paidAmount + payment.amount).coerceAtLeast(0.0)
                val newPending = job.grandTotal - newPaid
                val status = when {
                    job.grandTotal > 0 && newPending <= 0.01 -> "PAID"
                    newPaid > 0.01 -> "PARTIAL"
                    else -> "UNPAID"
                }
                batch.update(
                    userRoot(uid).collection("service_jobs").document(job.id),
                    mapOf(
                        "paidAmount" to newPaid,
                        "pendingAmount" to newPending,
                        "paymentStatus" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    suspend fun saveExpense(expense: ExpenseRecord): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val col = userRoot(uid).collection("expenses")
        val ref = if (expense.id.isNotBlank()) col.document(expense.id) else col.document()
        return safeWrite(OperationType.WRITE, ref.path) {
            val map = mapOf(
                "category" to expense.category,
                "amount" to expense.amount.coerceAtLeast(0.01),
                "expenseDateMillis" to expense.expenseDateMillis,
                "notes" to expense.notes.trim().take(1000),
                "receiptPhotoPath" to expense.receiptPhotoPath.take(1000),
                "inventoryPurchase" to (expense.inventoryPurchase || expense.category == "PARTS_PURCHASE"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (expense.id.isNotBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun saveReminder(reminder: ReminderRecord): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val col = userRoot(uid).collection("reminders")
        val ref = if (reminder.id.isNotBlank()) col.document(reminder.id) else col.document()
        return safeWrite(OperationType.WRITE, ref.path) {
            val map = mapOf(
                "customerId" to reminder.customerId.take(128),
                "customerName" to reminder.customerName.trim().take(140),
                "customerPhone" to reminder.customerPhone.trim().take(40),
                "jobId" to reminder.jobId.take(128),
                "type" to reminder.type,
                "title" to reminder.title.trim().take(200),
                "notes" to reminder.notes.trim().take(1000),
                "dueDateMillis" to reminder.dueDateMillis,
                "completed" to reminder.completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reminder.id.isNotBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun saveVideo(video: RepairVideo): Result<Unit> {
        val col = db.collection("videos")
        val ref = if (video.id.isNotBlank()) col.document(video.id) else col.document()
        val ytId = if (video.platform == "YOUTUBE") extractYouTubeId(video.originalUrl) else ""
        val thumb = video.thumbnailUrl.ifBlank {
            if (ytId.isNotBlank()) "https://img.youtube.com/vi/$ytId/hqdefault.jpg" else ""
        }
        val cleanUrl = video.originalUrl.trim().take(1000)
        return safeWrite(OperationType.WRITE, ref.path) {
            val map = mapOf(
                "title" to video.title.trim().take(200),
                "platform" to if (video.platform == "INSTAGRAM") "INSTAGRAM" else "YOUTUBE",
                "originalUrl" to cleanUrl,
                "externalVideoId" to video.externalVideoId.ifBlank { ytId }.take(100),
                "thumbnailUrl" to thumb.take(1000),
                "applianceType" to video.applianceType,
                "brand" to video.brand.trim().take(100),
                "modelNumber" to video.modelNumber.trim().take(120),
                "errorCode" to video.errorCode.trim().take(80),
                "sparePartName" to video.sparePartName.trim().take(160),
                "creatorName" to video.creatorName.trim().take(120),
                "creatorYoutube" to video.creatorYoutube.trim().take(300),
                "creatorInstagram" to video.creatorInstagram.trim().take(300),
                "favorite" to video.favorite,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (video.id.isNotBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        val ref = db.collection("videos").document(videoId)
        return safeWrite(OperationType.DELETE, ref.path) {
            ref.delete().await()
        }
    }

    suspend fun toggleVideoLike(videoId: String, currentlyLiked: Boolean): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@").orEmpty()
        val ref = db.collection("videos").document(videoId).collection("likes").document(uid)
        return safeWrite(if (currentlyLiked) OperationType.DELETE else OperationType.CREATE, ref.path) {
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "userName" to userName.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun addVideoComment(videoId: String, text: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanText = text.trim().take(1000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val name = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Technician"
        val email = auth.currentUser?.email.orEmpty().take(160)
        val ref = db.collection("videos").document(videoId).collection("comments").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to name.take(120),
                    "authorEmail" to email,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteVideoComment(videoId: String, commentId: String): Result<Unit> {
        requireUserId()
        val ref = db.collection("videos").document(videoId).collection("comments").document(commentId)
        return safeWrite(OperationType.DELETE, ref.path) {
            ref.delete().await()
        }
    }

    suspend fun submitVideoSuggestion(suggestion: VideoSuggestion): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val title = suggestion.title.trim().take(200)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Title or topic name is required"))
        val rawUrl = suggestion.url.trim()
        if (rawUrl.isNotBlank() && !isSafeHttpUrl(rawUrl)) {
            return Result.failure(IllegalArgumentException("Please enter a valid http/https video link"))
        }
        val platform = when {
            rawUrl.contains("instagram.com", ignoreCase = true) -> "INSTAGRAM"
            rawUrl.contains("youtu", ignoreCase = true) -> "YOUTUBE"
            else -> suggestion.platform.take(20).ifBlank { "YOUTUBE" }
        }
        val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Technician"
        val userEmail = auth.currentUser?.email.orEmpty().take(160)
        val ref = db.collection("videoSuggestions").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "title" to title,
                    "url" to rawUrl.take(1000),
                    "platform" to platform,
                    "applianceType" to suggestion.applianceType.take(40),
                    "brand" to suggestion.brand.trim().take(100),
                    "modelNumber" to suggestion.modelNumber.trim().take(120),
                    "errorCode" to suggestion.errorCode.trim().take(80),
                    "noteToAdmin" to suggestion.noteToAdmin.trim().take(1000),
                    "creatorName" to suggestion.creatorName.trim().ifBlank { userName }.take(120),
                    "creatorYoutube" to suggestion.creatorYoutube.trim().take(300),
                    "creatorInstagram" to suggestion.creatorInstagram.trim().take(300),
                    "submittedByUid" to uid,
                    "submittedByName" to userName.take(120),
                    "submittedByEmail" to userEmail,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun approveVideoSuggestion(suggestion: VideoSuggestion): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can approve video suggestions."))
        }
        val validUrl = suggestion.url.trim().takeIf { isSafeHttpUrl(it) }
            ?: "https://www.youtube.com/results?search_query=${java.net.URLEncoder.encode(suggestion.title.trim(), "UTF-8")}"
        val platform = if (validUrl.contains("instagram.com", ignoreCase = true)) "INSTAGRAM" else "YOUTUBE"
        val ytId = if (platform == "YOUTUBE") extractYouTubeId(validUrl) else ""
        val thumb = if (ytId.isNotBlank()) "https://img.youtube.com/vi/$ytId/hqdefault.jpg" else ""
        val appliance = suggestion.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
        val vidRef = db.collection("videos").document()
        val sugRef = db.collection("videoSuggestions").document(suggestion.id)
        return safeWrite(OperationType.WRITE, sugRef.path) {
            val batch = db.batch()
            batch.set(
                vidRef,
                mapOf(
                    "title" to suggestion.title.trim().take(200),
                    "platform" to platform,
                    "originalUrl" to validUrl.take(1000),
                    "externalVideoId" to ytId.take(100),
                    "thumbnailUrl" to thumb,
                    "applianceType" to appliance,
                    "brand" to suggestion.brand.trim().take(100),
                    "modelNumber" to suggestion.modelNumber.trim().take(120),
                    "errorCode" to suggestion.errorCode.trim().take(80),
                    "sparePartName" to "",
                    "creatorName" to suggestion.creatorName.trim().ifBlank { suggestion.submittedByName.trim() }.take(120),
                    "creatorYoutube" to suggestion.creatorYoutube.trim().take(300),
                    "creatorInstagram" to suggestion.creatorInstagram.trim().take(300),
                    "favorite" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                sugRef,
                mapOf(
                    "status" to "APPROVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun rejectVideoSuggestion(suggestionId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admin can delete video suggestions."))
        }
        val sugRef = db.collection("videoSuggestions").document(suggestionId)
        return safeWrite(OperationType.DELETE, sugRef.path) {
            sugRef.delete().await()
        }
    }

    // One-time Admin migration: copies existing private spare_parts & videos to shared root collections
    suspend fun migratePrivateCatalogToSharedIfNeeded() {
        val uid = runCatching { requireUserId() }.getOrNull() ?: return
        if (!isCurrentUserAdmin()) return
        try {
            val publicParts = db.collection("spareParts").limit(1).get().await()
            if (publicParts.isEmpty) {
                val privParts = userRoot(uid).collection("spare_parts").get().await()
                if (!privParts.isEmpty) {
                    val batch = db.batch()
                    for (doc in privParts.documents) {
                        val p = doc.toObject(SparePart::class.java) ?: continue
                        val safeApp = p.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
                        batch.set(
                            db.collection("spareParts").document(doc.id),
                            mapOf(
                                "name" to p.name.trim().take(160).ifBlank { "Part" },
                                "brand" to p.brand.trim().take(100),
                                "modelNumber" to p.modelNumber.trim().take(120),
                                "normalizedModel" to normalizeModel(p.modelNumber).take(120),
                                "partCode" to p.partCode.trim().take(100),
                                "applianceType" to safeApp,
                                "mrp" to p.mrp.coerceAtLeast(0.0),
                                "quantity" to p.quantity.coerceAtLeast(0L),
                                "lowStockThreshold" to p.lowStockThreshold.coerceAtLeast(0L),
                                "specifications" to p.specifications.trim().take(1000),
                                "photoPath" to p.photoPath.take(1000),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }

            val publicVideos = db.collection("videos").limit(1).get().await()
            if (publicVideos.isEmpty) {
                val privVideos = userRoot(uid).collection("videos").get().await()
                if (!privVideos.isEmpty) {
                    val batch = db.batch()
                    for (doc in privVideos.documents) {
                        val v = doc.toObject(RepairVideo::class.java) ?: continue
                        val safeApp = v.applianceType.takeIf { it in listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB") } ?: "AC"
                        val safePlat = if (v.platform == "INSTAGRAM") "INSTAGRAM" else "YOUTUBE"
                        val ytId = if (safePlat == "YOUTUBE") extractYouTubeId(v.originalUrl) else ""
                        batch.set(
                            db.collection("videos").document(doc.id),
                            mapOf(
                                "title" to v.title.trim().take(200).ifBlank { "Repair Guide" },
                                "platform" to safePlat,
                                "originalUrl" to v.originalUrl.trim().take(1000).ifBlank { "https://www.youtube.com" },
                                "externalVideoId" to v.externalVideoId.ifBlank { ytId }.take(100),
                                "thumbnailUrl" to v.thumbnailUrl.ifBlank { if (ytId.isNotBlank()) "https://img.youtube.com/vi/$ytId/hqdefault.jpg" else "" }.take(1000),
                                "applianceType" to safeApp,
                                "brand" to v.brand.trim().take(100),
                                "modelNumber" to v.modelNumber.trim().take(120),
                                "errorCode" to v.errorCode.trim().take(80),
                                "sparePartName" to v.sparePartName.trim().take(160),
                                "favorite" to v.favorite,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HappyHomeMigrate", "Catalog migration skipped/failed", e)
        }
    }

    suspend fun createOrUpdateConversation(convId: String?, title: String, preview: String, language: String): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val col = userRoot(uid).collection("ai_conversations")
        val ref = if (!convId.isNullOrBlank()) col.document(convId) else col.document()
        return try {
            val map = mapOf(
                "title" to title.trim().take(200).ifBlank { "Repair Diagnosis" },
                "lastMessagePreview" to preview.trim().take(400),
                "language" to if (language == "te") "te" else "en",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!convId.isNullOrBlank()) ref.update(map).await()
            else ref.set(map + ("createdAt" to FieldValue.serverTimestamp())).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addAiMessage(convId: String, role: String, text: String, imagePath: String = ""): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ref = userRoot(uid).collection("ai_conversations").document(convId).collection("messages").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "role" to if (role == "model") "model" else "user",
                    "text" to text.take(20000).ifBlank { "(empty)" },
                    "imageAttached" to imagePath.isNotBlank(),
                    "imagePath" to imagePath.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun logBackup(format: String, summary: String, totalRecords: Long): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ref = userRoot(uid).collection("backup_history").document()
        return safeWrite(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "format" to format,
                    "summary" to summary.take(500),
                    "totalRecords" to totalRecords.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun seedInitialSampleDataIfNeeded() {
        val uid = runCatching { requireUserId() }.getOrNull() ?: return
        if (!isCurrentUserAdmin()) return
        try {
            migratePrivateCatalogToSharedIfNeeded()
            val settingsRef = userRoot(uid).collection("settings").document("main")
            val settingsSnap = settingsRef.get().await()
            if (settingsSnap.exists() && settingsSnap.getBoolean("seeded") == true) return
            val existingJobs = userRoot(uid).collection("service_jobs").limit(1).get().await()
            if (!existingJobs.isEmpty) {
                saveSettings(AppSettings(seeded = true))
                return
            }

            val now = System.currentTimeMillis()
            val day = 86_400_000L

            // Technician profile
            saveProfile(
                TechnicianProfile(
                    technicianName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Venkatesh Chinthala",
                    businessName = "HAPPY HOME",
                    phone = "+91 98480 12345",
                    email = auth.currentUser?.email.orEmpty(),
                    address = "Main Road, Near Bus Stand",
                    village = "Naidupeta",
                    mandal = "Naidupeta",
                    district = "Tirupati",
                    specializations = listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB"),
                    photoUrl = auth.currentUser?.photoUrl?.toString().orEmpty()
                )
            )

            // Customers
            val c1 = saveCustomer(Customer(name = "Ramesh Reddy", phone = "+919848122334", address = "Gandhi Nagar", village = "Naidupeta", mandal = "Naidupeta", district = "Tirupati")).getOrDefault("")
            val c2 = saveCustomer(Customer(name = "Lakshmi Devi", phone = "+919440556677", address = "Subash Street", village = "Sullurpeta", mandal = "Sullurpeta", district = "Tirupati")).getOrDefault("")
            val c3 = saveCustomer(Customer(name = "Srinivas Rao", phone = "+919010889900", address = "RTC Colony", village = "Gudur", mandal = "Gudur", district = "Tirupati")).getOrDefault("")

            // Spare Parts
            val p1 = saveSparePart(SparePart(name = "Run Capacitor 45uF", brand = "Tibcon", modelNumber = "AC-CAP-45", partCode = "TB45UF", applianceType = "AC", mrp = 480.0, purchasePrice = 220.0, sellingPrice = 380.0, quantity = 14, lowStockThreshold = 4, specifications = "450V AC metallized polypropylene")).getOrDefault("")
            val p2 = saveSparePart(SparePart(name = "Outdoor PCB Board Inverter", brand = "LG", modelNumber = "EBR835935", partCode = "LGP-835", applianceType = "PCB", mrp = 3650.0, purchasePrice = 2400.0, sellingPrice = 3200.0, quantity = 2, lowStockThreshold = 3, specifications = "1.5T Dual Inverter Outdoor")).getOrDefault("")
            val p3 = saveSparePart(SparePart(name = "Defrost Thermostat Bimetal", brand = "Samsung", modelNumber = "DA47-00138", partCode = "SM-DF138", applianceType = "REFRIGERATOR", mrp = 620.0, purchasePrice = 280.0, sellingPrice = 490.0, quantity = 2, lowStockThreshold = 3, specifications = "Frost-free double door")).getOrDefault("")
            val p4 = saveSparePart(SparePart(name = "Water Inlet Solenoid Valve", brand = "Samsung", modelNumber = "DC62-00311", partCode = "WM-IV311", applianceType = "WASHING_MACHINE", mrp = 950.0, purchasePrice = 480.0, sellingPrice = 780.0, quantity = 7, lowStockThreshold = 3, specifications = "Dual coil 230V AC")).getOrDefault("")

            // Service Jobs (pass empty previousParts so sample inventory stays accurate)
            val j1Res = saveServiceJob(
                ServiceJob(
                    jobCode = "HH-1001", invoiceNumber = "INV-2026-101", customerId = c1,
                    customerName = "Ramesh Reddy", customerPhone = "+919848122334",
                    address = "Gandhi Nagar", village = "Naidupeta", mandal = "Naidupeta", district = "Tirupati",
                    applianceType = "AC", brand = "LG", modelNumber = "LS-Q18YNZA", serialNumber = "304KNPQ1234",
                    errorCode = "E1", problemDescription = "Indoor sensor error, cooling stops after 5 min",
                    diagnosis = "Weak run capacitor & loose sensor plug", repairNotes = "Replaced 45uF capacitor & cleaned coil",
                    status = "COMPLETED",
                    spareParts = listOf(JobSparePartItem(p1, "Run Capacitor 45uF", 1, 380.0)),
                    serviceAmount = 650.0, discount = 30.0, paidAmount = 1000.0, warrantyDays = 90,
                    warrantyDetails = "90 days capacitor & service warranty", jobDateMillis = now - 2 * day
                )
            )
            val j1 = j1Res.getOrDefault("")

            val j2Res = saveServiceJob(
                ServiceJob(
                    jobCode = "HH-1002", invoiceNumber = "INV-2026-102", customerId = c2,
                    customerName = "Lakshmi Devi", customerPhone = "+919440556677",
                    address = "Subash Street", village = "Sullurpeta", mandal = "Sullurpeta", district = "Tirupati",
                    applianceType = "WASHING_MACHINE", brand = "Samsung", modelNumber = "WA65A4002VS", serialNumber = "WM99041",
                    errorCode = "4E", problemDescription = "Water not filling properly during wash cycle",
                    diagnosis = "Inlet solenoid valve coil open circuit", repairNotes = "Replaced dual inlet valve, tested OK",
                    status = "IN_PROGRESS",
                    spareParts = listOf(JobSparePartItem(p4, "Water Inlet Solenoid Valve", 1, 780.0)),
                    serviceAmount = 500.0, discount = 0.0, paidAmount = 600.0, warrantyDays = 60,
                    warrantyDetails = "60 days inlet valve warranty", jobDateMillis = now - day
                )
            )
            val j2 = j2Res.getOrDefault("")

            val j3Res = saveServiceJob(
                ServiceJob(
                    jobCode = "HH-1003", invoiceNumber = "INV-2026-103", customerId = c3,
                    customerName = "Srinivas Rao", customerPhone = "+919010889900",
                    address = "RTC Colony", village = "Gudur", mandal = "Gudur", district = "Tirupati",
                    applianceType = "REFRIGERATOR", brand = "Samsung", modelNumber = "RT28A3032S8", serialNumber = "RF44219",
                    errorCode = "RD", problemDescription = "Cooling low in lower fridge compartment",
                    diagnosis = "Ice block on evaporator, checking defrost bimetal", repairNotes = "Part pending approval",
                    status = "PENDING",
                    spareParts = listOf(JobSparePartItem(p3, "Defrost Thermostat Bimetal", 1, 490.0)),
                    serviceAmount = 450.0, discount = 0.0, paidAmount = 0.0, warrantyDays = 30,
                    warrantyDetails = "30 days defrost circuit warranty", jobDateMillis = now
                )
            )

            val j4Res = saveServiceJob(
                ServiceJob(
                    jobCode = "HH-1004", invoiceNumber = "INV-2026-104", customerId = c1,
                    customerName = "Ramesh Reddy", customerPhone = "+919848122334",
                    address = "Gandhi Nagar", village = "Naidupeta", mandal = "Naidupeta", district = "Tirupati",
                    applianceType = "PCB", brand = "LG", modelNumber = "EBR835935",
                    errorCode = "CH38", problemDescription = "Outdoor inverter PCB communication fault",
                    diagnosis = "Damaged SMPS section and low IPM drive", repairNotes = "Under warranty inspection",
                    status = "WARRANTY",
                    spareParts = listOf(JobSparePartItem(p2, "Outdoor PCB Board Inverter", 1, 3200.0)),
                    serviceAmount = 800.0, discount = 200.0, paidAmount = 3800.0, warrantyDays = 180,
                    warrantyDetails = "6 months PCB warranty", jobDateMillis = now - 6 * day
                )
            )

            // Sample Payments & Expenses
            recordPayment(PaymentRecord(jobId = j1, invoiceNumber = "INV-2026-101", customerId = c1, customerName = "Ramesh Reddy", amount = 1000.0, method = "UPI", paymentDateMillis = now - 2 * day, notes = "Full settlement", idempotencyKey = "seed_pay_1"), null)
            recordPayment(PaymentRecord(jobId = j2, invoiceNumber = "INV-2026-102", customerId = c2, customerName = "Lakshmi Devi", amount = 600.0, method = "CASH", paymentDateMillis = now, notes = "Advance received", idempotencyKey = "seed_pay_2"), null)

            saveExpense(ExpenseRecord(category = "PETROL", amount = 350.0, expenseDateMillis = now, notes = "Naidupeta - Sullurpeta field visits", inventoryPurchase = false))
            saveExpense(ExpenseRecord(category = "TOOLS", amount = 1200.0, expenseDateMillis = now - 4 * day, notes = "Digital clamp meter test leads", inventoryPurchase = false))
            saveExpense(ExpenseRecord(category = "PARTS_PURCHASE", amount = 2400.0, expenseDateMillis = now - 5 * day, notes = "LG PCB stock replenishment", inventoryPurchase = true))

            // Sample Reminders
            saveReminder(ReminderRecord(customerId = c2, customerName = "Lakshmi Devi", customerPhone = "+919440556677", jobId = j2, type = "PAYMENT", title = "Collect balance ₹680 — Samsung 4E", notes = "Call before evening visit", dueDateMillis = now + day))
            saveReminder(ReminderRecord(customerId = c1, customerName = "Ramesh Reddy", customerPhone = "+919848122334", jobId = j1, type = "WARRANTY", title = "AC Service Warranty Check", notes = "Check cooling performance", dueDateMillis = now + 5 * day))
            saveReminder(ReminderRecord(customerId = c3, customerName = "Srinivas Rao", customerPhone = "+919010889900", type = "PENDING_SERVICE", title = "Gudur Fridge Follow-up", notes = "Confirm bimetal approval", dueDateMillis = now - day))

            // Sample Repair Video Links
            saveVideo(RepairVideo(title = "LG Dual Inverter AC Error Code CH38 & E1 Fix", platform = "YOUTUBE", originalUrl = "https://www.youtube.com/watch?v=aqz-KE-bpKQ", applianceType = "AC", brand = "LG", modelNumber = "LS-Q18YNZA", errorCode = "E1", sparePartName = "Sensor / PCB", favorite = true))
            saveVideo(RepairVideo(title = "Samsung Washing Machine 4E Error Troubleshooting", platform = "YOUTUBE", originalUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE", applianceType = "WASHING_MACHINE", brand = "Samsung", modelNumber = "WA65A4002VS", errorCode = "4E", sparePartName = "Inlet Valve", favorite = false))

            val allJobsSeeded = j1Res.isSuccess && j2Res.isSuccess && j3Res.isSuccess && j4Res.isSuccess
            saveSettings(AppSettings(darkMode = true, language = "en", seeded = allJobsSeeded))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HappyHomeSeed", "Sample seeding skipped/failed", e)
        }
    }
}
