package app.vaultmed.android.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vaultmed.android.ui.theme.LocalVaultMedColors

/** Locked STYLEBOOK.md Corner Radii (4 tokens only). */
object VaultRadius {
    val Control: Dp = 12.dp
    val Card: Dp = 20.dp
    val Sheet: Dp = 24.dp
    val Pill: Dp = 999.dp
}

/** Locked STYLEBOOK.md 8pt Layout Grid + 4dp/12dp micro-gaps only. */
object VaultSpace {
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 24.dp
}

/** Locked Icon & Tile Scale. */
object VaultIconSize {
    val Badge: Dp = 16.dp
    val Row: Dp = 20.dp
    val Nav: Dp = 24.dp
    val Tile: Dp = 40.dp
    val Avatar: Dp = 48.dp
}

/** Checks Android system Animator Duration Scale for reduced-motion support. */
fun prefersReducedMotion(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

/** Single shared card container — zero duplicate Surface+border+clip blocks. */
@Composable
fun VaultCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    accentBarColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = VaultSpace.Lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val resolvedBorder = borderColor ?: vm.border
    val topRim = vm.cardTopHighlight
    val shape = RoundedCornerShape(VaultRadius.Card)

    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.vaultTactilePress(interactionSource, scaleDown = 0.985f) else Modifier)
            .clip(shape)
            .border(1.dp, resolvedBorder, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Subtle machined OLED top specular rim highlight (dark mode depth)
                    if (vm.isDark) {
                        drawLine(
                            color = topRim,
                            start = Offset(16.dp.toPx(), 0.5.dp.toPx()),
                            end = Offset(size.width - 16.dp.toPx(), 0.5.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    if (accentBarColor != null) {
                        drawRect(
                            color = accentBarColor,
                            topLeft = Offset.Zero,
                            size = Size(4.dp.toPx(), size.height),
                        )
                    }
                }
                .then(
                    if (accentBarColor != null) {
                        Modifier.padding(
                            start = contentPadding + 4.dp,
                            end = contentPadding,
                            top = contentPadding,
                            bottom = contentPadding,
                        )
                    } else {
                        Modifier.padding(contentPadding)
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            content = content,
        )
    }
}

/** Single shared 40dp/48dp rounded icon tile. */
@Composable
fun VaultIconTile(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = VaultIconSize.Tile,
    iconSize: Dp = VaultIconSize.Row,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(VaultRadius.Control))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Consistent uppercase section header with aligned trailing action (no uneven M3 gaps). */
@Composable
fun VaultSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(VaultRadius.Control))
                    .clickable(onClick = onActionClick)
                    .padding(start = VaultSpace.Sm, top = VaultSpace.Xs, bottom = VaultSpace.Xs),
            )
        }
    }
}

/** Consistent empty-state card with tinted 48dp icon tile and optional CTA. */
@Composable
fun VaultEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val vm = LocalVaultMedColors.current
    VaultCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = VaultSpace.Sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
        ) {
            VaultIconTile(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                containerColor = vm.subtle,
                size = VaultIconSize.Avatar,
                iconSize = VaultIconSize.Nav,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(VaultSpace.Xs))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/** Shared destructive confirmation dialog so no single accidental tap deletes records. */
@Composable
fun VaultConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(VaultRadius.Sheet),
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                shape = RoundedCornerShape(VaultRadius.Control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vm.alertFg,
                    contentColor = Color.White,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}
