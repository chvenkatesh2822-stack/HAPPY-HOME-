package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.ServiceJob
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

data class CapturedLocation(val lat: Double, val lng: Double, val mapsUrl: String)

suspend fun saveCompressedImage(context: Context, uri: Uri, maxDim: Int = 1280): String? =
    withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val outFile = File(mediaDir, "hh_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val original = BitmapFactory.decodeStream(input) ?: return@withContext null
                val scaled = scaleBitmap(original, maxDim)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                }
                if (scaled !== original) original.recycle()
                scaled.recycle()
            } ?: return@withContext null
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to compress image", e)
            null
        }
    }

suspend fun saveCompressedBitmap(context: Context, bitmap: Bitmap, maxDim: Int = 1280): String? =
    withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val outFile = File(mediaDir, "hh_${UUID.randomUUID()}.jpg")
            val scaled = scaleBitmap(bitmap, maxDim)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
            }
            if (scaled !== bitmap) scaled.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to save bitmap", e)
            null
        }
    }

fun loadScaledBitmap(pathOrUri: String, context: Context, maxDim: Int = 1024): Bitmap? {
    return try {
        val raw = if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
            context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use {
                BitmapFactory.decodeStream(it)
            }
        } else {
            BitmapFactory.decodeFile(pathOrUri)
        } ?: return null
        val scaled = scaleBitmap(raw, maxDim)
        if (scaled !== raw) raw.recycle()
        scaled
    } catch (e: Exception) {
        Log.e("MediaUtils", "Failed to decode bitmap", e)
        null
    }
}

private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
    val largest = max(src.width, src.height)
    if (largest <= maxDim) return src
    val ratio = maxDim.toFloat() / largest.toFloat()
    val w = (src.width * ratio).toInt().coerceAtLeast(1)
    val h = (src.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true)
}

suspend fun encodeUriToBase64Thumbnail(context: Context, uri: Uri, maxDim: Int = 420, quality: Int = 62): String? =
    withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scaled = scaleBitmap(raw, maxDim)
            val baos = java.io.ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val bytes = baos.toByteArray()
            if (scaled !== raw) raw.recycle()
            scaled.recycle()
            // Keep safely under Firestore rule limit (200k chars)
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            if (b64.length > 180_000) null else b64
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to encode thumbnail", e)
            null
        }
    }

fun decodeBase64Bitmap(b64: String): Bitmap? {
    if (b64.isBlank()) return null
    return try {
        val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

suspend fun encodeQrImageToBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            // Keep QR crisp & scannable while strictly under Firestore's 400k char rule limit
            val attempts = listOf(760 to 88, 680 to 80, 580 to 74, 480 to 68)
            var result: String? = null
            for ((dim, quality) in attempts) {
                val scaled = scaleBitmap(raw, dim)
                val baos = java.io.ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                if (scaled !== raw) scaled.recycle()
                if (b64.length <= 360_000) {
                    result = b64
                    break
                }
            }
            raw.recycle()
            result
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to encode QR image", e)
            null
        }
    }

suspend fun encodeScreenshotToBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val raw = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            // Keep PhonePe/Slice screenshot text sharp & readable while staying strictly under Firestore's 400k char rule limit
            val attempts = listOf(1024 to 78, 900 to 72, 760 to 66, 620 to 60)
            var result: String? = null
            for ((dim, quality) in attempts) {
                val scaled = scaleBitmap(raw, dim)
                val baos = java.io.ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                if (scaled !== raw) scaled.recycle()
                if (b64.length <= 360_000) {
                    result = b64
                    break
                }
            }
            raw.recycle()
            result
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to encode payment screenshot", e)
            null
        }
    }

suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String = "HAPPY_HOME_UPI_QR"): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val safeName = "${fileName}_${System.currentTimeMillis()}.png"
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "${android.os.Environment.DIRECTORY_PICTURES}/HAPPY HOME")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values)
                ?: return@withContext Result.failure(IllegalStateException("Unable to create gallery entry"))
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return@withContext Result.failure(IllegalStateException("Unable to write QR image"))
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success("QR saved to Gallery (Pictures/HAPPY HOME)")
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to save QR to gallery", e)
            Result.failure(e)
        }
    }

