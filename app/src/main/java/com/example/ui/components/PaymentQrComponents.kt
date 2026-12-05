package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.model.CompanySettings
import com.example.data.util.PaymentQrStorageHelper
import com.example.i18n.appStrings
import kotlinx.coroutines.launch

@Composable
fun AdminPaymentQrManagerCard(
    companySettings: CompanySettings,
    isBusy: Boolean,
    onUploadQr: (Uri) -> Unit,
    onRemoveQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    var showFullPreview by remember { mutableStateOf(false) }

    val qrPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUploadQr(uri)
        }
    }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_payment_qr_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "Official UPI QR Code",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Official UPI Payment QR Code", "आधिकारिक UPI भुगतान QR कोड"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.t(
                            "Upload or replace anytime. Immediately visible on every Patient Profile & Payment screen.",
                            "कभी भी अपलोड या बदलें। तुरंत हर मरीज के प्रोफ़ाइल और भुगतान पेज पर दिखाई देगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (companySettings.upiQrImageUrl.isNotBlank()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    QrScanWhiteFrame(
                        qrImageUrl = companySettings.upiQrImageUrl,
                        frameSize = 210.dp,
                        onClick = { showFullPreview = true }
                    )
                }
                Text(
                    text = s.t(
                        "Tap QR to preview full screen • Active UPI ID: ${companySettings.upiId}",
                        "बड़ा देखने के लिए QR पर टैप करें • सक्रिय UPI ID: ${companySettings.upiId}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = s.t("No Payment QR Code Uploaded Yet", "अभी कोई भुगतान QR कोड अपलोड नहीं है"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.t(
                                "Upload your official PhonePe / GPay / Paytm / BharatPe QR image below so patients can scan and pay effortlessly.",
                                "नीचे अपना आधिकारिक PhonePe / GPay / Paytm / BharatPe QR कोड अपलोड करें ताकि मरीज स्कैन करके भुगतान कर सकें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        qrPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isBusy,
                    shape = AppButtonShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_upload_payment_qr_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (companySettings.upiQrImageUrl.isBlank()) {
                            s.t("Upload QR Code", "QR अपलोड करें")
                        } else {
                            s.t("Change QR Code", "QR बदलें")
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (companySettings.upiQrImageUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemoveQr,
                        enabled = !isBusy,
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_remove_payment_qr_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove QR", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.t("Remove", "हटाएँ"), maxLines = 1)
                    }
                }
            }
        }
    }

    if (showFullPreview && companySettings.upiQrImageUrl.isNotBlank()) {
        FullScreenQrScanDialog(
            companySettings = companySettings,
            amountInr = null,
            onDismiss = { showFullPreview = false }
        )
    }
}

