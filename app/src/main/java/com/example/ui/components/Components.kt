package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppCopy
import com.example.core.formatInr
import com.example.data.model.AppSettings
import com.example.ui.theme.LocalHappyHomeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

@Composable
fun WallpaperBackdrop(
    settings: AppSettings,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val hasWallpaper = settings.wallpaperPath.isNotBlank() && File(settings.wallpaperPath).exists()
    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (hasWallpaper) {
            AsyncImage(
                model = File(settings.wallpaperPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .let { m ->
                        val blur = settings.blurRadius.toFloat().coerceIn(0f, 24f)
                        if (blur > 0.5f) m.blur(blur.dp) else m
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg.copy(alpha = settings.overlayAlpha.toFloat().coerceIn(0.15f, 0.96f)))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bg,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                bg
                            )
                        )
                    )
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentPadding: Dp = 14.dp,
    neonAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(
        width = if (neonAccent) 1.25.dp else 1.dp,
        color = if (neonAccent) extras.neonPinkBorder else extras.glassBorder
    )
    val elevation = if (neonAccent) 6.dp else 2.dp
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = extras.glassCard,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            shadowElevation = elevation,
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = extras.glassCard,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            shadowElevation = elevation,
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun neonChipColors(): SelectableChipColors {
    val extras = LocalHappyHomeExtras.current
    return FilterChipDefaults.filterChipColors(
        containerColor = extras.glassCard,
        labelColor = extras.subtitleIce,
        selectedContainerColor = extras.neonPinkContainer,
        selectedLabelColor = extras.neonPinkSoft,
        selectedLeadingIconColor = extras.neonPink
    )
}

@Composable
fun neonChipBorder(selected: Boolean): BorderStroke {
    val extras = LocalHappyHomeExtras.current
    return FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = extras.glassBorder,
        selectedBorderColor = extras.neonPinkBorder,
        borderWidth = 1.dp,
        selectedBorderWidth = 1.25.dp
    )
}

@Composable
fun neonTextFieldColors(): TextFieldColors {
    val extras = LocalHappyHomeExtras.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extras.neonPinkBorder,
        unfocusedBorderColor = extras.glassBorder,
        focusedLabelColor = extras.neonPinkSoft,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        cursorColor = extras.neonPink
    )
}

@Composable
fun HappyHomeTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val extras = LocalHappyHomeExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    shadow = if (extras.isDark) Shadow(
                        color = extras.neonPinkGlow,
                        offset = Offset(0f, 0f),
                        blurRadius = 14f
                    ) else null
                ),
                color = extras.neonPink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.subtitleIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
fun BrandCreditFooter(modifier: Modifier = Modifier) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = copy.poweredBy,
            style = MaterialTheme.typography.labelSmall,
            color = extras.subtitleIce.copy(alpha = 0.88f)
        )
        Text(
            text = "  •  ",
            style = MaterialTheme.typography.labelSmall,
            color = extras.neonPinkSoft.copy(alpha = 0.6f)
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_instagram),
            contentDescription = "Instagram",
            tint = extras.neonPinkSoft,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = copy.instagramBrand,
            style = MaterialTheme.typography.labelSmall,
            color = extras.neonPinkSoft,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun CompactBrandBadge(modifier: Modifier = Modifier) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = copy.poweredBy,
            style = MaterialTheme.typography.labelSmall,
            color = extras.subtitleIce.copy(alpha = 0.9f)
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            painter = painterResource(id = R.drawable.ic_instagram),
            contentDescription = "Instagram",
            tint = extras.neonPinkSoft,
            modifier = Modifier.size(10.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = copy.instagramBrand,
            style = MaterialTheme.typography.labelSmall,
            color = extras.neonPinkSoft,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color, containerColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(0.75.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * CRITICAL MRP SECURITY COMPONENT
 * - Zero visible hints, zero progress indicators, zero animations, zero sounds, zero ripple.
 * - Single tap, double tap, short press, or release before 4000ms silently cancels.
 * - Touch interruption or scroll drag past touch slop silently cancels.
 * - ONLY an uninterrupted 4000ms hold invokes [onUnlockEditMrp].
 */
@Composable
fun SilentMrpText(
    partId: String,
    mrpValue: Double,
    labelPrefix: String = "MRP ",
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onUnlockEditMrp: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Text(
        text = "$labelPrefix${formatInr(mrpValue, decimals = true)}",
        style = MaterialTheme.typography.labelLarge,
        color = color,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.pointerInput(partId, mrpValue) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var triggered = false
                val timerJob = scope.launch {
                    delay(4000L)
                    triggered = true
                    onUnlockEditMrp()
                }
                try {
                    while (!triggered) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed || change.isConsumed) {
                            timerJob.cancel()
                            break
                        }
                        val dx = abs(change.position.x - down.position.x)
                        val dy = abs(change.position.y - down.position.y)
                        if (dx > viewConfiguration.touchSlop || dy > viewConfiguration.touchSlop) {
                            timerJob.cancel()
                            break
                        }
                    }
                } finally {
                    timerJob.cancel()
                }
            }
        }
    )
}

@Composable
fun EditMrpDialog(
    partName: String,
    currentMrp: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember(currentMrp) { mutableStateOf(if (currentMrp > 0) currentMrp.toString() else "") }
    val parsed = input.toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit MRP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = partName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("New MRP (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Previous MRP: ${formatInr(currentMrp, decimals = true)} (logged to audit history)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed != null && parsed >= 0.0) onConfirm(parsed) },
                enabled = parsed != null && parsed >= 0.0
            ) {
                Text("Save MRP")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VoiceInputIconButton(
    language: String,
    modifier: Modifier = Modifier,
    onResult: (String) -> Unit
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!text.isNullOrBlank()) onResult(text)
        }
    }
    IconButton(
        onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "te") "te-IN" else "en-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (language == "te") "మాట్లాడండి..." else "Speak now...")
            }
            runCatching { launcher.launch(intent) }
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Voice Input",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun RevenueLineChart(
    labels: List<String>,
    values: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(vertical = 8.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
            val w = size.width
            val h = size.height
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            val stepX = if (values.size > 1) w / (values.size - 1) else w
            val pts = values.mapIndexed { idx, v ->
                Offset(
                    x = if (values.size > 1) idx * stepX else w / 2f,
                    y = h - (v / maxVal) * (h - 14f) - 7f
                )
            }
            val strokePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }
            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(pts.last().x, h)
                lineTo(pts.first().x, h)
                close()
            }
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.35f), Color.Transparent))
            )
            drawPath(strokePath, color = lineColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            pts.forEach { p ->
                drawCircle(color = lineColor, radius = 5f, center = p)
                drawCircle(color = Color.White, radius = 2.2f, center = p)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SimpleBarChart(
    labels: List<String>,
    values: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
            val count = values.size
            val slot = size.width / count
            val barW = slot * 0.56f
            values.forEachIndexed { idx, v ->
                val barH = ((v / maxVal) * (size.height - 12f)).coerceAtLeast(4f)
                val x = idx * slot + (slot - barW) / 2f
                val y = size.height - barH
                drawRoundRect(
                    color = colors.getOrElse(idx) { Color(0xFF38BDF8) },
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val extras = LocalHappyHomeExtras.current
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = extras.brightPinkTitle,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extras.subtitleIce
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