fun openUpiPayIntent(
    context: Context,
    upiId: String,
    payeeName: String,
    amount: Long,
    note: String = "HAPPY HOME Payment"
): Boolean {
    val cleanUpi = upiId.trim()
    if (cleanUpi.isBlank()) return false
    val uri = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", cleanUpi)
        .appendQueryParameter("pn", payeeName.trim().ifBlank { "HAPPY HOMES" })
        .appendQueryParameter("am", amount.toString())
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", note.take(80))
        .build()
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(Intent.createChooser(intent, "Pay ₹$amount via UPI App"))
        true
    }.getOrDefault(false)
}

fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@SuppressLint("MissingPermission")
suspend fun fetchRealCurrentLocation(context: Context): Result<CapturedLocation> {
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val loc = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
            ?: client.lastLocation.await()
            ?: return Result.failure(IllegalStateException("GPS fix unavailable. Ensure Location is enabled."))
        val mapsUrl = "https://www.google.com/maps/search/?api=1&query=${loc.latitude},${loc.longitude}"
        Result.success(CapturedLocation(loc.latitude, loc.longitude, mapsUrl))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun buildInvoiceText(job: ServiceJob): String = buildString {
    appendLine("HAPPY HOME")
    appendLine("Your Complete Appliance Service Management Hub.")
    appendLine("--------------------------------")
    appendLine("Invoice: ${job.invoiceNumber.ifBlank { job.jobCode }}")
    appendLine("Date: ${formatDate(job.jobDateMillis)}")
    appendLine("Customer: ${job.customerName}")
    appendLine("Phone: ${job.customerPhone}")
    val loc = listOf(job.village, job.mandal, job.district).filter { it.isNotBlank() }.joinToString(", ")
    if (loc.isNotBlank()) appendLine("Location: $loc")
    appendLine("Appliance: ${job.applianceType} • ${job.brand} ${job.modelNumber}".trim())
    if (job.problemDescription.isNotBlank()) appendLine("Problem: ${job.problemDescription}")
    if (job.repairNotes.isNotBlank()) appendLine("Repair: ${job.repairNotes}")
    if (job.spareParts.isNotEmpty()) {
        appendLine("Spare Parts:")
        job.spareParts.forEach { p ->
            appendLine("  • ${p.partName} x${p.qty} = ${formatInr(p.price * p.qty)}")
        }
    }
    appendLine("Spare Parts Total: ${formatInr(job.sparePartsTotal)}")
    appendLine("Service Charge: ${formatInr(job.serviceAmount)}")
    if (job.discount > 0.0) appendLine("Discount: -${formatInr(job.discount)}")
    appendLine("Grand Total: ${formatInr(job.grandTotal)}")
    appendLine("Paid: ${formatInr(job.paidAmount)} | Pending: ${formatInr(job.pendingAmount)}")
    appendLine("Status: ${job.paymentStatus}")
    if (job.warrantyDetails.isNotBlank()) appendLine("Warranty: ${job.warrantyDetails}")
    appendLine("--------------------------------")
    appendLine("Powered by Venkatesh Chinthala")
    appendLine("Instagram: @Papam Pillodu")
}

suspend fun generateInvoicePdf(context: Context, job: ServiceJob): File? =
    withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeInv = sanitizeFirestoreId(job.invoiceNumber.ifBlank { job.jobCode })
            val file = File(exportDir, "HAPPY_HOME_$safeInv.pdf")

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val headerBg = Paint().apply { color = Color.parseColor("#0F172A") }
            canvas.drawRect(0f, 0f, 595f, 110f, headerBg)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                textSize = 26f
                isFakeBoldText = true
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 11f
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 12f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 12.5f
                isFakeBoldText = true
            }
            val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#059669")
                textSize = 14f
                isFakeBoldText = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            canvas.drawText("HAPPY HOME", 36f, 52f, titlePaint)
            canvas.drawText("Your Complete Appliance Service Management Hub.", 36f, 76f, subPaint)
            canvas.drawText("Invoice #${job.invoiceNumber.ifBlank { job.jobCode }}", 410f, 52f, subPaint.apply { textSize = 12f })
            canvas.drawText("Date: ${formatDate(job.jobDateMillis)}", 410f, 74f, subPaint)

            var y = 145f
            canvas.drawText("Bill To:", 36f, y, boldPaint); y += 18f
            canvas.drawText(job.customerName, 36f, y, bodyPaint); y += 16f
            canvas.drawText("Phone: ${job.customerPhone}", 36f, y, bodyPaint); y += 16f
            val addr = listOf(job.address, job.village, job.mandal, job.district)
                .filter { it.isNotBlank() }.joinToString(", ")
            if (addr.isNotBlank()) {
                canvas.drawText(addr.take(80), 36f, y, bodyPaint); y += 16f
            }

            y += 12f
            canvas.drawLine(36f, y, 559f, y, linePaint); y += 22f
            canvas.drawText("Appliance & Diagnosis", 36f, y, boldPaint); y += 18f
            canvas.drawText("${job.applianceType} • ${job.brand} ${job.modelNumber} (${job.errorCode})".trim(), 36f, y, bodyPaint); y += 16f
            if (job.problemDescription.isNotBlank()) {
                canvas.drawText("Problem: ${job.problemDescription.take(82)}", 36f, y, bodyPaint); y += 16f
            }
            if (job.repairNotes.isNotBlank()) {
                canvas.drawText("Repair: ${job.repairNotes.take(82)}", 36f, y, bodyPaint); y += 16f
            }

            y += 14f
            canvas.drawLine(36f, y, 559f, y, linePaint); y += 22f
            canvas.drawText("Itemized Spare Parts", 36f, y, boldPaint)
            canvas.drawText("Qty", 360f, y, boldPaint)
            canvas.drawText("Amount", 460f, y, boldPaint); y += 18f
            if (job.spareParts.isEmpty()) {
                canvas.drawText("No spare parts used", 36f, y, bodyPaint); y += 18f
            } else {
                job.spareParts.take(15).forEach { part ->
                    canvas.drawText(part.partName.take(40), 36f, y, bodyPaint)
                    canvas.drawText("${part.qty}", 364f, y, bodyPaint)
                    canvas.drawText(formatInr(part.price * part.qty), 460f, y, bodyPaint)
                    y += 18f
                }
            }

            y += 12f
            canvas.drawLine(36f, y, 559f, y, linePaint); y += 22f
            canvas.drawText("Spare Parts Total", 330f, y, bodyPaint)
            canvas.drawText(formatInr(job.sparePartsTotal), 460f, y, bodyPaint); y += 18f
            canvas.drawText("Service Charge", 330f, y, bodyPaint)
            canvas.drawText(formatInr(job.serviceAmount), 460f, y, bodyPaint); y += 18f
            canvas.drawText("Discount", 330f, y, bodyPaint)
            canvas.drawText("-${formatInr(job.discount)}", 460f, y, bodyPaint); y += 24f
            canvas.drawText("Grand Total", 330f, y, greenPaint)
            canvas.drawText(formatInr(job.grandTotal), 460f, y, greenPaint); y += 20f
            canvas.drawText("Paid: ${formatInr(job.paidAmount)}   Pending: ${formatInr(job.pendingAmount)} (${job.paymentStatus})", 36f, y, boldPaint); y += 20f
            if (job.warrantyDetails.isNotBlank()) {
                canvas.drawText("Warranty: ${job.warrantyDetails.take(80)}", 36f, y, bodyPaint)
            }

            // Footer Branding
            canvas.drawLine(36f, 775f, 559f, 775f, linePaint)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 10.5f
            }
            canvas.drawText("Powered by Venkatesh Chinthala  •  Instagram: Papam Pillodu", 36f, 798f, footerPaint)
            canvas.drawText("Thank you for choosing HAPPY HOME", 390f, 798f, footerPaint)

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            file
        } catch (e: Exception) {
            Log.e("PdfExport", "Failed to create invoice PDF", e)
            null
        }
    }

fun shareFile(context: Context, file: File, mimeType: String, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

fun writeExportFile(context: Context, fileName: String, content: String): File {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(exportDir, fileName)
    file.writeText(content)
    return file
}

fun printPdfFile(context: Context, file: File, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: android.os.Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            try {
                val fd = destination?.fileDescriptor ?: run {
                    callback?.onWriteFailed("Print destination unavailable")
                    return
                }
                FileInputStream(file).use { input ->
                    FileOutputStream(fd).use { output ->
                        input.copyTo(output)
                    }
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback?.onWriteFailed(e.message)
            }
        }
    }
    printManager.print(jobName, adapter, null)
}
