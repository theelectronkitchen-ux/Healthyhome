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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.R
import com.example.data.model.CompanySettings
import com.example.data.model.PendingDocumentDraft
import com.example.data.util.DeviceMediaHelper
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.theme.HealthyHomeThemeTokens
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onDarkBackground: Boolean = false
) {
    val containerColor = if (onDarkBackground) {
        Color(0xFF0E4A86).copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val borderColor = if (onDarkBackground) {
        Color(0xFF53AEFF).copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    }
    val contentColor = if (onDarkBackground) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = "Switch language",
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (currentLanguage == AppLanguage.EN) "हिन्दी" else "English",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor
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
    val ext = HealthyHomeThemeTokens.colors
    val (bg, fg) = when (status) {
        "VERIFIED", "PAID", "COMPLETED", "APPROVED", "REGISTERED", "RESOLVED", "CHECKED_OUT", "ACTIVE", "PUBLISHED" ->
            ext.statusVerifiedBg to ext.statusVerifiedFg
        "PENDING", "PENDING_VERIFICATION", "UNPAID", "OPEN", "ARCHIVED", "DRAFT", "INACTIVE" ->
            ext.statusPendingBg to ext.statusPendingFg
        "ADMIN_REVIEW", "UNDER_REVIEW", "CAREGIVER_ASSIGNED", "CONFIRMED", "PARTIALLY_PAID", "RESCHEDULED" ->
            ext.statusReviewBg to ext.statusReviewFg
        "IN_PROGRESS", "DISPATCHED", "CHECKED_IN" ->
            ext.statusActiveBg to ext.statusActiveFg
        "REJECTED", "CANCELLED", "REFUNDED", "SUSPENDED", "DELETED" ->
            ext.statusRejectedBg to ext.statusRejectedFg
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

/**
 * Displays the official Healthy Home Healthcare brand logo preserving original
 * proportions, colors, symbol, typography, and tagline without distortion or cropping.
 */
@Composable
fun BrandLogoBadge(
    size: Dp,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true
) {
    val cornerRadius = (size * 0.22f).coerceAtLeast(8.dp)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color.White,
        border = if (showBorder) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        } else null,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
        modifier = modifier.size(size)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_brand_logo),
            contentDescription = "Healthy Home Healthcare Official Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .padding((size * 0.03f).coerceAtLeast(1.dp))
        )
    }
}

/**
 * Reusable Appearance Preference card supporting Light Mode, Dark Mode,
 * and System Default with immediate reactive switching and local DataStore persistence.
 */
