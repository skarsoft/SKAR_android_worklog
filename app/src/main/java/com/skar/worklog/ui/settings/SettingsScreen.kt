package com.skar.worklog.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skar.worklog.BuildConfig
import com.skar.worklog.R
import com.skar.worklog.settings.AppLanguage
import com.skar.worklog.settings.AppLocale
import com.skar.worklog.settings.AppSettings
import com.skar.worklog.settings.DatePatterns
import com.skar.worklog.settings.Formatters
import com.skar.worklog.settings.SettingsRepository
import com.skar.worklog.settings.ThemeMode
import com.skar.worklog.settings.TimeFormat
import com.skar.worklog.ui.common.LocalFormatters
import kotlinx.coroutines.launch
import java.time.LocalDate

class SettingsViewModel(private val repo: SettingsRepository) : ViewModel() {
    private fun set(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { repo.block() }
    }

    fun setThemeMode(v: ThemeMode) = set { setThemeMode(v) }
    fun setDynamicColor(v: Boolean) = set { setDynamicColor(v) }
    fun setTimeFormat(v: TimeFormat) = set { setTimeFormat(v) }
    fun setShowSeconds(v: Boolean) = set { setShowSeconds(v) }
    fun setDatePattern(v: String) = set { setDatePattern(v) }
    fun setRelativeDates(v: Boolean) = set { setRelativeDates(v) }
    fun setIncludeLocationByDefault(v: Boolean) = set { setIncludeLocationByDefault(v) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val fmt = LocalFormatters.current
    val locale = LocalConfiguration.current.locales[0]
    val now = remember { System.currentTimeMillis() }
    val today = remember { LocalDate.now() }
    var customDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var language by remember { mutableStateOf(AppLocale.current(context)) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Section(stringResource(R.string.appearance))
            Label(stringResource(R.string.language))
            Segmented(
                options = listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.theme_system),
                    AppLanguage.ENGLISH to stringResource(R.string.language_en),
                    AppLanguage.LITHUANIAN to stringResource(R.string.language_lt),
                ),
                selected = language,
                onSelect = { choice ->
                    if (choice != language) {
                        language = choice
                        context.findActivity()?.let { AppLocale.set(it, choice) }
                    }
                },
            )
            Label(stringResource(R.string.theme))
            Segmented(
                options = listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                    ThemeMode.LIGHT to stringResource(R.string.theme_light),
                    ThemeMode.DARK to stringResource(R.string.theme_dark),
                ),
                selected = settings.themeMode,
                onSelect = viewModel::setThemeMode,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(
                    title = stringResource(R.string.dynamic_color),
                    description = stringResource(R.string.dynamic_color_desc),
                    checked = settings.dynamicColor,
                    onChange = viewModel::setDynamicColor,
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Section(stringResource(R.string.date_and_time))
            Label(stringResource(R.string.time_format) + "  ·  " + fmt.time(now))
            Segmented(
                options = listOf(
                    TimeFormat.SYSTEM to stringResource(R.string.time_system),
                    TimeFormat.H24 to stringResource(R.string.time_24),
                    TimeFormat.H12 to stringResource(R.string.time_12),
                ),
                selected = settings.timeFormat,
                onSelect = viewModel::setTimeFormat,
            )
            SwitchRow(
                title = stringResource(R.string.show_seconds),
                checked = settings.showSeconds,
                onChange = viewModel::setShowSeconds,
            )
            SwitchRow(
                title = stringResource(R.string.relative_dates),
                description = stringResource(R.string.relative_dates_desc),
                checked = settings.relativeDates,
                onChange = viewModel::setRelativeDates,
            )

            Label(stringResource(R.string.date_format))
            val isCustom = settings.datePattern !in DatePatterns.presets
            for (pattern in DatePatterns.presets) {
                RadioRow(
                    title = Formatters.dateFormatter(pattern, locale).format(today),
                    description = if (pattern == DatePatterns.SYSTEM) stringResource(R.string.date_system) else pattern,
                    selected = settings.datePattern == pattern,
                    onClick = { viewModel.setDatePattern(pattern) },
                )
            }
            RadioRow(
                title = stringResource(R.string.date_custom),
                description = if (isCustom) "${settings.datePattern}  ·  ${fmt.date(today)}" else null,
                selected = isCustom,
                onClick = { customDialog = true },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Section(stringResource(R.string.entries))
            SwitchRow(
                title = stringResource(R.string.location_default),
                description = stringResource(R.string.location_default_desc),
                checked = settings.includeLocationByDefault,
                onChange = viewModel::setIncludeLocationByDefault,
            )

            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    if (customDialog) {
        CustomPatternDialog(
            initial = settings.datePattern.takeIf { it != DatePatterns.SYSTEM } ?: DatePatterns.DEFAULT,
            onDismiss = { customDialog = false },
            onConfirm = {
                viewModel.setDatePattern(it)
                customDialog = false
            },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun CustomPatternDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pattern by rememberSaveable { mutableStateOf(initial) }
    val locale = LocalConfiguration.current.locales[0]
    val preview = remember(pattern, locale) { Formatters.tryDateFormatter(pattern, locale)?.format(LocalDate.now()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.date_format)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.custom_pattern_help),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                PatternField(pattern, { pattern = it }, preview)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pattern.trim()) }, enabled = preview != null) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        options.forEachIndexed { i, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) { Text(label) }
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, description: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun RadioRow(title: String, description: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PatternField(pattern: String, onChange: (String) -> Unit, preview: String?) {
    OutlinedTextField(
        value = pattern,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.custom_pattern)) },
        singleLine = true,
        isError = preview == null,
        supportingText = { Text(preview ?: stringResource(R.string.invalid_pattern)) },
    )
}
