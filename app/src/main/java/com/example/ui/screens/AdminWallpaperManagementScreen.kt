package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.AppWallpaper
import com.example.data.model.WallpaperConstraints
import com.example.data.model.WallpaperUploadState
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppLargeButtonShape
import com.example.ui.components.BrandBottomWaveOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminWallpaperManagementScreen(
    wallpapers: List<AppWallpaper>,
    uploadState: WallpaperUploadState,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUploadSelected: (List<android.net.Uri>) -> Unit,
    onReplaceSelected: (AppWallpaper, android.net.Uri) -> Unit,
    onToggleActive: (AppWallpaper, Boolean) -> Unit,
    onMoveUp: (AppWallpaper) -> Unit,
    onMoveDown: (AppWallpaper) -> Unit,
    onDeleteConfirm: (AppWallpaper) -> Unit
) {
    val s = appStrings()

    BackHandler(onBack = onBack)

    var replaceTarget by remember { mutableStateOf<AppWallpaper?>(null) }
    var deleteTarget by remember { mutableStateOf<AppWallpaper?>(null) }
    var previewTarget by remember { mutableStateOf<AppWallpaper?>(null) }

    val remainingSlots = (WallpaperConstraints.MAX_WALLPAPERS - wallpapers.size).coerceAtLeast(0)
    val activeCount = remember(wallpapers) { wallpapers.count { it.active } }

    // Play-Policy compliant zero-permission Android Photo Picker (multi-select up to 10)
    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = WallpaperConstraints.MAX_WALLPAPERS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUploadSelected(uris)
        }
    }

    // Play-Policy compliant zero-permission single image picker for replacing an existing wallpaper
    val replaceImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = replaceTarget
        replaceTarget = null
        if (uri != null && target != null) {
            onReplaceSelected(target, uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.t("Wallpaper Management", "वॉलपेपर प्रबंधन"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.t(
                                "${wallpapers.size}/${WallpaperConstraints.MAX_WALLPAPERS} uploaded • $activeCount active",
                                "${wallpapers.size}/${WallpaperConstraints.MAX_WALLPAPERS} अपलोड • $activeCount सक्रिय"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("wallpaper_mgmt_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.t("Back", "वापस"))
                    }
                }
            )
        },
        bottomBar = {
            BrandBottomWaveOverlay(
                waveHeight = 22.dp,
                includeSystemNavInset = true
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Summary + Upload Action Header Card
            item {
                Card(
                    shape = AppCardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = s.t("Manage Portal Wallpapers", "पोर्टल वॉलपेपर प्रबंधित करें"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = s.t(
                                        "Upload 5–10 images to Firebase Storage. Reorder, replace, activate, or remove anytime.",
                                        "Firebase Storage में 5–10 छवियाँ अपलोड करें। क्रम बदलें, बदलें, सक्रिय करें या हटाएँ।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (wallpapers.size in WallpaperConstraints.MIN_RECOMMENDED..WallpaperConstraints.MAX_WALLPAPERS) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            ) {
                                Text(
                                    text = "${wallpapers.size}/${WallpaperConstraints.MAX_WALLPAPERS}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (wallpapers.size < WallpaperConstraints.MIN_RECOMMENDED) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.t(
                                        "Recommended: Upload at least ${WallpaperConstraints.MIN_RECOMMENDED} images (up to ${WallpaperConstraints.MAX_WALLPAPERS} max).",
                                        "सुझाव: कम से कम ${WallpaperConstraints.MIN_RECOMMENDED} छवियाँ अपलोड करें (अधिकतम ${WallpaperConstraints.MAX_WALLPAPERS})।"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                multiImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy && !uploadState.inProgress && remainingSlots > 0,
                            shape = AppLargeButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_wallpapers_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (remainingSlots > 0) {
                                    s.t(
                                        "Upload Wallpapers ($remainingSlots slots left)",
                                        "वॉलपेपर अपलोड करें ($remainingSlots स्लॉट शेष)"
                                    )
                                } else {
                                    s.t("Maximum 10 Wallpapers Reached", "अधिकतम 10 वॉलपेपर पूरे हो गए")
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        AnimatedVisibility(visible = uploadState.inProgress) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = uploadState.statusLabel.ifBlank { s.t("Uploading...", "अपलोड हो रहा है...") },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    LinearProgressIndicator(
                                        progress = { uploadState.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State (Strictly no dummy images or static placeholders)
            if (wallpapers.isEmpty()) {
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = s.t("No Wallpapers Uploaded Yet", "अभी कोई वॉलपेपर अपलोड नहीं हुआ है"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = s.t(
                                    "Tap \"Upload Wallpapers\" above to select 5–10 images from your device and store them securely in Firebase Storage.",
                                    "अपने फ़ोन से 5–10 छवियाँ चुनकर Firebase Storage में सुरक्षित रूप से अपलोड करने के लिए ऊपर बटन दबाएँ।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(wallpapers, key = { _, item -> item.id }) { index, wallpaper ->
                    WallpaperAdminCard(
                        index = index,
                        totalCount = wallpapers.size,
                        wallpaper = wallpaper,
                        controlsEnabled = !isBusy && !uploadState.inProgress,
                        onPreview = { previewTarget = wallpaper },
                        onToggleActive = { active -> onToggleActive(wallpaper, active) },
                        onMoveUp = { onMoveUp(wallpaper) },
                        onMoveDown = { onMoveDown(wallpaper) },
                        onReplace = {
                            replaceTarget = wallpaper
                            replaceImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onDelete = { deleteTarget = wallpaper }
                    )
                }
            }
        }
    }

    // Full-size Wallpaper Preview Dialog
    previewTarget?.let { wp ->
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Text(wp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${wp.fileName} • ${(wp.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = wp.imageUrl,
                        contentDescription = wp.title,
                        contentScale = ContentScale.Crop,
                        loading = { CircularProgressIndicator(modifier = Modifier.size(28.dp)) },
                        error = {
                            Icon(
                                Icons.Default.BrokenImage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { previewTarget = null }, shape = AppButtonShape) {
                    Text(s.close)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { wp ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text(s.t("Delete Wallpaper?", "वॉलपेपर हटाएँ?")) },
            text = {
                Text(
                    s.t(
                        "Remove \"${wp.title}\" (${wp.fileName}) permanently from Firebase Storage and Firestore?",
                        "क्या आप \"${wp.title}\" (${wp.fileName}) को Firebase Storage और Firestore से स्थायी रूप से हटाना चाहते हैं?"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        onDeleteConfirm(wp)
                    },
                    shape = AppButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_wallpaper_button")
                ) {
                    Text(s.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun WallpaperAdminCard(
    index: Int,
    totalCount: Int,
    wallpaper: AppWallpaper,
    controlsEnabled: Boolean,
    onPreview: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit
) {
    val s = appStrings()

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (wallpaper.active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallpaper_card_${wallpaper.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Preview Thumbnail (Tap to inspect full preview)
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(onClick = onPreview),
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = wallpaper.imageUrl,
                        contentDescription = wallpaper.title,
                        contentScale = ContentScale.Crop,
                        loading = { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) },
                        error = {
                            Icon(
                                imageVector = Icons.Default.BrokenImage,
                                contentDescription = "Failed to load thumbnail",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = wallpaper.title.ifBlank { "Wallpaper ${index + 1}" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${wallpaper.fileName} • ${(wallpaper.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (wallpaper.active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = if (wallpaper.active) s.t("Active", "सक्रिय") else s.t("Inactive", "निष्क्रिय"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (wallpaper.active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Switch(
                            checked = wallpaper.active,
                            onCheckedChange = onToggleActive,
                            enabled = controlsEnabled,
                            modifier = Modifier.testTag("wallpaper_active_switch_${wallpaper.id}")
                        )
                    }
                }
            }

            // Reorder, Replace, and Delete Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = controlsEnabled && index > 0,
                    modifier = Modifier.testTag("wallpaper_move_up_${wallpaper.id}")
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = s.t("Move Up", "ऊपर करें"))
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = controlsEnabled && index < totalCount - 1,
                    modifier = Modifier.testTag("wallpaper_move_down_${wallpaper.id}")
                ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = s.t("Move Down", "नीचे करें"))
                }
                FilledTonalButton(
                    onClick = onReplace,
                    enabled = controlsEnabled,
                    shape = AppButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("wallpaper_replace_${wallpaper.id}")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.t("Replace", "बदलें"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDelete,
                    enabled = controlsEnabled,
                    shape = AppButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("wallpaper_delete_${wallpaper.id}")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.delete, maxLines = 1)
                }
            }
        }
    }
}
