package com.skar.worklog.ui.edit

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.skar.worklog.R
import com.skar.worklog.settings.Formatters
import com.skar.worklog.ui.common.LocalFormatters
import com.skar.worklog.ui.common.describe
import com.skar.worklog.ui.common.openMap
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntryScreen(viewModel: EditEntryViewModel, onClose: () -> Unit) {
    val state = viewModel.state
    val fmt = LocalFormatters.current
    val context = LocalContext.current
    var picking by remember { mutableStateOf<Picker?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) viewModel.setIncludeLocation(true) else viewModel.onLocationPermissionDenied()
    }
    fun requestLocation() {
        if (viewModel.hasLocationPermission()) {
            viewModel.setIncludeLocation(true)
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    // New entry: keyboard up and, if location is on by default, start finding it right away.
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var autoStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.loaded) {
        if (!state.loaded || !viewModel.isNew || autoStarted) return@LaunchedEffect
        autoStarted = true
        focusRequester.requestFocus()
        keyboard?.show()
        if (state.includeLocation && state.location == null) requestLocation()
    }

    fun close() {
        if (viewModel.isDirty) confirmDiscard = true else viewModel.discard()
    }
    BackHandler(enabled = viewModel.isDirty) { confirmDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = ::close) { Icon(Icons.Default.Close, stringResource(R.string.cancel)) }
                },
                title = { Text(stringResource(if (viewModel.isNew) R.string.new_entry else R.string.edit_entry)) },
                actions = {
                    if (!viewModel.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, stringResource(R.string.delete))
                        }
                    }
                    if (viewModel.isNew) {
                        TextButton(onClick = viewModel::start, enabled = state.loaded) {
                            Text(stringResource(R.string.start))
                        }
                    }
                    TextButton(onClick = viewModel::save, enabled = state.loaded && viewModel.endValid) {
                        Text(stringResource(R.string.save))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // When
            val isTask = state.running || state.endTimestamp != null
            if (isTask) {
                Text(
                    stringResource(R.string.started),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = { picking = Picker.StartTime },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        fmt.time(state.timestamp),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = viewModel::setNow) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.now))
                }
            }
            TextButton(onClick = { picking = Picker.StartDate }) {
                Icon(Icons.Default.DateRange, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(fmt.date(state.timestamp), style = MaterialTheme.typography.titleMedium)
            }

            if (isTask) {
                Spacer(Modifier.height(8.dp))
                TaskEndSection(
                    state = state,
                    endValid = viewModel.endValid,
                    onEndNow = viewModel::endNow,
                    onPickEndTime = { picking = Picker.EndTime },
                    onPickEndDate = { picking = Picker.EndDate },
                    onSetEndNow = viewModel::setEndNow,
                )
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::setNote,
                placeholder = { Text(stringResource(R.string.note_hint)) },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )

            Spacer(Modifier.height(8.dp))
            LocationSection(
                state = state,
                onToggle = { checked -> if (checked) requestLocation() else viewModel.setIncludeLocation(false) },
                onOpenMap = { fix -> openMap(context, fix.latitude, fix.longitude) },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    val pickerMillis = when (picking) {
        Picker.StartDate, Picker.StartTime -> state.timestamp
        Picker.EndDate, Picker.EndTime -> state.endTimestamp
        null -> null
    }
    if (pickerMillis != null && (picking == Picker.StartDate || picking == Picker.EndDate)) {
        val isEnd = picking == Picker.EndDate
        val zone = ZoneId.systemDefault()
        val current = Instant.ofEpochMilli(pickerMillis).atZone(zone).toLocalDate()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        val date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        if (isEnd) viewModel.setEndDate(date) else viewModel.setDate(date)
                    }
                    picking = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
    }

    if (pickerMillis != null && (picking == Picker.StartTime || picking == Picker.EndTime)) {
        val isEnd = picking == Picker.EndTime
        val time = Instant.ofEpochMilli(pickerMillis).atZone(ZoneId.systemDefault())
        val pickerState = rememberTimePickerState(time.hour, time.minute, is24Hour = fmt.is24Hour)
        Dialog(onDismissRequest = { picking = null }) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(if (isEnd) R.string.pick_end_time else R.string.pick_time),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.Start).padding(bottom = 20.dp),
                    )
                    TimePicker(state = pickerState)
                    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { picking = null }) { Text(stringResource(R.string.cancel)) }
                        TextButton(onClick = {
                            if (isEnd) {
                                viewModel.setEndTime(pickerState.hour, pickerState.minute)
                            } else {
                                viewModel.setTime(pickerState.hour, pickerState.minute)
                            }
                            picking = null
                        }) { Text(stringResource(R.string.ok)) }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; viewModel.discard() }) {
                    Text(stringResource(R.string.discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.keep_editing)) }
            },
        )
    }
}

private enum class Picker { StartDate, StartTime, EndDate, EndTime }

/** A running task gets an End now button; an ended task gets its editable end and duration. */
@Composable
private fun TaskEndSection(
    state: EditState,
    endValid: Boolean,
    onEndNow: () -> Unit,
    onPickEndTime: () -> Unit,
    onPickEndDate: () -> Unit,
    onSetEndNow: () -> Unit,
) {
    val fmt = LocalFormatters.current
    val colors = MaterialTheme.colorScheme
    val end = state.endTimestamp
    if (state.running || end == null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PlayArrow, null, Modifier.size(20.dp), tint = colors.primary)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.running),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(onClick = onEndNow, enabled = state.loaded) { Text(stringResource(R.string.end_now)) }
        }
        return
    }
    Text(
        stringResource(R.string.ended),
        style = MaterialTheme.typography.labelLarge,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onPickEndTime,
            shape = RoundedCornerShape(12.dp),
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
        ) {
            Text(
                fmt.time(end),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onSetEndNow) {
            Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.now))
        }
        Spacer(Modifier.weight(1f))
        if (endValid) {
            Text(
                Formatters.duration(end - state.timestamp),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
    TextButton(onClick = onPickEndDate) {
        Icon(Icons.Default.DateRange, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(fmt.date(end), style = MaterialTheme.typography.titleMedium)
    }
    if (!endValid) {
        Text(
            stringResource(R.string.end_before_start),
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun LocationSection(
    state: EditState,
    onToggle: (Boolean) -> Unit,
    onOpenMap: (com.skar.worklog.data.LocationFix) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = state.includeLocation, role = Role.Checkbox, onValueChange = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = state.includeLocation, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.include_location), style = MaterialTheme.typography.bodyLarge)
    }
    val status = state.locationStatus
    val fix = state.location
    Column(Modifier.padding(start = 36.dp)) {
        when {
            state.includeLocation && fix != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, Modifier.size(16.dp), tint = colors.tertiary)
                Spacer(Modifier.width(6.dp))
                Text(fix.describe(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onOpenMap(fix) }) { Text(stringResource(R.string.open_map)) }
            }
            status == LocationStatus.Acquiring -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.location_acquiring),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            status == LocationStatus.Unavailable -> Text(
                stringResource(R.string.location_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            status == LocationStatus.PermissionDenied -> Text(
                stringResource(R.string.location_denied),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
        }
    }
}
