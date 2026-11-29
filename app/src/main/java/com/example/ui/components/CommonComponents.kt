package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CompanySettings
import com.example.data.model.PendingDocumentDraft
import com.example.data.util.DeviceMediaHelper
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.theme.StatusActiveBg
import com.example.ui.theme.StatusActiveFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusRejectedBg
import com.example.ui.theme.StatusRejectedFg
import com.example.ui.theme.StatusReviewBg
import com.example.ui.theme.StatusReviewFg
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedFg
import kotlinx.coroutines.launch

@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = "Switch language",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (currentLanguage == AppLanguage.EN) "हिन्दी" else "English",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val (bg, fg) = when (status) {
        "VERIFIED", "PAID", "COMPLETED", "APPROVED", "REGISTERED", "RESOLVED", "CHECKED_OUT" ->
            StatusVerifiedBg to StatusVerifiedFg
        "PENDING", "PENDING_VERIFICATION", "UNPAID", "OPEN" ->
            StatusPendingBg to StatusPendingFg
        "ADMIN_REVIEW", "UNDER_REVIEW", "CAREGIVER_ASSIGNED", "CONFIRMED", "PARTIALLY_PAID", "RESCHEDULED" ->
            StatusReviewBg to StatusReviewFg
        "IN_PROGRESS", "DISPATCHED", "CHECKED_IN" ->
            StatusActiveBg to StatusActiveFg
        "REJECTED", "CANCELLED", "REFUNDED" ->
            StatusRejectedBg to StatusRejectedFg
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = s.statusLabel(status),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "dropdown_field"
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun LocationCaptureField(
    mapsLink: String,
    onMapsLinkChange: (String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    var capturing by remember { mutableStateOf(false) }

    fun fetchLocation() {
        capturing = true
        scope.launch {
            val res = DeviceMediaHelper.captureSingleMapsLink(context)
            capturing = false
            res.onSuccess { link ->
                onMapsLinkChange(link)
                onMessage(s.t("GPS location captured!", "GPS लोकेशन प्राप्त हो गई!"))
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: s.t("Unable to fetch GPS. Enter Maps link manually.", "GPS प्राप्त नहीं हो सका। मैन्युअल लिंक डालें।"))
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        } else {
            onMessage(s.t("Location permission denied. You can paste a Google Maps link manually.", "लोकेशन अनुमति अस्वीकृत। आप मैन्युअल गूगल मैप्स लिंक डाल सकते हैं।"))
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = mapsLink,
            onValueChange = onMapsLinkChange,
            label = { Text(s.mapsLinkLabel) },
            placeholder = { Text("https://maps.google.com/?q=23.40,85.32") },
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("maps_link_input")
        )
        FilledTonalButton(
            onClick = {
                val hasFine = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    fetchLocation()
                } else {
                    permLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            enabled = !capturing,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("capture_gps_button")
        ) {
            if (capturing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(s.captureGps)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentUploadSection(
    categories: List<Pair<String, String>>,
    drafts: List<PendingDocumentDraft>,
    onAddDraft: (PendingDocumentDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(categories.first().first) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewDraft by remember { mutableStateOf<PendingDocumentDraft?>(null) }
    var processing by remember { mutableStateOf(false) }

    fun handleSelectedUri(uri: Uri?) {
        if (uri == null) return
        processing = true
        scope.launch {
            val res = DeviceMediaHelper.extractDocumentDraft(context, uri, selectedCategory)
            processing = false
            res.onSuccess { onAddDraft(it) }
                .onFailure { onError(it.localizedMessage ?: "Failed to attach file") }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleSelectedUri(uri) }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> handleSelectedUri(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) handleSelectedUri(pendingCameraUri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = DeviceMediaHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            onError(s.t("Camera permission denied. Use Gallery or PDF upload instead.", "कैमरा अनुमति अस्वीकृत। गैलरी या PDF अपलोड का उपयोग करें।"))
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val currentDisplay = categories.firstOrNull { it.first == selectedCategory }?.second ?: selectedCategory
        DropdownField(
            label = s.documentCategory,
            selected = currentDisplay,
            options = categories.map { it.second },
            onSelect = { label ->
                selectedCategory = categories.firstOrNull { it.second == label }?.first ?: categories.first().first
            },
            testTag = "document_category_dropdown"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !processing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("doc_gallery_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.addPhotoGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            FilledTonalButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        val uri = DeviceMediaHelper.createCameraCaptureUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                enabled = !processing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("doc_camera_button")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.addCamera, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                },
                enabled = !processing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("doc_pdf_button")
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.addPdfDoc, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (processing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(s.t("Processing attachment...", "फ़ाइल प्रोसेस हो रही है..."), style = MaterialTheme.typography.bodySmall)
            }
        }

        if (drafts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.noDocumentsYet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                drafts.forEach { draft ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val bmp = remember(draft.previewBase64) {
                                DeviceMediaHelper.decodeBase64Bitmap(draft.previewBase64)
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = draft.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { previewDraft = draft }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = draft.fileName,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = draft.category.replace('_', ' '),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${draft.fileName} • ${draft.fileSizeBytes / 1024} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (draft.previewBase64.isNotBlank()) {
                                IconButton(onClick = { previewDraft = draft }) {
                                    Icon(Icons.Default.Visibility, contentDescription = "Preview document")
                                }
                            }
                            IconButton(onClick = { onRemoveDraft(draft.localId) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove document",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewDraft?.let { item ->
        Base64ImagePreviewDialog(
            title = item.category.replace('_', ' '),
            subtitle = item.fileName,
            base64 = item.previewBase64,
            onDismiss = { previewDraft = null }
        )
    }
}

@Composable
fun Base64ImagePreviewDialog(
    title: String,
    subtitle: String,
    base64: String,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val bitmap = remember(base64) { DeviceMediaHelper.decodeBase64Bitmap(base64) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text(s.t("PDF / File attached securely. Preview available for image files.", "PDF / फ़ाइल सुरक्षित रूप से संलग्न है।"))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
            }
        }
    )
}

@Composable
fun BookingWorkflowStepper(
    currentStatus: String,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        "PENDING" to "Pending",
        "ADMIN_REVIEW" to "Review",
        "APPROVED" to "Approved",
        "CAREGIVER_ASSIGNED" to "Assigned",
        "CONFIRMED" to "Confirmed",
        "IN_PROGRESS" to "Active",
        "COMPLETED" to "Done"
    )
    val currentIndex = steps.indexOfFirst { it.first == currentStatus }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (currentStatus in setOf("REJECTED", "CANCELLED", "RESCHEDULED")) {
            StatusBadge(status = currentStatus)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { idx, (_, shortLabel) ->
                    val reached = currentIndex >= idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (idx == currentIndex) 16.dp else 11.dp)
                                .clip(CircleShape)
                                .background(
                                    if (reached) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (reached && idx == currentIndex) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompanyContactCard(
    settings: CompanySettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = settings.companyName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${s.hqLabel}: ${settings.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                        context.startActivity(intent)
                    },
                    contentPadding = ButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_call_button")
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call support", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.t("Call", "कॉल"))
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.email}"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_email_button")
                ) {
                    Icon(Icons.Default.Email, contentDescription = "Email support", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.t("Email", "ईमेल"))
                }
                OutlinedButton(
                    onClick = {
                        val url = settings.website.trim()
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_web_button")
                ) {
                    Icon(Icons.Default.Public, contentDescription = "Website", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.t("Web", "वेब"))
                }
            }
        }
    }
}
