package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppCopy
import com.example.core.createTempCameraUri
import com.example.core.extractInstagramShortcode
import com.example.core.extractYouTubeId
import com.example.core.formatDateTime
import com.example.core.formatInstagramCreditLabel
import com.example.core.formatYouTubeCreditLabel
import com.example.core.isSafeHttpUrl
import com.example.core.loadScaledBitmap
import com.example.core.openExternalUrl
import com.example.core.resolveInstagramProfileUrl
import com.example.core.resolveYouTubeProfileUrl
import com.example.core.saveCompressedImage
import com.example.data.model.ADMIN_CREATOR_INSTAGRAM
import com.example.data.model.ADMIN_CREATOR_NAME
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.ApplianceType
import com.example.data.model.RepairVideo
import com.example.data.model.VideoComment
import com.example.data.model.VideoLike
import com.example.data.model.VideoSuggestion
import com.example.ui.components.BrandCreditFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.HappyHomeTopBar
import com.example.ui.components.ParticleDissolveItem
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceInputIconButton
import com.example.ui.components.neonChipBorder
import com.example.ui.components.neonChipColors
import com.example.ui.components.neonTextFieldColors
import com.example.ui.theme.LocalHappyHomeExtras
import kotlinx.coroutines.launch

private val VALID_YT_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")

