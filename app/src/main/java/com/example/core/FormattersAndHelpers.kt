package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val indiaLocale = Locale("en", "IN")
private val currencyFormatter: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(indiaLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
}
private val currencyPreciseFormatter: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(indiaLocale).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
}

fun formatInr(amount: Double, decimals: Boolean = false): String =
    if (decimals) currencyPreciseFormatter.format(amount) else currencyFormatter.format(amount)

fun formatDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
}

fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun startOfMonthMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun startOfWeekMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun startOfYearMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.DAY_OF_YEAR, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun normalizePhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.length > 10 && digits.startsWith("91")) digits.drop(2) else digits
}

fun formatIndianWhatsAppNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return when {
        digits.length == 10 -> "91$digits"
        digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
        digits.startsWith("91") -> digits
        else -> digits
    }
}

fun normalizeModel(raw: String): String =
    raw.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

fun sanitizeFirestoreId(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "id_${abs(raw.hashCode())}" }

fun extractYouTubeId(url: String): String {
    val trimmed = url.trim()
    val patterns = listOf(
        Regex("(?:youtube\\.com/watch\\?.*v=)([a-zA-Z0-9_-]{11})"),
        Regex("(?:youtu\\.be/)([a-zA-Z0-9_-]{11})"),
        Regex("(?:youtube\\.com/shorts/)([a-zA-Z0-9_-]{11})"),
        Regex("(?:youtube\\.com/embed/)([a-zA-Z0-9_-]{11})")
    )
    for (p in patterns) {
        val match = p.find(trimmed)
        if (match != null) return match.groupValues[1]
    }
    return ""
}

fun extractInstagramShortcode(url: String): String {
    val match = Regex("instagram\\.com/(?:reel|reels|p|tv)/([a-zA-Z0-9_-]+)").find(url.trim())
    return match?.groupValues?.getOrNull(1).orEmpty()
}

fun openDialer(context: Context, phone: String) {
    if (phone.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open dialer", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsApp(context: Context, phone: String, message: String) {
    val num = formatIndianWhatsAppNumber(phone)
    if (num.isBlank()) {
        Toast.makeText(context, "Valid phone number required", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$num?text=$encoded")
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) {
        Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
    }
}

fun openMaps(context: Context, mapsUrl: String?, addressFallback: String = "") {
    val target = when {
        !mapsUrl.isNullOrBlank() -> mapsUrl
        addressFallback.isNotBlank() -> "https://www.google.com/maps/search/?api=1&query=${URLEncoder.encode(addressFallback, "UTF-8")}"
        else -> return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
    } catch (_: Exception) {
        Toast.makeText(context, "Maps app not available", Toast.LENGTH_SHORT).show()
    }
}

fun openGoogleImageSearch(context: Context, query: String) {
    try {
        val encoded = URLEncoder.encode(query, "UTF-8")
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?tbm=isch&q=$encoded"))
        )
    } catch (_: Exception) {
        Toast.makeText(context, "Browser not available", Toast.LENGTH_SHORT).show()
    }
}

fun isSafeHttpUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return false
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
    return (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
}

fun openExternalUrl(context: Context, url: String) {
    val trimmed = url.trim()
    if (!isSafeHttpUrl(trimmed)) {
        Toast.makeText(context, "Invalid or unsupported link", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
    } catch (_: Exception) {
        Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

fun resolveYouTubeProfileUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (isSafeHttpUrl(trimmed)) return trimmed
    if (trimmed.startsWith("@")) {
        val handle = trimmed.replace(Regex("\\s+"), "")
        return "https://www.youtube.com/$handle"
    }
    return "https://www.youtube.com/results?search_query=${URLEncoder.encode(trimmed, "UTF-8")}"
}

fun resolveInstagramProfileUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (isSafeHttpUrl(trimmed)) return trimmed
    val cleanHandle = trimmed.removePrefix("@").replace(Regex("[^a-zA-Z0-9._]"), "")
    return if (cleanHandle.isNotBlank()) {
        "https://www.instagram.com/$cleanHandle/"
    } else {
        "https://www.instagram.com/"
    }
}

fun formatYouTubeCreditLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (!isSafeHttpUrl(trimmed)) return trimmed.take(28)
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return "YouTube"
    val seg = uri.lastPathSegment.orEmpty()
    return when {
        seg.startsWith("@") -> seg.take(28)
        seg.isNotBlank() && seg != "channel" && seg != "c" -> seg.take(28)
        else -> "YouTube"
    }
}

fun formatInstagramCreditLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (!isSafeHttpUrl(trimmed)) {
        return if (trimmed.startsWith("@")) trimmed.take(28) else "@${trimmed.take(27)}"
    }
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return "Instagram"
    val seg = uri.pathSegments.firstOrNull { it.isNotBlank() }.orEmpty()
    return if (seg.isNotBlank()) "@${seg.removePrefix("@").take(27)}" else "Instagram"
}

