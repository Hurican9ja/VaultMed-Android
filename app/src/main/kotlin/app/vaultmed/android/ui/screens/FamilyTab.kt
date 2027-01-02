package app.vaultmed.android.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.ui.components.AvatarFanStack
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.VaultCard
import app.vaultmed.android.ui.components.VaultEmptyState
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FamilyTab(
    state: VaultUiState,
    onRefresh: () -> Unit,
    onOpenDoctorCard: (MemberDto) -> Unit,
    onViewMemberDocs: (String) -> Unit,
    onAddMember: () -> Unit,
    onEditMember: (MemberDto) -> Unit,
    onRequestLink: (String) -> Unit = {},
) {
    val vm = LocalVaultMedColors.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val ptrState = rememberPullToRefreshState()
    var refreshingHere by remember { mutableStateOf(false) }
    LaunchedEffect(state.isManualRefreshing) {
        if (!state.isManualRefreshing) refreshingHere = false
    }
    val showSpinner = state.isManualRefreshing && refreshingHere

    PullToRefreshBox(
        isRefreshing = showSpinner,
        onRefresh = {
            refreshingHere = true
            onRefresh()
        },
        state = ptrState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = ptrState,
                isRefreshing = showSpinner,
                containerColor = MaterialTheme.colorScheme.surface,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (topInset - 12.dp).coerceAtLeast(0.dp)),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs)) {
                        Text("Family", style = MaterialTheme.typography.displaySmall)
                        Text(
                            "Health Profiles, Doctor Cards & medicines.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.snapshot.members.size > 1) {
                            Spacer(Modifier.height(VaultSpace.Xs))
                            AvatarFanStack(initialsList = state.snapshot.members.map { it.initials })
                        }
                    }
                    Button(
                        onClick = onAddMember,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(VaultIconSize.Row))
                        Spacer(Modifier.width(VaultSpace.Sm))
                        Text("Add")
                    }
                }
            }

            if (state.snapshot.members.isEmpty()) {
                item {
                    VaultEmptyState(
                        icon = Icons.Outlined.People,
                        title = "No family members yet",
                        subtitle = "Add your first family member to organize reports and medicines.",
                        actionLabel = "Add Member",
                        onActionClick = onAddMember,
                    )
                }
            } else {
                val hasLinkedProfile = state.snapshot.members.any {
                    !it.linkedUserId.isNullOrBlank() && it.linkedUserId == state.snapshot.userId
                }
                items(state.snapshot.members, key = { it.id }) { member ->
                    val docCount = state.snapshot.documents.count { it.memberId == member.id }
                    val medCount = state.activeMedicines.count { it.memberId == member.id }
                    val idx = state.snapshot.members.indexOf(member)

                    StaggeredEntry(index = idx, modifier = Modifier.animateItem()) {
                    VaultCard(onClick = { onViewMemberDocs(member.id) }) {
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
                                    text = member.initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs)) {
                                Text(
                                    text = member.fullName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                                ) {
                                    val linkLabel = when {
                                        !member.linkedUserId.isNullOrBlank() && member.linkedUserId == state.snapshot.userId -> "You"
                                        !member.linkedUserId.isNullOrBlank() -> "Linked"
                                        else -> "Managed"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(VaultRadius.Pill),
                                        color = if (linkLabel == "You") MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                    ) {
                                        Text(
                                            text = linkLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (linkLabel == "You") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = VaultSpace.Sm, vertical = 2.dp),
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = "$docCount reports · $medCount active meds",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(VaultRadius.Control))
                                    .clickable { onEditMember(member) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Edit ${member.fullName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(VaultIconSize.Row),
                                )
                            }
                        }

                        if (member.conditions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                                verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                            ) {
                                member.conditions.take(4).forEach { cond ->
                                    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = vm.subtle) {
                                        Text(
                                            text = cond,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Xs),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                            modifier = Modifier.fillMaxWidth().padding(top = VaultSpace.Xs),
                        ) {
                            Button(
                                onClick = { onOpenDoctorCard(member) },
                                shape = RoundedCornerShape(VaultRadius.Control),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Outlined.MedicalInformation, contentDescription = null, modifier = Modifier.size(VaultIconSize.Row))
                                Spacer(Modifier.width(VaultSpace.Sm))
                                Text("Doctor Card", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onViewMemberDocs(member.id) },
                                shape = RoundedCornerShape(VaultRadius.Control),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Open Files", maxLines = 1)
                            }
                        }
                        if (!hasLinkedProfile && member.linkedUserId.isNullOrBlank()) {
                            val pendingByMe = !member.linkRequestedBy.isNullOrBlank() && member.linkRequestedBy == state.snapshot.userId
                            OutlinedButton(
                                onClick = { onRequestLink(member.id) },
                                enabled = !pendingByMe,
                                shape = RoundedCornerShape(VaultRadius.Control),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(if (pendingByMe) "Link request sent to admin" else "That's me — Request Link")
                            }
                        }
                    }
                    }
                }
            }

            item { Spacer(Modifier.height(VaultSpace.Sm)) }
        }
    }
}