// SCREEN 07 — REPAIR VIDEO LIBRARY & COMMUNITY HUB
@Composable
fun RepairVideosScreen(
    videos: List<RepairVideo>,
    isAdmin: Boolean = false,
    currentUserUid: String = "",
    currentUserDisplayName: String = "",
    language: String = "en",
    likesByVideo: Map<String, List<VideoLike>> = emptyMap(),
    commentCountsByVideo: Map<String, Int> = emptyMap(),
    activeComments: List<VideoComment> = emptyList(),
    suggestions: List<VideoSuggestion> = emptyList(),
    onSaveVideo: (RepairVideo) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onToggleLike: (String) -> Unit = {},
    onOpenComments: (String) -> Unit = {},
    onCloseComments: () -> Unit = {},
    onAddComment: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
    onDeleteComment: (String, String) -> Unit = { _, _ -> },
    onSubmitSuggestion: (VideoSuggestion, () -> Unit) -> Unit = { _, _ -> },
    onApproveSuggestion: (VideoSuggestion) -> Unit = {},
    onRejectSuggestion: (String) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingVideo by remember { mutableStateOf<RepairVideo?>(null) }
    var showSuggestDialog by remember { mutableStateOf(false) }
    var showPendingQueue by remember { mutableStateOf(true) }
    var playingVideo by remember { mutableStateOf<RepairVideo?>(null) }
    var deleteCandidate by remember { mutableStateOf<RepairVideo?>(null) }
    val dissolvingIds = remember { mutableStateListOf<String>() }
    val hiddenIds = remember { mutableStateListOf<String>() }

    val pendingSuggestions = remember(suggestions) {
        suggestions
            .filter { it.status == "PENDING" }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val filtered = remember(videos, query, filter, favoritesOnly, hiddenIds.toList()) {
        val q = query.trim().lowercase()
        videos.filter { v ->
            val visible = v.id !in hiddenIds
            val fOk = !favoritesOnly || v.favorite
            val cOk = filter == "ALL" || v.applianceType == filter || v.platform == filter
            val qOk = q.isBlank() ||
                v.title.lowercase().contains(q) ||
                v.brand.lowercase().contains(q) ||
                v.modelNumber.lowercase().contains(q) ||
                v.errorCode.lowercase().contains(q) ||
                v.sparePartName.lowercase().contains(q) ||
                v.creatorName.lowercase().contains(q) ||
                v.creatorYoutube.lowercase().contains(q) ||
                v.creatorInstagram.lowercase().contains(q)
            visible && fOk && cOk && qOk
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        editingVideo = null
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("videos_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Video Link")
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showSuggestDialog = true },
                    containerColor = extras.neonPink,
                    contentColor = Color(0xFF0A0E17),
                    icon = { Icon(Icons.Default.Lightbulb, contentDescription = null) },
                    text = {
                        Text(
                            if (language == "te") "వీడియో సూచించండి" else "Suggest Video / Topic",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("videos_suggest_fab")
                )
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            HappyHomeTopBar(
                title = copy.tabVideos,
                subtitle = if (isAdmin) {
                    "${filtered.size} repair guides • Admin"
                } else {
                    "${filtered.size} repair guides • Viewer"
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = { favoritesOnly = !favoritesOnly }) {
                            Icon(
                                if (favoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorites",
                                tint = if (favoritesOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("videos_lang_toggle")
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = "Toggle Language", modifier = Modifier.size(18.dp), tint = extras.neonPinkSoft)
                            Spacer(Modifier.width(4.dp))
                            Text(if (language == "te") "EN" else "తె", color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("videos_sign_out")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search title, brand, error code, part...", color = extras.subtitleIce.copy(alpha = 0.7f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = neonTextFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "YOUTUBE" to "YouTube", "INSTAGRAM" to "Instagram", "AC" to "AC", "REFRIGERATOR" to "Fridge", "WASHING_MACHINE" to "WM", "PCB" to "PCB")
                    .forEach { (k, lbl) ->
                        val isSelected = filter == k
                        FilterChip(
                            selected = isSelected,
                            onClick = { filter = k },
                            label = { Text(lbl, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = neonChipColors(),
                            border = neonChipBorder(isSelected)
                        )
                    }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Admin Review & Approval Queue for Technician-submitted video suggestions
                if (isAdmin && pendingSuggestions.isNotEmpty()) {
                    item(key = "admin_pending_suggestions") {
                        GlassCard(neonAccent = true, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showPendingQueue = !showPendingQueue },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = "${pendingSuggestions.size}",
                                        color = Color(0xFF0A0E17),
                                        containerColor = extras.neonPink
                                    )
                                    Column {
                                        Text(
                                            text = "Pending Suggestions (${pendingSuggestions.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = extras.brightPinkTitle,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Technician submissions awaiting review",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.subtitleIce
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (showPendingQueue) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showPendingQueue) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (showPendingQueue) {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pendingSuggestions.forEach { s ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            text = s.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = extras.brightPinkTitle,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        val sender = listOf(s.submittedByName, s.submittedByEmail)
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(" • ")
                                                        if (sender.isNotBlank()) {
                                                            Text(
                                                                text = "From: $sender",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = extras.subtitleIce
                                                            )
                                                        }
                                                        val creditPreview = listOf(
                                                            s.creatorName,
                                                            s.creatorYoutube.takeIf { it.isNotBlank() }?.let { "YT: ${formatYouTubeCreditLabel(it)}" },
                                                            s.creatorInstagram.takeIf { it.isNotBlank() }?.let { "IG: ${formatInstagramCreditLabel(it)}" }
                                                        ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                                                        if (creditPreview.isNotBlank()) {
                                                            Text(
                                                                text = "Credit: $creditPreview",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = extras.neonPinkSoft,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    StatusPill(
                                                        text = if (s.url.isNotBlank()) s.platform else "TOPIC",
                                                        color = MaterialTheme.colorScheme.primary,
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                                    )
                                                }
                                                val meta = listOf(s.applianceType, s.brand, s.modelNumber, s.errorCode)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = extras.subtitleIce)
                                                }
                                                if (s.url.isNotBlank() && isSafeHttpUrl(s.url)) {
                                                    Row(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clickable { openExternalUrl(context, s.url) },
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                        Text(
                                                            text = s.url,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (s.noteToAdmin.isNotBlank()) {
                                                    Text(
                                                        text = "\"${s.noteToAdmin}\"",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = { onApproveSuggestion(s) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = extras.priceGreen,
                                                            contentColor = Color(0xFF0A0E17)
                                                        ),
                                                        modifier = Modifier.weight(1f).testTag("approve_suggestion_${s.id}")
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Approve & Publish", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onRejectSuggestion(s.id) },
                                                        modifier = Modifier.testTag("reject_suggestion_${s.id}")
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Reject", color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No repair videos yet",
                            subtitle = if (isAdmin) {
                                "Save YouTube watch/Shorts or Instagram Reels repair links to watch inside HAPPY HOME."
                            } else {
                                "Suggest a helpful repair video or topic for the Admin to review and publish."
                            },
                            actionLabel = if (isAdmin) "Add Video Link" else "Suggest Video / Topic",
                            onAction = {
                                if (isAdmin) {
                                    editingVideo = null
                                    showAddDialog = true
                                } else {
                                    showSuggestDialog = true
                                }
                            }
                        )
                    }
                }
                items(filtered, key = { it.id }) { vid ->
                    val isDissolving = vid.id in dissolvingIds
                    val videoLikes = likesByVideo[vid.id].orEmpty()
                    val isLikedByMe = videoLikes.any { it.userId == currentUserUid }
                    val commentCount = commentCountsByVideo[vid.id] ?: 0

                    ParticleDissolveItem(
                        itemKey = vid.id,
                        isDissolving = isDissolving,
                        onDissolved = {
                            if (vid.id !in hiddenIds) hiddenIds.add(vid.id)
                            dissolvingIds.remove(vid.id)
                            onDeleteVideo(vid.id)
                        },
                        modifier = Modifier.animateItem()
                    ) {
                        GlassCard(
                            onClick = { if (!isDissolving) playingVideo = vid },
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0F172A))
                            ) {
                                if (vid.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = vid.thumbnailUrl,
                                        contentDescription = vid.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x550A0E17)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color(0xFF0A0E17), modifier = Modifier.size(30.dp))
                                    }
                                }
                                Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                                    StatusPill(
                                        vid.platform,
                                        if (vid.platform == "YOUTUBE") Color(0xFFFF4D4D) else Color(0xFFE879F9),
                                        Color(0xCC0A0E17)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        vid.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = extras.brightPinkTitle,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        listOf(vid.applianceType, vid.brand, vid.modelNumber, vid.errorCode, vid.sparePartName)
                                            .filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.subtitleIce,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(
                                        onClick = {
                                            editingVideo = vid
                                            showAddDialog = true
                                        },
                                        modifier = Modifier.testTag("video_edit_${vid.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Video",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onSaveVideo(vid.copy(favorite = !vid.favorite)) }) {
                                        Icon(
                                            if (vid.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (vid.favorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { deleteCandidate = vid }, enabled = !isDissolving) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            CreatorCreditBar(
                                creatorName = vid.creatorName,
                                creatorYoutube = vid.creatorYoutube,
                                creatorInstagram = vid.creatorInstagram,
                                language = language,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onToggleLike(vid.id) },
                                    modifier = Modifier.testTag("video_like_${vid.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isLikedByMe) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                                        contentDescription = if (isLikedByMe) "Unlike video" else "Like video",
                                        tint = if (isLikedByMe) extras.neonPink else extras.subtitleIce,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${videoLikes.size}",
                                        color = if (isLikedByMe) extras.neonPink else extras.subtitleIce,
                                        fontWeight = if (isLikedByMe) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                                TextButton(
                                    onClick = { if (!isDissolving) playingVideo = vid },
                                    modifier = Modifier.testTag("video_comments_${vid.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChatBubbleOutline,
                                        contentDescription = "Comments",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "$commentCount",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
                item { BrandCreditFooter() }
            }
        }
    }

    if (isAdmin) {
        deleteCandidate?.let { vid ->
            AlertDialog(
                onDismissRequest = { deleteCandidate = null },
                title = { Text("Delete Video?") },
                text = { Text("Remove \"${vid.title}\" from your repair library?") },
                confirmButton = {
                    Button(onClick = {
                        if (vid.id !in dissolvingIds) dissolvingIds.add(vid.id)
                        deleteCandidate = null
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } }
            )
        }

        if (showAddDialog) {
            AddVideoDialog(
                initialVideo = editingVideo,
                onDismiss = {
                    showAddDialog = false
                    editingVideo = null
                },
                onSave = {
                    onSaveVideo(it)
                    showAddDialog = false
                    editingVideo = null
                }
            )
        }
    }

    if (!isAdmin && showSuggestDialog) {
        SuggestVideoDialog(
            language = language,
            defaultCreatorName = currentUserDisplayName,
            onDismiss = { showSuggestDialog = false },
            onSubmit = { suggestion ->
                onSubmitSuggestion(suggestion) {
                    showSuggestDialog = false
                }
            }
        )
    }

    playingVideo?.let { vid ->
        val videoLikes = likesByVideo[vid.id].orEmpty()
        val isLikedByMe = videoLikes.any { it.userId == currentUserUid }
        InAppVideoPlayerDialog(
            video = vid,
            isAdmin = isAdmin,
            currentUserUid = currentUserUid,
            language = language,
            likeCount = videoLikes.size,
            isLikedByMe = isLikedByMe,
            comments = activeComments,
            onToggleLike = { onToggleLike(vid.id) },
            onOpenComments = { onOpenComments(vid.id) },
            onCloseComments = onCloseComments,
            onAddComment = { text, done -> onAddComment(vid.id, text, done) },
            onDeleteComment = { commentId -> onDeleteComment(vid.id, commentId) },
            onDismiss = { playingVideo = null }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppVideoPlayerDialog(
    video: RepairVideo,
    isAdmin: Boolean,
    currentUserUid: String,
    language: String,
    likeCount: Int,
    isLikedByMe: Boolean,
    comments: List<VideoComment>,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val extras = LocalHappyHomeExtras.current
    var commentDraft by remember { mutableStateOf("") }
    var sendingComment by remember { mutableStateOf(false) }

    val rawYtId = if (video.platform == "YOUTUBE") {
        video.externalVideoId.ifBlank { extractYouTubeId(video.originalUrl) }
    } else ""
    val ytId = if (VALID_YT_ID_REGEX.matches(rawYtId)) rawYtId else ""
    val igCode = if (video.platform == "INSTAGRAM") extractInstagramShortcode(video.originalUrl) else ""

    LaunchedEffect(video.id) {
        onOpenComments()
    }
    DisposableEffect(video.id) {
        onDispose { onCloseComments() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E17))
                .imePadding()
                .padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(
                    video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extras.brightPinkTitle,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            CreatorCreditBar(
                creatorName = video.creatorName,
                creatorYoutube = video.creatorYoutube,
                creatorInstagram = video.creatorInstagram,
                language = language,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Spacer(Modifier.height(4.dp))

            when {
                video.platform == "YOUTUBE" && ytId.isNotBlank() -> {
                    val ytHtml = """
                        <!DOCTYPE html><html><head>
                        <meta name="viewport" content="width=device-width,initial-scale=1.0">
                        <style>html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}</style>
                        </head><body>
                        <div id="player"></div>
                        <script src="https://www.youtube.com/iframe_api"></script>
                        <script>
                        function onYouTubeIframeAPIReady() {
                          new YT.Player('player', {
                            width: '100%', height: '100%',
                            videoId: '$ytId',
                            playerVars: { playsinline: 1, rel: 0, modestbranding: 1, fs: 1 }
                          });
                        }
                        </script></body></html>
                    """.trimIndent()
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    // Keep playback inside HAPPY HOME; never auto-open external YouTube app
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                                }
                                loadDataWithBaseURL("https://www.youtube.com", ytHtml, "text/html", "utf-8", null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                video.platform == "INSTAGRAM" && igCode.isNotBlank() -> {
                    val igEmbedUrl = "https://www.instagram.com/reel/$igCode/embed/"
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val host = request?.url?.host.orEmpty()
                                        return !host.contains("instagram.com")
                                    }
                                }
                                loadUrl(igEmbedUrl)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 210.dp, max = 280.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "If Instagram restricts in-app playback for this Reel, use the button below to view the original video.",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.subtitleIce
                    )
                }

                else -> {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text("In-app embed unavailable", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "This link does not provide an embeddable YouTube ID or Instagram Reel shortcode, or the platform blocks embedding.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { openExternalUrl(context, video.originalUrl) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Original", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(onClick = onDismiss) { Text("Done") }
            }

            Spacer(Modifier.height(6.dp))
            // Community Engagement Bar (Likes + Comments Count)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("player_like_button")
                ) {
                    Icon(
                        imageVector = if (isLikedByMe) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = if (isLikedByMe) "Unlike" else "Like",
                        tint = if (isLikedByMe) extras.neonPink else extras.subtitleIce,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$likeCount ${if (likeCount == 1) "Like" else "Likes"}",
                        color = if (isLikedByMe) extras.neonPink else extras.subtitleIce,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${comments.size} ${if (comments.size == 1) "Comment" else "Comments"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            HorizontalDivider(color = extras.subtitleIce.copy(alpha = 0.2f))

            // Comments List
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text(
                            text = if (language == "te") {
                                "ఇంకా కామెంట్స్ లేవు. మీ ప్రశ్న లేదా అనుభవాన్ని పంచుకోండి!"
                            } else {
                                "No comments yet. Ask a question or share a tip in Telugu or English!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.subtitleIce.copy(alpha = 0.78f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                items(comments.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }, key = { it.id }) { comment ->
                    val canDelete = isAdmin || comment.authorUid == currentUserUid
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = comment.authorName.ifBlank { comment.authorEmail.substringBefore("@").ifBlank { "Technician" } },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extras.brightPinkTitle,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val timeMs = comment.createdAt?.toDate()?.time ?: 0L
                                    if (timeMs > 0L) {
                                        Text(
                                            text = formatDateTime(timeMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.subtitleIce.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (canDelete) {
                                IconButton(
                                    onClick = { onDeleteComment(comment.id) },
                                    modifier = Modifier.testTag("delete_comment_${comment.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete comment",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Comment Composer
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { if (it.length <= 1000) commentDraft = it },
                    placeholder = {
                        Text(
                            if (language == "te") "కామెంట్ లేదా ప్రశ్న రాయండి..." else "Write a comment or question...",
                            color = extras.subtitleIce.copy(alpha = 0.7f)
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = neonTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("video_comment_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = commentDraft.trim()
                        if (trimmed.isNotBlank() && !sendingComment) {
                            sendingComment = true
                            onAddComment(trimmed) {
                                commentDraft = ""
                                sendingComment = false
                            }
                        }
                    },
                    enabled = !sendingComment && commentDraft.isNotBlank(),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("video_comment_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun CreatorCreditBar(
    creatorName: String,
    creatorYoutube: String,
    creatorInstagram: String,
    language: String,
    modifier: Modifier = Modifier
) {
    val cleanName = creatorName.trim()
    val cleanYt = creatorYoutube.trim()
    val cleanIg = creatorInstagram.trim()
    if (cleanName.isBlank() && cleanYt.isBlank() && cleanIg.isBlank()) return

    val context = LocalContext.current
    val extras = LocalHappyHomeExtras.current
    val ytRed = Color(0xFFFF4D4D)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = extras.neonPink.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, extras.neonPink.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = extras.neonPinkSoft,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (language == "te") "షేర్ చేసినవారు:" else "Shared by:",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.subtitleIce,
                    fontWeight = FontWeight.Medium
                )
                if (cleanName.isNotBlank()) {
                    Text(
                        text = cleanName,
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.brightPinkTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (cleanYt.isNotBlank()) {
            val ytUrl = resolveYouTubeProfileUrl(cleanYt)
            Surface(
                onClick = { if (ytUrl.isNotBlank()) openExternalUrl(context, ytUrl) },
                shape = RoundedCornerShape(50),
                color = ytRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ytRed.copy(alpha = 0.72f)),
                modifier = Modifier.testTag("video_credit_youtube")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Open YouTube channel",
                        tint = ytRed,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatYouTubeCreditLabel(cleanYt),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFB4B4),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (cleanIg.isNotBlank()) {
            val igUrl = resolveInstagramProfileUrl(cleanIg)
            Surface(
                onClick = { if (igUrl.isNotBlank()) openExternalUrl(context, igUrl) },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)),
                modifier = Modifier.testTag("video_credit_instagram")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AlternateEmail,
                        contentDescription = "Open Instagram profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatInstagramCreditLabel(cleanIg),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestVideoDialog(
    language: String,
    defaultCreatorName: String = "",
    onDismiss: () -> Unit,
    onSubmit: (VideoSuggestion) -> Unit
) {
    val extras = LocalHappyHomeExtras.current
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("YOUTUBE") }
    var appliance by remember { mutableStateOf("AC") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var errorCode by remember { mutableStateOf("") }
    var noteToAdmin by remember { mutableStateOf("") }
    var creatorName by remember(defaultCreatorName) { mutableStateOf(defaultCreatorName) }
    var creatorYoutube by remember { mutableStateOf("") }
    var creatorInstagram by remember { mutableStateOf("") }

    val urlIsValid = url.isBlank() || isSafeHttpUrl(url)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (language == "te") "వీడియో / టాపిక్ సూచించండి" else "Suggest Video / Share Topic")
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text(
                        text = if (language == "te") {
                            "అడ్మిన్ సమీక్షించి ఆమోదించిన తర్వాత ఈ వీడియో ప్రధాన లైబ్రరీలో కనిపిస్తుంది."
                        } else {
                            "Admin will review and approve your suggestion before publishing it to the shared library."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Video Title or Topic Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_title_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            if (it.contains("instagram.com", true)) platform = "INSTAGRAM"
                            else if (it.contains("youtu", true)) platform = "YOUTUBE"
                        },
                        label = { Text("YouTube / Instagram Link (optional)") },
                        isError = !urlIsValid,
                        supportingText = if (!urlIsValid) {
                            { Text("Enter a valid http:// or https:// link") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_url_input")
                    )
                }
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
                        OutlinedTextField(errorCode, { errorCode = it }, label = { Text("Error Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(model, { model = it }, label = { Text("Model Number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = extras.neonPinkBorder.copy(alpha = 0.4f)
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extras.neonPink.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, extras.neonPink.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (language == "te") "క్రియేటర్ క్రెడిట్ (ఐచ్ఛికం)" else "Creator Credit (Optional)",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.brightPinkTitle,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (language == "te") {
                                    "అడ్మిన్ ఆమోదించిన తర్వాత, ఇతర టెక్నీషియన్లు మిమ్మల్ని ఫాలో అవ్వడానికి మరియు సపోర్ట్ చేయడానికి మీ పేరు మరియు YouTube/Instagram ID వీడియో క్రింద ప్రదర్శించబడతాయి!"
                                } else {
                                    "Once approved by Admin, your name and YouTube/Instagram ID will be displayed right under your video so other technicians can follow and support you!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.subtitleIce
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = creatorName,
                        onValueChange = { if (it.length <= 120) creatorName = it },
                        label = { Text("Your Name / Technician Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_creator_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = creatorYoutube,
                        onValueChange = { if (it.length <= 300) creatorYoutube = it },
                        label = { Text("YouTube Channel Name or Link (optional)") },
                        placeholder = { Text("@ChannelName or https://youtube.com/...") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFFFF4D4D), modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_creator_youtube_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = creatorInstagram,
                        onValueChange = { if (it.length <= 300) creatorInstagram = it },
                        label = { Text("Instagram ID (e.g., @username) or Profile Link") },
                        placeholder = { Text("@username or https://instagram.com/...") },
                        leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_creator_instagram_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = noteToAdmin,
                        onValueChange = { if (it.length <= 1000) noteToAdmin = it },
                        label = { Text("Note / Message to Admin") },
                        placeholder = { Text("This video would be very helpful for technicians") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("suggest_note_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        VideoSuggestion(
                            title = title.trim(),
                            url = url.trim(),
                            platform = platform,
                            applianceType = appliance,
                            brand = brand.trim(),
                            modelNumber = model.trim(),
                            errorCode = errorCode.trim(),
                            noteToAdmin = noteToAdmin.trim(),
                            creatorName = creatorName.trim(),
                            creatorYoutube = creatorYoutube.trim(),
                            creatorInstagram = creatorInstagram.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && urlIsValid,
                modifier = Modifier.testTag("suggest_submit_button")
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddVideoDialog(
    initialVideo: RepairVideo? = null,
    onDismiss: () -> Unit,
    onSave: (RepairVideo) -> Unit
) {
    val isEditing = initialVideo != null
    var title by remember(initialVideo) { mutableStateOf(initialVideo?.title.orEmpty()) }
    var url by remember(initialVideo) { mutableStateOf(initialVideo?.originalUrl.orEmpty()) }
    var platform by remember(initialVideo) { mutableStateOf(initialVideo?.platform ?: "YOUTUBE") }
    var appliance by remember(initialVideo) { mutableStateOf(initialVideo?.applianceType ?: "AC") }
    var brand by remember(initialVideo) { mutableStateOf(initialVideo?.brand.orEmpty()) }
    var model by remember(initialVideo) { mutableStateOf(initialVideo?.modelNumber.orEmpty()) }
    var errorCode by remember(initialVideo) { mutableStateOf(initialVideo?.errorCode.orEmpty()) }
    var partName by remember(initialVideo) { mutableStateOf(initialVideo?.sparePartName.orEmpty()) }
    var creatorName by remember(initialVideo) {
        mutableStateOf(initialVideo?.creatorName ?: ADMIN_CREATOR_NAME)
    }
    var creatorYoutube by remember(initialVideo) {
        mutableStateOf(initialVideo?.creatorYoutube.orEmpty())
    }
    var creatorInstagram by remember(initialVideo) {
        mutableStateOf(initialVideo?.creatorInstagram ?: ADMIN_CREATOR_INSTAGRAM)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Repair Video" else "Add Repair Video Link") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = platform == "YOUTUBE", onClick = { platform = "YOUTUBE" }, label = { Text("YouTube") })
                        FilterChip(selected = platform == "INSTAGRAM", onClick = { platform = "INSTAGRAM" }, label = { Text("Instagram") })
                    }
                }
                item { OutlinedTextField(title, { title = it }, label = { Text("Custom Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    OutlinedTextField(
                        url,
                        {
                            url = it
                            if (it.contains("instagram.com", true)) platform = "INSTAGRAM"
                            else if (it.contains("youtu", true)) platform = "YOUTUBE"
                        },
                        label = { Text("Video URL * (watch/youtu.be/Shorts/Reel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
                        OutlinedTextField(errorCode, { errorCode = it }, label = { Text("Error Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(partName, { partName = it }, label = { Text("Spare Part") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
                item {
                    Text(
                        text = "Creator Credit (Displayed publicly below video)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    OutlinedTextField(
                        value = creatorName,
                        onValueChange = { if (it.length <= 120) creatorName = it },
                        label = { Text("Creator Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_video_creator_name")
                    )
                }
                item {
                    OutlinedTextField(
                        value = creatorYoutube,
                        onValueChange = { if (it.length <= 300) creatorYoutube = it },
                        label = { Text("YouTube Channel / Link (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_video_creator_youtube")
                    )
                }
                item {
                    OutlinedTextField(
                        value = creatorInstagram,
                        onValueChange = { if (it.length <= 300) creatorInstagram = it },
                        label = { Text("Instagram ID / Link (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_video_creator_instagram")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initialVideo ?: RepairVideo()
                    onSave(
                        base.copy(
                            title = title.trim(),
                            platform = platform,
                            originalUrl = url.trim(),
                            applianceType = appliance,
                            brand = brand.trim(),
                            modelNumber = model.trim(),
                            errorCode = errorCode.trim(),
                            sparePartName = partName.trim(),
                            creatorName = creatorName.trim(),
                            creatorYoutube = creatorYoutube.trim(),
                            creatorInstagram = creatorInstagram.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && url.isNotBlank()
            ) { Text(if (isEditing) "Update" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// SCREEN 08 — TELUGU AI TECHNICIAN ASSISTANT
@Composable
fun AiAssistantScreen(
    language: String,
    conversations: List<AiConversation>,
    messages: List<AiMessage>,
    streamingText: String?,
    busy: Boolean,
    error: String?,
    isAdmin: Boolean = true,
    onToggleLanguage: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSelectConversation: (String) -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String, Bitmap?, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalAppCopy.current
    val extras = LocalHappyHomeExtras.current
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedPath by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var pendingCamUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            attachedBitmap = loadScaledBitmap(uri.toString(), context)
            attachedPath = saveCompressedImage(context, uri).orEmpty()
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCamUri
        if (ok && uri != null) scope.launch {
            attachedBitmap = loadScaledBitmap(uri.toString(), context)
            attachedPath = saveCompressedImage(context, uri).orEmpty()
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + (if (streamingText != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Column(Modifier.fillMaxSize()) {
        HappyHomeTopBar(
            title = copy.tabAi,
            subtitle = if (language == "te") "తెలుగు & English • Gemini Vision" else "Telugu & English • Gemini Vision",
            actions = {
                if (!isAdmin) {
                    TextButton(onClick = onToggleLanguage, modifier = Modifier.testTag("ai_lang_toggle")) {
                        Icon(Icons.Default.Translate, contentDescription = "Toggle Language", modifier = Modifier.size(18.dp), tint = extras.neonPinkSoft)
                        Spacer(Modifier.width(4.dp))
                        Text(if (language == "te") "EN" else "తె", color = extras.neonPinkSoft, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, contentDescription = "Chat History")
                }
                IconButton(onClick = onNewChat) {
                    Icon(Icons.Default.Add, contentDescription = "New Chat")
                }
                if (!isAdmin) {
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("ai_sign_out")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AsyncImage(
                                model = R.drawable.img_ai_assistant_orb,
                                contentDescription = "AI Assistant",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (language == "te") "టెక్నీషియన్ ఏఐ సహాయకుడు" else "Senior Technician AI",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    if (language == "te") "AC, Fridge, Washing Machine, PCB ఎర్రర్ కోడ్స్ & మల్టీమీటర్ టెస్టింగ్ అడగండి."
                                    else "Ask in Telugu or English about error codes, PCB diagnosis, readings, or upload a photo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "LG AC CH38 fault testing",
                                "Samsung WM 4E error తెలుగులో",
                                "Fridge inverter PCB multimeter check"
                            ).forEach { prompt ->
                                FilterChip(selected = false, onClick = { input = prompt }, label = { Text(prompt) })
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        ),
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(if (isUser) 0.82f else 0.94f)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            if (msg.imageAttached) {
                                Text("📷 Image attached", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            if (streamingText != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(0.94f)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            if (streamingText.isBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Diagnosing...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            if (!error.isNullOrBlank()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Attached image preview
        attachedBitmap?.let { bmp ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(bmp.asImageBitmap(), contentDescription = "Preview", contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                Text("Photo ready for Gemini Vision", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedBitmap = null; attachedPath = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove photo")
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 12.dp, bottom = 84.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                val uri = createTempCameraUri(context)
                pendingCamUri = uri
                runCatching { camera.launch(uri) }
            }) { Icon(Icons.Default.CameraAlt, contentDescription = "Camera") }
            IconButton(onClick = {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Gallery") }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (language == "te") "తెలుగులో అడగండి..." else "Ask AI technician...") },
                trailingIcon = { VoiceInputIconButton(language) { input = (input + " " + it).trim() } },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f).testTag("ai_chat_input")
            )
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    val prompt = input.trim()
                    val bmp = attachedBitmap
                    val path = attachedPath
                    input = ""
                    attachedBitmap = null
                    attachedPath = ""
                    onSendMessage(prompt, bmp, path)
                },
                enabled = !busy && (input.isNotBlank() || attachedBitmap != null),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Chat History") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (conversations.isEmpty()) {
                        item { Text("No previous conversations yet.", style = MaterialTheme.typography.bodySmall) }
                    }
                    items(conversations.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }, key = { it.id }) { c ->
                        GlassCard(
                            onClick = { onSelectConversation(c.id); showHistory = false },
                            contentPadding = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(c.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(c.lastMessagePreview, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onNewChat(); showHistory = false }) { Text("New Chat") }
            },
            dismissButton = {
                TextButton(onClick = { showHistory = false }) { Text("Close") }
            }
        )
    }
}
