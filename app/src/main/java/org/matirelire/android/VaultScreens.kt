package org.matirelire.android

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.withStateAtLeast
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.DateFormat
import java.util.Date

/** The gate is never a cosmetic pause screen: only the controller can open it. */
@Composable
fun VaultGate(controller: VaultController, activity: FragmentActivity, content: @Composable () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner,controller) {
        val observer = LifecycleEventObserver { _, event -> when(event) {
            Lifecycle.Event.ON_PAUSE -> controller.onBackground()
            else -> Unit
        } }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Await RESUMED, including after the SAF picker. Controller state survives
    // rotation and suppresses repeated prompts after cancellation/authentication.
    LaunchedEffect(controller.unlockGeneration, controller.unlocked, controller.busy, controller.needsCode, controller.exists, controller.concealed) {
        activity.lifecycle.withStateAtLeast(Lifecycle.State.RESUMED) {
            controller.unlockAutomatically(activity)
        }
    }
    ExportFileHost(controller)
    CsvImportFileHost(controller)
    // Keep registrations alive even when onStop locks and disposes the settings.
    val directoryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) controller.selectDirectory(uri)
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) controller.selectRestore(uri)
    }
    SideEffect {
        controller.pickDirectory = { directoryPicker.launch(null) }
        controller.pickRestore = { restorePicker.launch(arrayOf("*/*")) }
    }
    VaultSessionMask(controller.concealed) {
        controller.feedback?.let { message ->
            if (controller.unlocked || !controller.exists) {
                AlertDialog(onDismissRequest = controller::dismissFeedback,
                    text = { Text(stringResource(message)) },
                    confirmButton = { TextButton(onClick = controller::dismissFeedback) { Text(stringResource(android.R.string.ok)) } })
            }
        }
        if (controller.unlocked) {
            content()
            return@VaultSessionMask
        }
        var code by remember { mutableStateOf("") }
        var confirmation by remember { mutableStateOf("") }
        ClearSecretsOnStop { code = ""; confirmation = "" }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.headlineMedium)
                PrototypeNote()
                if (controller.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                controller.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                when {
                    controller.needsCode -> {
                        Text(stringResource(R.string.vault_extra_required))
                        SecretField(code, { code = it }, R.string.vault_extra_code, !controller.busy)
                        AppButton(onClick = { controller.submitExtraCode(code); code = "" },
                            enabled = !controller.busy && code.isNotBlank()) {
                            Text(stringResource(R.string.vault_continue))
                        }
                    }
                    !controller.exists && controller.restorePending -> {
                        RestorePicker(controller)
                        RestoreForm(controller, activity)
                    }
                    controller.exists -> {
                        Text(stringResource(R.string.vault_locked_description))
                        if (controller.restorePending) Text(stringResource(R.string.vault_restore_unlock_first))
                        else if (controller.directorySelected) Text(stringResource(R.string.vault_directory_unlock_first))
                        AppButton(onClick = { controller.unlock(activity) }, enabled = !controller.busy) {
                            Text(stringResource(R.string.vault_unlock_phone))
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.vault_create_description))
                        Text(stringResource(R.string.vault_optional_code_hint), style = MaterialTheme.typography.bodySmall)
                        SecretField(code, { code = it }, R.string.vault_optional_code, !controller.busy)
                        if (code.isNotEmpty()) SecretField(confirmation, { confirmation = it }, R.string.vault_confirm_code, !controller.busy)
                        val codeMatches = code.isEmpty() || code == confirmation
                        if (!codeMatches && confirmation.isNotEmpty()) Text(stringResource(R.string.vault_mismatch), color = MaterialTheme.colorScheme.error)
                        AppButton(onClick = { controller.create(activity, code); code = ""; confirmation = "" },
                            enabled = !controller.busy && codeMatches) {
                            Text(stringResource(R.string.vault_create))
                        }
                        AppOutlinedButton(onClick = { controller.pickRestore?.invoke() }, enabled = !controller.busy) {
                            Text(stringResource(R.string.vault_restore_pick))
                        }
                    }
                }
            }
        }
    }
}

