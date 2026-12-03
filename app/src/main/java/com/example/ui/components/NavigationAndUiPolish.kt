package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.appStrings

val AppButtonShape = RoundedCornerShape(14.dp)
val AppLargeButtonShape = RoundedCornerShape(16.dp)
val AppCardShape = RoundedCornerShape(18.dp)
val AppFieldShape = RoundedCornerShape(14.dp)

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Intercepts the Android system back button so the user never exits the app accidentally
 * from any root page. Shows a clean confirmation dialog before finishing the Activity.
 */
@Composable
fun ConfirmExitBackHandler(enabled: Boolean = true) {
    val context = LocalContext.current
    val s = appStrings()
    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = enabled) {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = s.t("Exit Healthy Home Healthcare?", "ऐप से बाहर निकलें?"),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = s.t(
                        "Are you sure you want to close the app?",
                        "क्या आप वाकई हेल्दी होम हेल्थकेयर ऐप बंद करना चाहते हैं?"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        context.findActivity()?.finish()
                    },
                    shape = AppButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_exit_app_button")
                ) {
                    Text(s.t("Exit", "बाहर निकलें"))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitDialog = false },
                    shape = AppButtonShape,
                    modifier = Modifier.testTag("cancel_exit_app_button")
                ) {
                    Text(s.t("Stay", "रुकें"))
                }
            }
        )
    }
}

/**
 * Smooth directional slide + fade transition for tab switching inside dashboards.
 */
fun tabTransitionSpec(initialIndex: Int, targetIndex: Int): ContentTransform {
    val forward = targetIndex >= initialIndex
    return (
        slideInHorizontally(
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> if (forward) fullWidth / 10 else -fullWidth / 10 }
        ) + fadeIn(animationSpec = tween(durationMillis = 220))
    ).togetherWith(
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 12 else fullWidth / 12 }
        ) + fadeOut(animationSpec = tween(durationMillis = 160))
    )
}

/**
 * Smooth crossfade + subtle horizontal glide for top-level screen changes.
 */
fun screenTransitionSpec(): ContentTransform {
    return (
        slideInHorizontally(
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> fullWidth / 12 }
        ) + fadeIn(animationSpec = tween(durationMillis = 240))
    ).togetherWith(
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> -fullWidth / 14 }
        ) + fadeOut(animationSpec = tween(durationMillis = 180))
    )
}

/**
 * Normalizes any Indian/international mobile phone string to plain digits for reliable search matching.
 * Supports partial numbers, 10-digit numbers, or numbers prefixed with +91 / 0.
 */
fun normalizeMobileDigits(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return when {
        digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
        digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
        else -> digits
    }
}

fun matchesMobileQuery(query: String, vararg phoneNumbers: String): Boolean {
    val rawDigits = query.filter(Char::isDigit)
    if (rawDigits.isEmpty()) return false
    val normalizedQuery = normalizeMobileDigits(rawDigits)
    return phoneNumbers.any { phone ->
        val phoneRawDigits = phone.filter(Char::isDigit)
        if (phoneRawDigits.isEmpty()) return@any false
        val normalizedPhone = normalizeMobileDigits(phoneRawDigits)
        phoneRawDigits.contains(rawDigits) ||
            normalizedPhone.contains(rawDigits) ||
            (normalizedQuery.isNotEmpty() && (normalizedPhone.contains(normalizedQuery) || phoneRawDigits.contains(normalizedQuery)))
    }
}
