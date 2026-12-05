package com.example.ui.components

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.CompanySettings
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.util.LoadedProfilePhotoSource
import com.example.data.util.ProfilePictureStorageHelper
import com.example.i18n.appStrings
import kotlinx.coroutines.launch

@Composable
fun ProfileAvatar(
    photoUrl: String,
    name: String,
    isNurse: Boolean,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    localBytes: ByteArray? = null,
    onClick: (() -> Unit)? = null
) {
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> ""
        }
    }
    val localBitmap = remember(localBytes) {
        localBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    val containerBg = if (isNurse) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    val contentFg = if (isNurse) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val borderColor = if (isNurse) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerBg)
            .border(1.5.dp, borderColor, CircleShape)
            .then(clickMod)
    ) {
        when {
            localBitmap != null -> {
                Image(
                    bitmap = localBitmap,
                    contentDescription = "$name profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            photoUrl.isNotBlank() -> {
                SubcomposeAsyncImage(
                    model = photoUrl,
                    contentDescription = "$name profile picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size((size.value * 0.42f).dp.coerceIn(14.dp, 26.dp)),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        DefaultAvatarFallback(initials = initials, isNurse = isNurse, size = size, tint = contentFg)
                    }
                )
            }
            else -> {
                DefaultAvatarFallback(initials = initials, isNurse = isNurse, size = size, tint = contentFg)
            }
        }
    }
}

@Composable
private fun DefaultAvatarFallback(
    initials: String,
    isNurse: Boolean,
    size: Dp,
    tint: Color
) {
    if (initials.isNotBlank()) {
        Text(
            text = initials,
            style = if (size >= 72.dp) MaterialTheme.typography.headlineSmall
            else if (size >= 48.dp) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    } else {
        Icon(
            imageVector = if (isNurse) Icons.Default.MedicalServices else Icons.Default.Person,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size.value * 0.52f).dp)
        )
    }
}

/**
 * Interactive profile picture crop & preview dialog supporting JPG, JPEG, and PNG.
 * Lets the user drag, zoom (1.0x - 3.0x), and rotate 90° before confirming upload.
 */
