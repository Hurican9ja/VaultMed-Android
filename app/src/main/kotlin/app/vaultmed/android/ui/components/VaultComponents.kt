package app.vaultmed.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.DocFilter
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.FrontendMode
import app.vaultmed.android.data.MonthUploadCount
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.theme.categoryAccentBarColor
import app.vaultmed.android.ui.theme.categoryColors

fun docTypeIcon(type: String): ImageVector = when (type) {
    "lab" -> Icons.Outlined.Biotech
    "prescription" -> Icons.Outlined.Medication
    "discharge" -> Icons.Outlined.LocalHospital
    "scan" -> Icons.Outlined.Visibility
    "bill" -> Icons.AutoMirrored.Outlined.ReceiptLong
    "photo" -> Icons.Outlined.Photo
    else -> Icons.Outlined.Description
}

@Composable
fun VaultSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onVoiceSearch: (() -> Unit)? = null,
) {
    val vm = LocalVaultMedColors.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = "Search reports, meds…",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(VaultIconSize.Row),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Outlined.Clear,
                        contentDescription = "Clear search",
                        modifier = Modifier.size(VaultIconSize.Row),
                    )
                }
            } else if (onVoiceSearch != null) {
                IconButton(onClick = onVoiceSearch) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = "Voice search",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(VaultIconSize.Row),
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(VaultRadius.Control),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = vm.borderStrong,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}

@Composable
fun DocFilterStrip(
    active: DocFilter,
    onSelect: (DocFilter) -> Unit,
) {
    val vm = LocalVaultMedColors.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
        contentPadding = PaddingValues(horizontal = VaultSpace.Xs),
    ) {
        items(DocFilter.entries) { filter ->
            val selected = filter == active
            Surface(
                shape = RoundedCornerShape(VaultRadius.Pill),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(VaultRadius.Pill))
                    .border(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else vm.border,
                        shape = RoundedCornerShape(VaultRadius.Pill),
                    )
                    .clickable { onSelect(filter) },
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = VaultSpace.Lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun FrontendModeSwitcher(
    current: FrontendMode,
    onSelect: (FrontendMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = FrontendMode.entries
    SlidingSegmentedPill(
        options = entries.map { it.label },
        selectedIndex = entries.indexOf(current).coerceAtLeast(0),
        onSelect = { idx -> onSelect(entries[idx]) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentRowCard(
    doc: DocumentDto,
    memberName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val (catFg, catBg) = categoryColors(doc.docType, vm.isDark)
    val accentBar = categoryAccentBarColor(doc.docType, vm.isDark)
    val prettyDate = doc.effectiveDate.takeIf { it.isNotBlank() }?.let { formatPrettyDate(it) }
    val pageCount = doc.files.size

    VaultCard(
        modifier = modifier,
        accentBarColor = accentBar,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = catBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = VaultSpace.Sm, vertical = VaultSpace.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                    ) {
                        Icon(
                            imageVector = docTypeIcon(doc.docType),
                            contentDescription = null,
                            tint = catFg,
                            modifier = Modifier.size(VaultIconSize.Badge),
                        )
                        Text(
                            text = docTypeLabel(doc.docType),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = catFg,
                            maxLines = 1,
                        )
                    }
                }
                if (pageCount > 1) {
                    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = vm.subtle) {
                        Text(
                            text = "$pageCount pages",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = VaultSpace.Sm, vertical = VaultSpace.Xs),
                            maxLines = 1,
                        )
                    }
                }
            }

            if (!prettyDate.isNullOrBlank()) {
                Text(
                    text = prettyDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = doc.displayTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        val metaParts = listOfNotNull(
            memberName.takeIf { it.isNotBlank() },
            doc.doctorName?.takeIf { it.isNotBlank() }?.let { "Dr. ${it.removePrefix("Dr. ").removePrefix("Dr ")}" },
        )
        if (metaParts.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(VaultIconSize.Badge),
                )
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (doc.labValues.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
            ) {
                doc.labValues.take(3).forEach { lab ->
                    val isHigh = lab.flag.equals("high", true)
                    val isLow = lab.flag.equals("low", true)
                    val bg = when {
                        isHigh -> vm.alertBg
                        isLow -> vm.watchBg
                        else -> vm.subtle
                    }
                    val fg = when {
                        isHigh -> vm.alertFg
                        isLow -> vm.watchFg
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = bg) {
                        Text(
                            text = "${lab.test}: ${lab.value}${lab.unit?.let { " $it" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isHigh || isLow) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            modifier = Modifier.padding(horizontal = VaultSpace.Sm, vertical = VaultSpace.Xs),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

enum class StatusKind { NORMAL, WATCH, ALERT }

@Composable
fun StatusPill(
    label: String,
    kind: StatusKind,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val (bg, fg, icon) = when (kind) {
        StatusKind.NORMAL -> Triple(vm.normalBg, vm.normalFg, Icons.Outlined.CheckCircle)
        StatusKind.WATCH -> Triple(vm.watchBg, vm.watchFg, Icons.Outlined.WarningAmber)
        StatusKind.ALERT -> Triple(vm.alertBg, vm.alertFg, Icons.Outlined.ErrorOutline)
    }

    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = bg, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = VaultSpace.Sm, vertical = VaultSpace.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(VaultIconSize.Badge))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun MonthlyUploadsBarChart(
    items: List<MonthUploadCount>,
    modifier: Modifier = Modifier,
) {
    val reduced = prefersReducedMotion(LocalContext.current)
    val primary = MaterialTheme.colorScheme.primary
    val maxCount = (items.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val progress = remember(items) { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(items, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(600, easing = VaultEaseOut))
        }
    }

    if (items.isEmpty()) {
        Text(
            text = "Upload reports to see your monthly timeline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(136.dp),
        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
        verticalAlignment = Alignment.Bottom,
    ) {
        items.forEach { bar ->
            val fraction = (bar.count.toFloat() / maxCount.toFloat()) * progress.value
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = bar.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(VaultSpace.Xs))
                Box(
                    modifier = Modifier
                        .widthIn(min = 24.dp, max = 52.dp)
                        .fillMaxWidth(0.72f)
                        .height((80f * fraction).coerceAtLeast(8f).dp)
                        .clip(RoundedCornerShape(topStart = VaultRadius.Control, topEnd = VaultRadius.Control))
                        .background(
                            Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.72f))),
                        ),
                )
                Spacer(Modifier.height(VaultSpace.Sm))
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun MemberAvatar(
    initials: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    Box(
        modifier = modifier
            .size(VaultIconSize.Tile)
            .clip(RoundedCornerShape(VaultRadius.Control))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else vm.subtle),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
