package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "chvenkatesh2822@gmail.com"

fun isAdminUser(email: String?): Boolean =
    email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

enum class ApplianceType(val labelEn: String, val labelTe: String) {
    AC("AC", "ఏసీ (AC)"),
    REFRIGERATOR("Refrigerator", "ఫ్రిడ్జ్"),
    WASHING_MACHINE("Washing Machine", "వాషింగ్ మెషిన్"),
    PCB("PCB", "పీసీబీ (PCB)");

    companion object {
        fun fromRaw(raw: String?): ApplianceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AC
    }
}

enum class JobStatus(val labelEn: String, val labelTe: String) {
    PENDING("Pending", "పెండింగ్"),
    IN_PROGRESS("In Progress", "పనిలో ఉంది"),
    COMPLETED("Completed", "పూర్తయింది"),
    WARRANTY("Warranty", "వారంటీ");

    companion object {
        fun fromRaw(raw: String?): JobStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class PaymentStatus(val labelEn: String, val labelTe: String) {
    UNPAID("Unpaid", "చెల్లించలేదు"),
    PARTIAL("Partial", "పాక్షికం"),
    PAID("Paid", "చెల్లించారు");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class PaymentMethod(val labelEn: String, val labelTe: String) {
    CASH("Cash", "నగదు"),
    UPI("UPI", "యూపీఐ"),
    BANK("Bank Transfer", "బ్యాంక్ ట్రాన్స్‌ఫర్");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class StockMovementType(val labelEn: String, val labelTe: String) {
    IN("Stock In", "స్టాక్ ఇన్"),
    OUT("Stock Out", "స్టాక్ అవుట్"),
    PURCHASE("Purchase", "కొనుగోలు"),
    JOB_USAGE("Job Usage", "జాబ్ వాడకం"),
    ADJUSTMENT("Adjustment", "సవరణ");

    companion object {
        fun fromRaw(raw: String?): StockMovementType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ADJUSTMENT
    }
}

enum class ExpenseCategory(val labelEn: String, val labelTe: String) {
    PETROL("Petrol", "పెట్రోల్"),
    TRAVEL("Travel", "ప్రయాణం"),
    TOOLS("Tools", "పనిముట్లు"),
    PARTS_PURCHASE("Parts Purchase", "స్పేర్ పార్ట్స్ కొనుగోలు"),
    FOOD("Food", "భోజనం"),
    OTHER("Other", "ఇతరం");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ReminderType(val labelEn: String, val labelTe: String) {
    WARRANTY("Warranty", "వారంటీ"),
    FOLLOW_UP("Follow-up", "ఫాలో-అప్"),
    PENDING_SERVICE("Pending Service", "పెండింగ్ సర్వీస్"),
    PAYMENT("Payment", "పేమెంట్");

    companion object {
        fun fromRaw(raw: String?): ReminderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOLLOW_UP
    }
}

enum class VideoPlatform(val label: String) {
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram");

    companion object {
        fun fromRaw(raw: String?): VideoPlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: YOUTUBE
    }
}

@Keep
@IgnoreExtraProperties
data class TechnicianProfile(
    @DocumentId val id: String = "main",
    val technicianName: String = "Venkatesh Chinthala",
    val businessName: String = "HAPPY HOME",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val village: String = "",
    val mandal: String = "",
    val district: String = "",
    val specializations: List<String> = listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB"),
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "main",
    val darkMode: Boolean = true,
    val language: String = "en",
    val wallpaperPath: String = "",
    val overlayAlpha: Double = 0.72,
    val blurRadius: Double = 6.0,
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val normalizedPhone: String = "",
    val alternatePhone: String = "",
    val normalizedAltPhone: String = "",
    val address: String = "",
    val village: String = "",
    val mandal: String = "",
    val district: String = "",
    val notes: String = "",
    val gpsLat: Double? = null,
    val gpsLng: Double? = null,
    val gpsMapsUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobSparePartItem(
    val partId: String = "",
    val partName: String = "",
    val qty: Long = 1L,
    val price: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class ServiceJob(
    @DocumentId val id: String = "",
    val jobCode: String = "",
    val invoiceNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val normalizedPhone: String = "",
    val alternatePhone: String = "",
    val address: String = "",
    val village: String = "",
    val mandal: String = "",
    val district: String = "",
    val applianceType: String = "AC",
    val brand: String = "",
    val modelNumber: String = "",
    val normalizedModel: String = "",
    val serialNumber: String = "",
    val errorCode: String = "",
    val problemDescription: String = "",
    val diagnosis: String = "",
    val repairNotes: String = "",
    val status: String = "PENDING",
    val spareParts: List<JobSparePartItem> = emptyList(),
    val sparePartsTotal: Double = 0.0,
    val serviceAmount: Double = 0.0,
    val discount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paidAmount: Double = 0.0,
    val pendingAmount: Double = 0.0,
    val paymentStatus: String = "UNPAID",
    val warrantyDays: Long = 0L,
    val warrantyExpiryMillis: Long = 0L,
    val warrantyDetails: String = "",
    val photoPaths: List<String> = emptyList(),
    val gpsLat: Double? = null,
    val gpsLng: Double? = null,
    val gpsMapsUrl: String = "",
    val jobDateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SparePart(
    @DocumentId val id: String = "",
    val name: String = "",
    val brand: String = "",
    val modelNumber: String = "",
    val normalizedModel: String = "",
    val partCode: String = "",
    val applianceType: String = "AC",
    val mrp: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val quantity: Long = 0L,
    val lowStockThreshold: Long = 3L,
    val specifications: String = "",
    val photoPath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MrpAuditEntry(
    @DocumentId val id: String = "",
    val partId: String = "",
    val partName: String = "",
    val oldMrp: Double = 0.0,
    val newMrp: Double = 0.0,
    val changedByUid: String = "",
    val changedByEmail: String = "",
    @ServerTimestamp val changedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val partId: String = "",
    val partName: String = "",
    val type: String = "IN",
    val previousQty: Long = 0L,
    val addedQty: Long = 0L,
    val removedQty: Long = 0L,
    val currentQty: Long = 0L,
    val relatedJobId: String = "",
    val reason: String = "",
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val invoiceNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val method: String = "CASH",
    val paymentDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val category: String = "PETROL",
    val amount: Double = 0.0,
    val expenseDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val receiptPhotoPath: String = "",
    val inventoryPurchase: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderRecord(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val jobId: String = "",
    val type: String = "FOLLOW_UP",
    val title: String = "",
    val notes: String = "",
    val dueDateMillis: Long = System.currentTimeMillis(),
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RepairVideo(
    @DocumentId val id: String = "",
    val title: String = "",
    val platform: String = "YOUTUBE",
    val originalUrl: String = "",
    val externalVideoId: String = "",
    val thumbnailUrl: String = "",
    val applianceType: String = "AC",
    val brand: String = "",
    val modelNumber: String = "",
    val errorCode: String = "",
    val sparePartName: String = "",
    val creatorName: String = "",
    val creatorYoutube: String = "",
    val creatorInstagram: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val imageAttached: Boolean = false,
    val imagePath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupHistoryEntry(
    @DocumentId val id: String = "",
    val format: String = "JSON",
    val summary: String = "",
    val totalRecords: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoSuggestion(
    @DocumentId val id: String = "",
    val title: String = "",
    val url: String = "",
    val platform: String = "YOUTUBE",
    val applianceType: String = "AC",
    val brand: String = "",
    val modelNumber: String = "",
    val errorCode: String = "",
    val noteToAdmin: String = "",
    val creatorName: String = "",
    val creatorYoutube: String = "",
    val creatorInstagram: String = "",
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val submittedByEmail: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartSuggestion(
    @DocumentId val id: String = "",
    val partName: String = "",
    val brand: String = "",
    val modelNumber: String = "",
    val applianceType: String = "AC",
    val mrp: Double = 0.0,
    val problemNotes: String = "",
    val photoBase64: String = "",
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val submittedByEmail: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val title: String = "",
    val listingType: String = "SELL", // SELL | BUY
    val applianceType: String = "AC",
    val brand: String = "",
    val modelNumber: String = "",
    val condition: String = "USED", // NEW | USED
    val price: Double = 0.0,
    val cityArea: String = "",
    val description: String = "",
    val photoBase64: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val sellerEmail: String = "",
    val status: String = "pending", // pending | approved | sold | rejected
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceContact(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val sellerUid: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val planType: String = "SINGLE_CONTACT", // SINGLE_CONTACT | MONTHLY_PRO
    val amount: Long = 49L,
    val listingId: String = "",
    val listingTitle: String = "",
    val utrNumber: String = "",
    val screenshotBase64: String = "",
    val status: String = "pending", // pending | approved | rejected
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserEntitlement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val proActive: Boolean = false,
    val proExpiryMillis: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UnlockedContact(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val unlockedAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class PublicPaymentConfig(
    @DocumentId val id: String = "payment",
    val upiId: String = MONETIZATION_UPI_ID,
    val payeeName: String = MONETIZATION_PAYEE_NAME,
    val qrImageBase64: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val MONETIZATION_UPI_ID = "happyhome.services@upi"
const val MONETIZATION_PAYEE_NAME = "HAPPY HOMES"
const val ADMIN_CREATOR_NAME = "Venkatesh Chinthala"
const val ADMIN_CREATOR_INSTAGRAM = "@Papam Pillodu"
const val SINGLE_UNLOCK_PRICE_INR = 49L
const val MONTHLY_PRO_PRICE_INR = 299L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