/** Embedded in the existing settings screen, whose parent owns scrolling. */
@Composable
internal fun VaultSettings(controller: VaultController, activity: FragmentActivity, section: SettingsSection = SettingsSection.BACKUPS) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var showLicenses by remember { mutableStateOf(false) }
    ClearSecretsOnStop { password = ""; confirmation = "" }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider()
        InformationHeader(section.titleRes, when (section) {
            SettingsSection.SECURITY -> listOf(R.string.security_detail)
            SettingsSection.ABOUT -> listOf(R.string.vault_license_notice)
            else -> listOf(R.string.vault_local_directory_hint, R.string.vault_change_password_hint,
                R.string.vault_setup_password_hint, R.string.vault_weekly_hint, R.string.vault_restore_description)
        })
        if (controller.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        controller.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (section == SettingsSection.BACKUPS) {
        AppOutlinedButton(onClick = { controller.pickDirectory?.invoke() }, enabled = !controller.busy) {
            Text(stringResource(if (controller.directorySelected) R.string.vault_change_directory else R.string.vault_choose_directory))
        }
        if (controller.directorySelected) {
            Text(stringResource(R.string.vault_directory_selected), style = MaterialTheme.typography.bodySmall)
            SecretField(password, { password = it }, R.string.vault_backup_password, !controller.busy)
            SecretField(confirmation, { confirmation = it }, R.string.vault_confirm_password, !controller.busy)
            if (confirmation.isNotEmpty() && password != confirmation) Text(stringResource(R.string.vault_mismatch), color = MaterialTheme.colorScheme.error)
            AppButton(onClick = { controller.configureBackup(password); password = ""; confirmation = "" },
                enabled = !controller.busy && password.length >= 16 && password == confirmation) {
                Text(stringResource(R.string.vault_configure_backup))
            }
        }
        val last = if (controller.lastBackupMillis > 0L) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(controller.lastBackupMillis))
            else stringResource(R.string.vault_no_backup)
        Text(stringResource(R.string.vault_last_backup, last))
        AppButton(onClick = controller::backupNow, enabled = controller.backupConfigured && !controller.busy) {
            Text(stringResource(R.string.vault_backup_now))
        }
        HorizontalDivider()
        RestorePicker(controller)
        if (controller.restorePending) RestoreForm(controller, activity)
        HorizontalDivider()
        }
        if (section == SettingsSection.SECURITY) AppOutlinedButton(onClick = controller::lock, enabled = !controller.busy) { Text(stringResource(R.string.vault_lock_now)) }
        if (section == SettingsSection.ABOUT) AppOutlinedButton(onClick = { showLicenses = !showLicenses }) {
            Text(stringResource(R.string.vault_licenses))
        }
        if (showLicenses) {
            val notices = remember(activity) {
                activity.assets.open("licenses.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            Text(notices, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun RestorePicker(controller: VaultController) {
    AppOutlinedButton(onClick = { controller.pickRestore?.invoke() }, enabled = !controller.busy) {
        Text(stringResource(if (controller.restorePending) R.string.vault_restore_change else R.string.vault_restore_pick))
    }
    if (controller.restorePending) Text(stringResource(R.string.vault_restore_selected))
}

@Composable
internal fun RestoreForm(controller: VaultController, activity: FragmentActivity) {
    var password by remember { mutableStateOf("") }
    var extraCode by remember { mutableStateOf("") }
    var codeConfirmation by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    ClearSecretsOnStop { password = ""; extraCode = ""; codeConfirmation = ""; accepted = false }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {

        Text(stringResource(R.string.vault_restore_password_hint))
        SecretField(password, { password = it }, R.string.vault_backup_password, !controller.busy)
        if (!controller.exists) {
            Text(stringResource(R.string.vault_optional_code_hint), style = MaterialTheme.typography.bodySmall)
            SecretField(extraCode, { extraCode = it }, R.string.vault_optional_code, !controller.busy)
            if (extraCode.isNotEmpty()) SecretField(codeConfirmation, { codeConfirmation = it }, R.string.vault_confirm_code, !controller.busy)
        }
        Text(stringResource(R.string.vault_restore_warning), color = MaterialTheme.colorScheme.error)
        Row(Modifier.fillMaxWidth()) {
            Checkbox(checked = accepted, onCheckedChange = { accepted = it }, enabled = !controller.busy)
            Text(stringResource(R.string.vault_restore_accept), modifier = Modifier.weight(1f).padding(top = 12.dp))
        }
        AppButton(onClick = {
            controller.restore(activity, password, extraCode)
            password = ""
            extraCode = ""
            codeConfirmation = ""
            accepted = false
        }, enabled = !controller.busy && accepted && password.isNotEmpty() &&
            (controller.exists || extraCode.isEmpty() || extraCode == codeConfirmation)) {
            Text(stringResource(R.string.vault_restore_execute))
        }
    }
}

@Composable
private fun PrototypeNote() {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
        Text(stringResource(R.string.vault_prototype_note, BuildConfig.VERSION_NAME), modifier = Modifier.padding(12.dp),
            color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun SecretField(value: String, onValueChange: (String) -> Unit, label: Int, enabled: Boolean,
    modifier: Modifier = Modifier) {
    OutlinedTextField(value = value, onValueChange = { onValueChange(it.take(256)) },
        label = { Text(stringResource(label)) }, visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = enabled,
        singleLine = true, shape = AppControlShape, modifier = modifier.fillMaxWidth())
}

/** Input secrets are not retained while the app is in the background. */
@Composable
internal fun ClearSecretsOnStop(clear: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val currentClear by rememberUpdatedState(clear)
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) currentClear() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}