@Composable
fun OfficialPaymentQrCard(
    companySettings: CompanySettings,
    onMessage: (String) -> Unit,
    amountInr: Long? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showFullScreen by remember { mutableStateOf(false) }
    var workingAction by remember { mutableStateOf(false) }
    val hasQr = companySettings.upiQrImageUrl.isNotBlank()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (compact) 0.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_payment_qr_card")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "Scan & Pay UPI QR",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Scan & Pay — Official UPI QR", "स्कैन कर भुगतान करें — आधिकारिक QR"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${companySettings.upiPayeeName.ifBlank { "Healthy Home Healthcare" }} • ${companySettings.upiId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (amountInr != null && amountInr > 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "₹$amountInr",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (hasQr) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    QrScanWhiteFrame(
                        qrImageUrl = companySettings.upiQrImageUrl,
                        frameSize = if (compact) 185.dp else 230.dp,
                        onClick = { showFullScreen = true }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = s.t(
                            "Tap QR to enlarge for easy scanning",
                            "आसानी से स्कैन करने के लिए QR पर टैप करें"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (workingAction) return@FilledTonalButton
                            workingAction = true
                            scope.launch {
                                val res = PaymentQrStorageHelper.saveQrToGallery(
                                    context = context,
                                    imageUrl = companySettings.upiQrImageUrl,
                                    payeeName = companySettings.upiPayeeName
                                )
                                workingAction = false
                                res.onSuccess { loc ->
                                    onMessage(
                                        s.t(
                                            "QR saved to Gallery ($loc). Open GPay/PhonePe/Paytm → Scan QR → Upload from Gallery.",
                                            "QR गैलरी में सेव हो गया! GPay/PhonePe/Paytm खोलें → Scan QR → Gallery से चुनें।"
                                        )
                                    )
                                }.onFailure { err ->
                                    onMessage(err.localizedMessage ?: "Failed to save QR image.")
                                }
                            }
                        },
                        enabled = !workingAction,
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("patient_save_qr_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Save QR", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = s.t("Save QR", "QR सेव"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(companySettings.upiId.trim()))
                            onMessage(
                                s.t(
                                    "UPI ID copied: ${companySettings.upiId.trim()}",
                                    "UPI ID कॉपी हो गई: ${companySettings.upiId.trim()}"
                                )
                            )
                        },
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("patient_qr_copy_upi_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = s.t("Copy UPI", "UPI कॉपी"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (workingAction) return@OutlinedButton
                            workingAction = true
                            scope.launch {
                                val res = PaymentQrStorageHelper.shareQrImage(
                                    context = context,
                                    imageUrl = companySettings.upiQrImageUrl,
                                    upiId = companySettings.upiId,
                                    payeeName = companySettings.upiPayeeName
                                )
                                workingAction = false
                                res.onFailure { err ->
                                    onMessage(err.localizedMessage ?: "Unable to share QR code.")
                                }
                            }
                        },
                        enabled = !workingAction,
                        shape = AppButtonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("patient_share_qr_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share QR", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = s.t("Share", "शेयर"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = s.t(
                        "Scan via any UPI app (Google Pay, PhonePe, Paytm, BHIM) or save QR to Gallery to pay from this phone. After paying, submit your 12-digit UTR in Payments for Admin verification.",
                        "किसी भी UPI ऐप (Google Pay, PhonePe, Paytm, BHIM) से स्कैन करें या इस फ़ोन से भुगतान के लिए 'QR सेव' कर गैलरी से स्कैन करें। भुगतान के बाद 12 अंकों का UTR जमा करें।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.t(
                                "Payment QR code will appear here once uploaded by Admin. You can still copy our official UPI ID below to pay.",
                                "एडमिन द्वारा QR कोड अपलोड होते ही यहाँ दिखाई देगा। तब तक आप नीचे दी गई आधिकारिक UPI ID से भुगतान कर सकते हैं।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(companySettings.upiId.trim()))
                                onMessage(
                                    s.t(
                                        "UPI ID copied: ${companySettings.upiId.trim()}",
                                        "UPI ID कॉपी हो गई: ${companySettings.upiId.trim()}"
                                    )
                                )
                            },
                            shape = AppButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("patient_qr_placeholder_copy_upi_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Copy UPI ID (${companySettings.upiId})", "UPI ID कॉपी करें (${companySettings.upiId})"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showFullScreen && hasQr) {
        FullScreenQrScanDialog(
            companySettings = companySettings,
            amountInr = amountInr,
            onDismiss = { showFullScreen = false }
        )
    }
}

@Composable
private fun QrScanWhiteFrame(
    qrImageUrl: String,
    frameSize: Dp,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val request = remember(qrImageUrl, context) {
        ImageRequest.Builder(context)
            .data(qrImageUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }
    // Pure white quiet-zone frame ensures reliable QR scanning in both Light and Dark Mode
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Color(0xFFDDE5F0)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .widthIn(max = frameSize)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .background(Color.White)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = request,
                contentDescription = "Official Healthy Home Healthcare UPI QR Code",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun FullScreenQrScanDialog(
    companySettings: CompanySettings,
    amountInr: Long?,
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
                    Text(
                        text = companySettings.upiPayeeName.ifBlank { "Healthy Home Healthcare" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = companySettings.upiId,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (amountInr != null && amountInr > 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = s.t("Payable Amount: ₹$amountInr", "देय राशि: ₹$amountInr"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                QrScanWhiteFrame(
                    qrImageUrl = companySettings.upiQrImageUrl,
                    frameSize = 290.dp,
                    onClick = {}
                )
                Text(
                    text = s.t(
                        "Scan with Google Pay, PhonePe, Paytm, BHIM or any UPI app.",
                        "Google Pay, PhonePe, Paytm, BHIM या किसी भी UPI ऐप से स्कैन करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.t("Done", "बंद करें"))
            }
        }
    )
}