@Composable
fun ProfilePhotoCropPreviewDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onConfirmDraft: (PendingProfilePhotoDraft) -> Unit,
    onError: (String) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loadedSource by remember(sourceUri) { mutableStateOf<LoadedProfilePhotoSource?>(null) }
    var loadError by remember(sourceUri) { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    var zoom by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetXFraction by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetYFraction by remember(sourceUri) { mutableFloatStateOf(0f) }
    var rotationDegrees by remember(sourceUri) { mutableFloatStateOf(0f) }
    var viewportPx by remember { mutableFloatStateOf(240f) }

    LaunchedEffect(sourceUri) {
        val result = ProfilePictureStorageHelper.loadPhotoForCropPreview(context, sourceUri)
        result.onSuccess { loadedSource = it }
            .onFailure { err ->
                loadError = err.localizedMessage ?: "Unsupported image format. Use JPG, JPEG, or PNG."
            }
    }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = s.t("Adjust Profile Picture", "प्रोफ़ाइल फोटो समायोजित करें"),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = s.t("Drag & zoom to center your photo (JPG / PNG)", "फोटो सेट करने के लिए ड्रैग व ज़ूम करें (JPG / PNG)"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    loadError != null -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = loadError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    loadedSource == null -> {
                        Box(
                            modifier = Modifier.size(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    else -> {
                        val src = loadedSource!!
                        val imageBitmap = remember(src) { src.bitmap.asImageBitmap() }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(230.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .onSizeChanged { viewportPx = it.width.toFloat().coerceAtLeast(1f) }
                                .pointerInput(zoom) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val sensitivity = (viewportPx * 0.45f).coerceAtLeast(60f)
                                        offsetXFraction = (offsetXFraction + dragAmount.x / sensitivity).coerceIn(-1f, 1f)
                                        offsetYFraction = (offsetYFraction + dragAmount.y / sensitivity).coerceIn(-1f, 1f)
                                    }
                                }
                        ) {
                            val maxShift = viewportPx * 0.35f * (zoom - 1f).coerceAtLeast(0.25f)
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = s.t("Profile photo preview", "प्रोफ़ाइल फोटो प्रीव्यू"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = offsetXFraction * maxShift
                                        translationY = offsetYFraction * maxShift
                                        rotationZ = rotationDegrees
                                    }
                            )

                            // Circular crop framing overlay
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = size.minDimension / 2f - 4.dp.toPx()
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.9f),
                                    radius = radius,
                                    style = Stroke(
                                        width = 2.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    )
                                )
                            }
                        }

                        // Zoom slider & Rotate / Reset controls
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.t("Zoom: ${"%.1f".format(zoom)}x", "ज़ूम: ${"%.1f".format(zoom)}x"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                                        modifier = Modifier.testTag("profile_photo_rotate_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.RotateRight,
                                            contentDescription = s.t("Rotate 90°", "90° घुमाएँ")
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            zoom = 1f
                                            offsetXFraction = 0f
                                            offsetYFraction = 0f
                                            rotationDegrees = 0f
                                        },
                                        modifier = Modifier.testTag("profile_photo_reset_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = s.t("Reset crop", "रीसेट करें")
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = zoom,
                                onValueChange = { zoom = it },
                                valueRange = 1f..3f,
                                modifier = Modifier.fillMaxWidth().testTag("profile_photo_zoom_slider")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.t(
                                    "Profile picture is for identification only and is kept separate from ID verification documents.",
                                    "प्रोफ़ाइल फोटो केवल पहचान के लिए है और सरकारी सत्यापन दस्तावेज़ों से अलग रखी जाती है।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val src = loadedSource ?: return@Button
                    isProcessing = true
                    scope.launch {
                        val rendered = ProfilePictureStorageHelper.renderCroppedAvatarDraft(
                            source = src,
                            zoom = zoom,
                            offsetXFraction = offsetXFraction,
                            offsetYFraction = offsetYFraction,
                            rotationDegrees = rotationDegrees
                        )
                        isProcessing = false
                        rendered.onSuccess { draft ->
                            onConfirmDraft(draft)
                        }.onFailure { err ->
                            onError(err.localizedMessage ?: "Failed to crop profile photo.")
                        }
                    }
                },
                enabled = loadedSource != null && loadError == null && !isProcessing,
                shape = AppButtonShape,
                modifier = Modifier.testTag("confirm_profile_photo_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(s.t("Use Photo", "फोटो उपयोग करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) {
                Text(s.cancel)
            }
        }
    )
}

/**
 * Profile Picture picker card for Patient & Nurse Registration screens.
 * Uses Play-Policy zero-permission Android Photo Picker -> opens interactive crop/preview modal.
 */
@Composable
fun ProfilePhotoRegistrationCard(
    draft: PendingProfilePhotoDraft?,
    displayName: String,
    isNurse: Boolean,
    onDraftSelected: (PendingProfilePhotoDraft) -> Unit,
    onRemoveDraft: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProfileAvatar(
                photoUrl = "",
                localBytes = draft?.bytes,
                name = displayName.ifBlank { if (isNurse) "N" else "P" },
                isNurse = isNurse,
                size = 68.dp,
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag(if (isNurse) "nurse_reg_profile_avatar" else "patient_reg_profile_avatar")
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = s.t("Profile Picture (Optional)", "प्रोफ़ाइल फोटो (वैकल्पिक)"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (draft != null) {
                        s.t(
                            "Photo ready (${draft.bytes.size / 1024} KB • ${draft.extension.uppercase()})",
                            "फोटो तैयार (${draft.bytes.size / 1024} KB • ${draft.extension.uppercase()})"
                        )
                    } else {
                        s.t(
                            "JPG, JPEG or PNG • Separate from ID documents",
                            "JPG, JPEG या PNG • पहचान दस्तावेज़ों से अलग"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = AppButtonShape,
                        modifier = Modifier.testTag(if (isNurse) "nurse_pick_profile_photo_btn" else "patient_pick_profile_photo_btn")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (draft == null) s.t("Upload Photo", "फोटो चुनें")
                            else s.t("Change", "बदलें")
                        )
                    }
                    if (draft != null) {
                        IconButton(
                            onClick = onRemoveDraft,
                            modifier = Modifier.testTag("remove_reg_profile_photo_btn")
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = s.t("Remove photo", "फोटो हटाएँ"),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    pendingCropUri?.let { uri ->
        ProfilePhotoCropPreviewDialog(
            sourceUri = uri,
            onDismiss = { pendingCropUri = null },
            onConfirmDraft = { readyDraft ->
                pendingCropUri = null
                onDraftSelected(readyDraft)
            },
            onError = { msg ->
                pendingCropUri = null
                onError(msg)
            }
        )
    }
}

/**
 * Compact upload progress banner displayed while a profile photo is uploading to Firebase Storage.
 */
@Composable
fun ProfilePhotoUploadBanner(
    uploadState: ProfilePhotoUploadState,
    modifier: Modifier = Modifier
) {
    if (!uploadState.inProgress) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = uploadState.statusLabel.ifBlank { "Uploading profile picture..." },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${(uploadState.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { uploadState.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
            )
        }
    }
}

/**
 * Larger high-clarity profile picture modal for Admin & user quick visual identification.
 */
@Composable
fun FullProfilePhotoDialog(
    title: String,
    subtitle: String,
    photoUrl: String,
    isNurse: Boolean,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = s.close)
                }
            }
        },
        text = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                if (photoUrl.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = photoUrl,
                        contentDescription = "$title profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = { CircularProgressIndicator() },
                        error = {
                            ProfileAvatar(photoUrl = "", name = title, isNurse = isNurse, size = 128.dp)
                        }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileAvatar(photoUrl = "", name = title, isNurse = isNurse, size = 120.dp)
                        Text(
                            text = s.t("No profile picture uploaded yet", "अभी कोई प्रोफ़ाइल फोटो अपलोड नहीं है"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = AppButtonShape) {
                Text(s.close)
            }
        }
    )
}

