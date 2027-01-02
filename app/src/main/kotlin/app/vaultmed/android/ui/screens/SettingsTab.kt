package app.vaultmed.android.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.BuildConfig
import app.vaultmed.android.data.FrontendMode
import app.vaultmed.android.ui.components.FrontendModeSwitcher
import app.vaultmed.android.ui.components.SmoothIconSwap
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.VaultCard
import app.vaultmed.android.ui.components.VaultHaptics
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.components.vaultTactilePress
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsTab(
    state: VaultUiState,
    darkTheme: Boolean,
    biometricsSupported: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleLargeText: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleMedReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onToggleBlockScreenshots: (Boolean) -> Unit,
    onToggleHideWidgetDetails: (Boolean) -> Unit = {},
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectFrontendMode: (FrontendMode) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenMedicines: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenAllowedEmails: () -> Unit,
    onOpenHelp: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
) {
    val vm = LocalVaultMedColors.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onToggleMedReminders(true)
    }

    val lastSyncedText = if (state.snapshot.syncedAtEpochMs > 0L) {
        "Synced " + SimpleDateFormat("d MMM yyyy, h:mm a", Locale.ENGLISH)
            .format(Date(state.snapshot.syncedAtEpochMs))
    } else {
        "Not synced yet"
    }

    val initials = state.snapshot.userLabel
        ?.trim()
        ?.split(Regex("\\s+"))
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.take(1).uppercase() }
        ?.takeIf { it.isNotBlank() }
        ?: "VM"

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        contentPadding = PaddingValues(
            start = VaultSpace.Lg,
            end = VaultSpace.Lg,
            top = topInset + VaultSpace.Lg,
            bottom = bottomInset + 108.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(VaultSpace.Lg),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { Text("Settings", style = MaterialTheme.typography.displaySmall) }

        item {
            VaultCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(VaultIconSize.Avatar)
                            .clip(RoundedCornerShape(VaultRadius.Control))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.snapshot.userLabel?.takeIf { it.isNotBlank() } ?: "Family Account",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = state.snapshot.userEmail.ifBlank { "Signed in" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = lastSyncedText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Spacer(Modifier.height(VaultSpace.Xs))

                Row(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onSyncNow,
                        enabled = !state.isRefreshing,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(VaultIconSize.Row))
                        Spacer(Modifier.width(VaultSpace.Sm))
                        Text(if (state.isRefreshing) "Syncing…" else "Sync Now", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(VaultIconSize.Row))
                        Spacer(Modifier.width(VaultSpace.Sm))
                        Text("Sign Out", maxLines = 1)
                    }
                }
            }
        }

        item {
            StaggeredEntry(index = 1) {
            VaultCard {
                Text("Home Style", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = state.prefs.frontendMode.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FrontendModeSwitcher(
                    current = state.prefs.frontendMode,
                    onSelect = onSelectFrontendMode,
                )
            }
            }
        }

        item {
            StaggeredEntry(index = 2) {
            VaultCard {
                ToggleRow(
                    icon = if (darkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                    title = "Clear Night",
                    subtitle = "High-contrast slate dark mode",
                    checked = darkTheme,
                    onToggle = { onToggleDarkTheme() },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = vm.border)
                    ToggleRow(
                        icon = Icons.Outlined.Palette,
                        title = "Match Wallpaper Colors",
                        subtitle = "Optional Material You palette",
                        checked = state.prefs.dynamicColor,
                        onToggle = onToggleDynamicColor,
                    )
                }
                HorizontalDivider(color = vm.border)
                ToggleRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Larger Text (A+)",
                    subtitle = "15% bigger reading size everywhere",
                    checked = state.prefs.largeText,
                    onToggle = { onToggleLargeText() },
                )
                HorizontalDivider(color = vm.border)
                ToggleRow(
                    icon = if (state.prefs.biometricLockEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                    title = "App Lock",
                    subtitle = if (biometricsSupported) "Fingerprint, face, or PIN on open" else "Set up a phone lock screen first",
                    checked = state.prefs.biometricLockEnabled,
                    enabled = biometricsSupported,
                    onToggle = onToggleBiometricLock,
                )
                HorizontalDivider(color = vm.border)
                ToggleRow(
                    icon = Icons.Outlined.Screenshot,
                    title = "Block Screenshots",
                    subtitle = "Hide records from screenshots & recents",
                    checked = state.prefs.blockScreenshots,
                    onToggle = onToggleBlockScreenshots,
                )
                HorizontalDivider(color = vm.border)
                ToggleRow(
                    icon = if (state.prefs.hideWidgetDetails) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    title = "Private Home Widgets",
                    subtitle = "Hide medicine & visit names on widgets",
                    checked = state.prefs.hideWidgetDetails,
                    onToggle = onToggleHideWidgetDetails,
                )
            }
            }
        }

        item {
            VaultCard {
                ToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Medicine Reminders",
                    subtitle = "8:00 AM · 1:30 PM · 9:00 PM with Taken & Snooze",
                    checked = state.prefs.medRemindersEnabled,
                    onToggle = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleMedReminders(enable)
                        }
                    },
                )
                OutlinedButton(
                    onClick = onSendTestReminder,
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Send Test Reminder")
                }
            }
        }

        item {
            VaultCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                ) {
                    VaultIconTile(
                        icon = Icons.Outlined.SystemUpdate,
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = vm.subtle,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App Updates", style = MaterialTheme.typography.titleMedium)
                        val statusText = state.updateStatusMessage
                            ?: "Current version: v${BuildConfig.VERSION_NAME}"
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.availableUpdate != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                val dl = state.updateDownloadProgress
                if (dl != null) {
                    LinearProgressIndicator(
                        progress = { dl },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(VaultRadius.Pill)),
                    )
                    Text(
                        text = "Downloading… ${(dl * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (state.availableUpdate != null) {
                    Button(
                        onClick = onInstallUpdate,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            if (state.downloadedUpdateFile != null) {
                                "Install v${state.availableUpdate.versionName}"
                            } else {
                                "Download & Install v${state.availableUpdate.versionName}"
                            },
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        enabled = !state.updateChecking,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(if (state.updateChecking) "Checking…" else "Check for Updates")
                    }
                }
            }
        }

        item {
            VaultCard {
                NavActionRow(Icons.Outlined.Medication, "Medicines", "${state.activeMedicines.size} active", onOpenMedicines)
                HorizontalDivider(color = vm.border)
                NavActionRow(Icons.Outlined.DeleteSweep, "Recently Deleted", "Restore or delete reports", onOpenTrash)
                if (state.isAdmin) {
                    HorizontalDivider(color = vm.border)
                    NavActionRow(Icons.Outlined.AdminPanelSettings, "Accounts & Access", "Link Health Profiles, emails & circles", onOpenAllowedEmails)
                }
                HorizontalDivider(color = vm.border)
                NavActionRow(Icons.AutoMirrored.Outlined.HelpOutline, "Simple Guide", "How VaultMed works", onOpenHelp)
            }
        }

        item {
            Text(
                text = "VaultMed Android v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item { Spacer(Modifier.height(VaultSpace.Sm)) }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onToggle: (Boolean) -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            SmoothIconSwap(targetState = icon) { animatedIcon ->
                VaultIconTile(
                    icon = animatedIcon,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = vm.subtle,
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(VaultSpace.Md))
        Switch(
            checked = checked,
            onCheckedChange = {
                VaultHaptics.tick(view)
                onToggle(it)
            },
            enabled = enabled,
        )
    }
}

@Composable
private fun NavActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .vaultTactilePress(interaction, scaleDown = 0.985f)
            .clip(RoundedCornerShape(VaultRadius.Control))
            .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
            .padding(vertical = VaultSpace.Xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            VaultIconTile(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                containerColor = vm.subtle,
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(VaultIconSize.Row),
        )
    }
}
