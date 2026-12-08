package br.renan.renanwake.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.renan.renanwake.history.Stats
import br.renan.renanwake.permissions.Permissions
import br.renan.renanwake.train.TrainActivity
import br.renan.renanwake.ui.components.LogPushupsDialog
import br.renan.renanwake.ui.components.MainTab
import java.time.LocalDate

/** Liga o ViewModel às telas sem estado e aos pedidos de permissão do sistema. */
@Composable
fun AlarmsApp(vm: AlarmsViewModel = viewModel()) {
    val context = LocalContext.current
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val wakes by vm.wakes.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val day by vm.day.collectAsStateWithLifecycle()
    val diagnosticsCount by vm.diagnosticsCount.collectAsStateWithLifecycle()
    val updateMessage by vm.updateMessage.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(MainTab.HOJE) }
    var showLog by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Permissões mudam nos Ajustes: reconfere sempre que o app volta ao primeiro plano.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun permanentlyDenied(permission: String): Boolean {
        val activity = context as? Activity ?: return false
        return !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshPermissions()
        if (!granted && permanentlyDenied(Manifest.permission.CAMERA)) {
            context.startActivity(Permissions.appSettings(context))
        }
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshPermissions()
        if (!granted && Build.VERSION.SDK_INT >= 33 && permanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)) {
            context.startActivity(Permissions.notificationSettings(context))
        }
    }
    val soundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            vm.updateDraft { it.copy(soundUri = uri?.toString()) }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = vm.importBackup(uri)
                Toast.makeText(
                    context,
                    if (ok) "Backup restaurado" else "Arquivo de backup inválido",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val current = editor
    if (current == null && showSettings) {
        LaunchedEffect(Unit) { vm.refreshDiagnosticsCount() }
        BackHandler { showSettings = false }
        SettingsScreen(
            settings = settings,
            diagnosticsCount = diagnosticsCount,
            updateMessage = updateMessage,
            onChange = vm::updateSettings,
            onShareDiagnostics = {
                scope.launch { vm.shareDiagnostics()?.let(context::startActivity) }
            },
            onClearDiagnostics = vm::clearDiagnostics,
            onExportBackup = { scope.launch { context.startActivity(vm.exportBackup()) } },
            onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            onCheckUpdate = vm::checkUpdateNow,
            onBack = { showSettings = false },
        )
    } else if (current == null) {
        BackHandler(enabled = tab != MainTab.HOJE) { tab = MainTab.HOJE }
        MainScaffold(
            tab = tab,
            onTab = { tab = it },
            streak = streak,
            onOpenSettings = { showSettings = true },
        ) {
            when (tab) {
                MainTab.HOJE -> HomeScreen(
                    stats = stats,
                    dailyGoal = settings.dailyGoal,
                    streak = streak,
                    todayWakes = Stats.todayWakes(wakes, day),
                    update = update,
                    onUpdate = vm::installUpdate,
                    onTrain = { context.startActivity(TrainActivity.intent(context)) },
                    onLog = { showLog = true },
                )
                MainTab.PROGRESSO -> ProgressScreen(
                    stats = stats,
                    wakes = wakes,
                    today = day,
                    onDelete = vm::removeWake,
                )
                MainTab.ALARMES -> AlarmListScreen(
                    alarms = alarms,
                    permissions = permissions,
                    update = update,
                    onUpdate = vm::installUpdate,
                    onAdd = vm::newAlarm,
                    onOpen = vm::edit,
                    onToggle = vm::setEnabled,
                    onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(Permissions.notificationSettings(context))
                        }
                    },
                    onOpenExactAlarms = { context.startActivity(Permissions.exactAlarmSettings(context)) },
                    onOpenFullScreen = { context.startActivity(Permissions.fullScreenSettings(context)) },
                )
            }
        }
        if (showLog) {
            LogPushupsDialog(
                onConfirm = { vm.addManual(it); showLog = false },
                onDismiss = { showLog = false },
            )
        }
    } else {
        BackHandler(onBack = vm::closeEditor)
        AlarmEditScreen(
            editor = current,
            soundTitle = soundTitle(context, current.alarm.soundUri),
            onChange = vm::updateDraft,
            onPickSound = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    .putExtra(
                        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                        current.alarm.soundUri?.let(Uri::parse)
                            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    )
                soundLauncher.launch(intent)
            },
            onSave = vm::saveDraft,
            onDelete = vm::deleteDraft,
            onClose = vm::closeEditor,
        )
    }
}

private fun soundTitle(context: Context, uri: String?): String {
    if (uri == null) return "Alarme padrão do sistema"
    return runCatching { RingtoneManager.getRingtone(context, Uri.parse(uri)).getTitle(context) }
        .getOrNull() ?: "Som personalizado"
}