/**
 * Access restriction gate shown in MainActivity when an Admin has Suspended, Archived,
 * or Soft-Deleted a Patient or Nurse account.
 */
@Composable
fun SuspendedAccountScreen(
    accountStatus: String,
    reason: String,
    companySettings: CompanySettings,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    ConfirmExitBackHandler()

    val headline = when (accountStatus) {
        ProfileAccountStatus.SUSPENDED -> s.t("Account Suspended", "खाता निलंबित है")
        ProfileAccountStatus.ARCHIVED -> s.t("Profile Archived", "प्रोफ़ाइल आर्काइव की गई है")
        ProfileAccountStatus.DELETED -> s.t("Profile Removed", "प्रोफ़ाइल हटाई गई है")
        else -> s.t("Account Restricted", "खाता प्रतिबंधित है")
    }
    val body = when (accountStatus) {
        ProfileAccountStatus.SUSPENDED -> s.t(
            "Your account has been temporarily suspended by Healthy Home Healthcare Administration. Restricted features are disabled until an Admin reactivates your account.",
            "आपका खाता Healthy Home Healthcare एडमिन द्वारा अस्थायी रूप से निलंबित किया गया है। एडमिन द्वारा पुनः सक्रिय करने तक सेवाएँ बंद हैं।"
        )
        ProfileAccountStatus.ARCHIVED -> s.t(
            "Your profile has been archived by Administration. Please contact our Ranchi office if you wish to reactivate your account.",
            "आपकी प्रोफ़ाइल एडमिन द्वारा आर्काइव की गई है। पुनः सक्रिय करने के लिए हमारे राँची कार्यालय से संपर्क करें।"
        )
        else -> s.t(
            "This profile has been removed from active service by Administration. Historical records remain securely archived.",
            "यह प्रोफ़ाइल एडमिन द्वारा सक्रिय सूची से हटा दी गई है। ऐतिहासिक रिकॉर्ड सुरक्षित हैं।"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071A38),
                        Color(0xFF0A2754),
                        Color(0xFF061630)
                    )
                )
            )
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp)
                .testTag("account_restricted_screen")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = headline,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                StatusBadge(accountStatus)
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (reason.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = s.t("Admin Remarks", "एडमिन कारण"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(text = reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${companySettings.phone}"))
                        runCatching { context.startActivity(intent) }
                    },
                    shape = AppButtonShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${s.t("Contact Support", "सहायता से संपर्क करें")}: ${companySettings.phone}")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = AppButtonShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("suspended_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.signOut)
                }
            }
        }

        BrandBottomWaveOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            waveHeight = 70.dp,
            includeSystemNavInset = true
        )
    }
}