@Composable
fun AppearanceSettingsCard(
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val themeController = LocalThemeController.current
    val activeMode = themeController.currentMode

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("appearance_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Appearance", "थीम और दिखावट"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = s.t(
                            "Switch between Light, Dark, or System Default",
                            "लाइट, डार्क या सिस्टम डिफ़ॉल्ट मोड चुनें"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    Triple(
                        ThemeMode.LIGHT,
                        Icons.Default.LightMode,
                        s.t("Light", "लाइट") to "theme_mode_light"
                    ),
                    Triple(
                        ThemeMode.DARK,
                        Icons.Default.DarkMode,
                        s.t("Dark", "डार्क") to "theme_mode_dark"
                    ),
                    Triple(
                        ThemeMode.SYSTEM,
                        Icons.Default.SettingsBrightness,
                        s.t("System", "सिस्टम") to "theme_mode_system"
                    )
                )

                options.forEach { (mode, icon, labelAndTag) ->
                    val (label, tag) = labelAndTag
                    val selected = activeMode == mode
                    Surface(
                        onClick = { themeController.onSelectMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag(tag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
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
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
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
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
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
fun DropdownWithOtherField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    otherLabel: String,
    modifier: Modifier = Modifier,
    testTag: String = "dropdown_other_field"
) {
    val normalizedOptions = remember(options) {
        if ("Other" in options) options else options + "Other"
    }
    var customMode by remember(options) {
        mutableStateOf(value.isNotBlank() && value !in normalizedOptions)
    }
    val dropdownDisplay = if (customMode || (value.isNotBlank() && value !in normalizedOptions)) {
        "Other"
    } else {
        value.ifBlank { normalizedOptions.first() }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DropdownField(
            label = label,
            selected = dropdownDisplay,
            options = normalizedOptions,
            onSelect = { picked ->
                if (picked == "Other") {
                    customMode = true
                    if (value in normalizedOptions) onValueChange("")
                } else {
                    customMode = false
                    onValueChange(picked)
                }
            },
            testTag = testTag
        )
        if (customMode) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(otherLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTag}_custom_input")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MultiSelectDropdownField(
    label: String,
    selectedItems: Set<String>,
    options: List<String>,
    onSelectionChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "multi_select_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    val summary = remember(selectedItems) {
        when {
            selectedItems.isEmpty() -> ""
            selectedItems.size <= 3 -> selectedItems.joinToString(", ")
            else -> "${selectedItems.take(2).joinToString(", ")} +${selectedItems.size - 2} more"
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = summary,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text("$label (${selectedItems.size})") },
                placeholder = { Text("Select options") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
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
                    val checked = option in selectedItems
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null
                                )
                                Text(
                                    text = option,
                                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        },
                        onClick = {
                            val updated = if (checked) selectedItems - option else selectedItems + option
                            onSelectionChange(updated)
                        }
                    )
                }
            }
        }

        if (selectedItems.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                selectedItems.forEach { item ->
                    InputChip(
                        selected = true,
                        onClick = { onSelectionChange(selectedItems - item) },
                        label = { Text(item, style = MaterialTheme.typography.labelMedium) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $item",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

private val monthLabels = listOf(
    "01 - Jan", "02 - Feb", "03 - Mar", "04 - Apr", "05 - May", "06 - Jun",
    "07 - Jul", "08 - Aug", "09 - Sep", "10 - Oct", "11 - Nov", "12 - Dec"
)

private fun maxDaysInMonth(year: Int, month: Int): Int {
    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.YEAR, year)
    cal.set(java.util.Calendar.MONTH, (month - 1).coerceIn(0, 11))
    cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
    return cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
}

fun calculateAgeFromIsoDate(isoDate: String): Int? {
    val parts = isoDate.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    val today = java.util.Calendar.getInstance()
    var age = today.get(java.util.Calendar.YEAR) - y
    val curMonth = today.get(java.util.Calendar.MONTH) + 1
    val curDay = today.get(java.util.Calendar.DAY_OF_MONTH)
    if (curMonth < m || (curMonth == m && curDay < d)) age -= 1
    return age.coerceIn(0, 120)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateOfBirthDropdownSection(
    label: String,
    isoDate: String,
    onDateChange: (String) -> Unit,
    minYear: Int = 1930,
    maxYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
    modifier: Modifier = Modifier,
    testTag: String = "dob_dropdown_section"
) {
    val s = appStrings()
    val parsedParts = remember(isoDate) {
        val parts = isoDate.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(minYear, maxYear) ?: 1995
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: 5
        val maxD = maxDaysInMonth(y, m)
        val d = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, maxD) ?: 15
        Triple(y, m, d)
    }
    val selectedYear = parsedParts.first
    val selectedMonth = parsedParts.second
    val selectedDay = parsedParts.third

    val years = remember(minYear, maxYear) {
        (maxYear downTo minYear).map { it.toString() }
    }
    val days = remember(selectedYear, selectedMonth) {
        (1..maxDaysInMonth(selectedYear, selectedMonth)).map { "%02d".format(it) }
    }
    val computedAge = remember(isoDate) { calculateAgeFromIsoDate(isoDate) }
    var showCalendarDialog by remember { mutableStateOf(false) }

    fun emitDate(year: Int, month: Int, day: Int) {
        val clampedDay = day.coerceIn(1, maxDaysInMonth(year, month))
        onDateChange(String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, clampedDay))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (computedAge != null) {
                            Text(
                                text = s.t(
                                    "Selected: $isoDate ($computedAge yrs)",
                                    "चयनित: $isoDate ($computedAge वर्ष)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showCalendarDialog = true },
                    modifier = Modifier.testTag("${testTag}_calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Open Calendar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DropdownField(
                    label = s.t("Day", "दिन"),
                    selected = "%02d".format(selectedDay),
                    options = days,
                    onSelect = { dayStr -> emitDate(selectedYear, selectedMonth, dayStr.toIntOrNull() ?: selectedDay) },
                    modifier = Modifier.weight(0.28f),
                    testTag = "${testTag}_day"
                )
                DropdownField(
                    label = s.t("Month", "माह"),
                    selected = monthLabels[(selectedMonth - 1).coerceIn(0, 11)],
                    options = monthLabels,
                    onSelect = { monthLabel ->
                        val monthIdx = monthLabels.indexOf(monthLabel) + 1
                        if (monthIdx in 1..12) emitDate(selectedYear, monthIdx, selectedDay)
                    },
                    modifier = Modifier.weight(0.38f),
                    testTag = "${testTag}_month"
                )
                DropdownField(
                    label = s.t("Year", "वर्ष"),
                    selected = selectedYear.toString(),
                    options = years,
                    onSelect = { yearStr -> emitDate(yearStr.toIntOrNull() ?: selectedYear, selectedMonth, selectedDay) },
                    modifier = Modifier.weight(0.34f),
                    testTag = "${testTag}_year"
                )
            }
        }
    }

    if (showCalendarDialog) {
        val initialMillis = remember(selectedYear, selectedMonth, selectedDay) {
            val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            utc.clear()
            utc.set(selectedYear, selectedMonth - 1, selectedDay)
            utc.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showCalendarDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                            utc.timeInMillis = millis
                            emitDate(
                                utc.get(java.util.Calendar.YEAR),
                                utc.get(java.util.Calendar.MONTH) + 1,
                                utc.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                        }
                        showCalendarDialog = false
                    }
                ) { Text(s.t("Select", "चुनें")) }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarDialog = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDropdownField(
    label: String,
    isoDate: String,
    onDateChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "date_picker_field"
) {
    val s = appStrings()
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = isoDate,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
            trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Pick date") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        val initialMillis = remember(isoDate) {
            val parts = isoDate.split("-")
            val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            utc.clear()
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull() ?: utc.get(java.util.Calendar.YEAR)
                val m = (parts[1].toIntOrNull() ?: 1) - 1
                val d = parts[2].toIntOrNull() ?: 1
                utc.set(y, m.coerceIn(0, 11), d.coerceIn(1, 31))
                utc.timeInMillis
            } else {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                            utc.timeInMillis = millis
                            val formatted = String.format(
                                java.util.Locale.US,
                                "%04d-%02d-%02d",
                                utc.get(java.util.Calendar.YEAR),
                                utc.get(java.util.Calendar.MONTH) + 1,
                                utc.get(java.util.Calendar.DAY_OF_MONTH)
                            )
                            onDateChange(formatted)
                        }
                        showDialog = false
                    }
                ) { Text(s.t("Select", "चुनें")) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BrandLogoBadge(size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.companyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = settings.tagline.ifBlank { s.tagline },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Text(
                text = "${s.hqLabel}: ${settings.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                            context.startActivity(intent)
                        }
                    },
                    shape = AppButtonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_call_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Call support",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = s.t("Call", "कॉल"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.email}"))
                            context.startActivity(intent)
                        }
                    },
                    shape = AppButtonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_email_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Email support",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = s.t("Email", "ईमेल"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val url = settings.website.trim()
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    },
                    shape = AppButtonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_web_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Website",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = s.t("Web", "वेब"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
