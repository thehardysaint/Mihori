package eu.kanade.presentation.more.settings.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import mihon.feature.profile.Profile
import mihon.feature.profile.ProfileManager
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

class ProfileSettingsScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current

        var state by remember { mutableStateOf(ProfileManager.state(context)) }
        var dialog by remember { mutableStateOf<Dialog?>(null) }
        var error by remember { mutableStateOf<ProfileManager.FailureReason?>(null) }

        fun reload() {
            state = ProfileManager.state(context)
        }

        fun handle(result: ProfileManager.Result) {
            when (result) {
                ProfileManager.Result.Success -> {
                    error = null
                    reload()
                }
                is ProfileManager.Result.Failure -> error = result.reason
            }
            dialog = null
        }

        Scaffold(
            topBar = {
                AppBar(
                    title = stringResource(KMR.strings.pref_category_profiles),
                    navigateUp = navigator::pop,
                )
            },
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = stringResource(KMR.strings.profile_system_extensions_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                items(state?.profiles.orEmpty(), key = { it.id }) { profile ->
                    ProfileRow(
                        profile = profile,
                        active = state?.activeProfileId == profile.id,
                        canDelete = !profile.isDefault && state?.activeProfileId != profile.id &&
                            (state?.profiles?.size ?: 0) > 1,
                        onSwitch = { dialog = Dialog.Switch(profile) },
                        onRename = { dialog = Dialog.Edit(profile) },
                        onDelete = { dialog = Dialog.Delete(profile) },
                    )
                }
                item {
                    Button(
                        onClick = { dialog = Dialog.Edit(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Text(stringResource(KMR.strings.profile_add))
                    }
                }
                error?.let {
                    item {
                        Text(
                            text = stringResource(it.messageRes()),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        when (val current = dialog) {
            is Dialog.Edit -> EditDialog(
                profile = current.profile,
                onDismiss = { dialog = null },
                onSave = { name, color ->
                    handle(
                        if (current.profile == null) {
                            ProfileManager.create(context, name, color)
                        } else {
                            ProfileManager.rename(context, current.profile.id, name)
                        },
                    )
                },
            )
            is Dialog.Delete -> ConfirmDialog(
                title = stringResource(KMR.strings.profile_delete_title),
                message = stringResource(KMR.strings.profile_delete_message),
                confirm = stringResource(KMR.strings.profile_delete),
                onDismiss = { dialog = null },
                onConfirm = { handle(ProfileManager.delete(context, current.profile.id)) },
            )
            is Dialog.Switch -> ConfirmDialog(
                title = stringResource(KMR.strings.profile_switch_title),
                message = stringResource(KMR.strings.profile_switch_message),
                confirm = stringResource(KMR.strings.profile_switch),
                onDismiss = { dialog = null },
                onConfirm = { handle(ProfileManager.switchTo(context, current.profile.id)) },
            )
            null -> Unit
        }
    }
}

private sealed interface Dialog {
    data class Edit(val profile: Profile?) : Dialog
    data class Delete(val profile: Profile) : Dialog
    data class Switch(val profile: Profile) : Dialog
}

@Composable
private fun ProfileRow(
    profile: Profile,
    active: Boolean,
    canDelete: Boolean,
    onSwitch: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (profile.color == 0) MaterialTheme.colorScheme.primary else Color(profile.color)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = profile.name, style = MaterialTheme.typography.bodyLarge)
            if (active || profile.isDefault) {
                Text(
                    text = if (active) {
                        stringResource(KMR.strings.profile_active)
                    } else {
                        stringResource(KMR.strings.profile_default_badge)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (!active) {
            TextButton(onClick = onSwitch) { Text(stringResource(KMR.strings.profile_switch)) }
        }
        TextButton(onClick = onRename) { Text(stringResource(KMR.strings.profile_rename)) }
        if (canDelete) {
            TextButton(onClick = onDelete) { Text(stringResource(KMR.strings.profile_delete)) }
        }
    }
}

@Composable
private fun EditDialog(
    profile: Profile?,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    var name by remember(profile?.id) { mutableStateOf(profile?.name.orEmpty()) }
    var color by remember(profile?.id) { mutableStateOf(profile?.color ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (profile == null) KMR.strings.profile_add else KMR.strings.profile_rename,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(KMR.strings.profile_name)) },
                    singleLine = true,
                )
                if (profile == null) {
                    Text(
                        text = stringResource(KMR.strings.profile_color),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileColors.forEach { option ->
                            FilterChip(
                                selected = color == option,
                                onClick = { color = option },
                                label = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (option == 0) MaterialTheme.colorScheme.primary else Color(option)),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, color) }) {
                Text(stringResource(KMR.strings.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(KMR.strings.profile_cancel))
            }
        },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(KMR.strings.profile_cancel)) }
        },
    )
}

private fun ProfileManager.FailureReason.messageRes() = when (this) {
    ProfileManager.FailureReason.REGISTRY -> KMR.strings.profile_error_registry
    ProfileManager.FailureReason.EMPTY_NAME -> KMR.strings.profile_error_empty_name
    ProfileManager.FailureReason.DUPLICATE_NAME -> KMR.strings.profile_error_duplicate_name
    ProfileManager.FailureReason.NOT_FOUND -> KMR.strings.profile_error_not_found
    ProfileManager.FailureReason.ACTIVE -> KMR.strings.profile_error_active
    ProfileManager.FailureReason.DEFAULT -> KMR.strings.profile_error_default
    ProfileManager.FailureReason.LAST -> KMR.strings.profile_error_last
}

private val ProfileColors = listOf(
    0,
    0xFF6750A4.toInt(),
    0xFF006A6A.toInt(),
    0xFFB3261E.toInt(),
    0xFF7D5260.toInt(),
    0xFF00639B.toInt(),
)
