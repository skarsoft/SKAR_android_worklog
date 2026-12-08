package com.skar.worklog.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.skar.worklog.R
import com.skar.worklog.data.Entry
import com.skar.worklog.data.EntryFilter
import com.skar.worklog.data.FtsQuery
import com.skar.worklog.data.localDate
import com.skar.worklog.data.locationFix
import com.skar.worklog.settings.Formatters
import com.skar.worklog.ui.common.LocalFormatters
import com.skar.worklog.ui.common.describe
import com.skar.worklog.ui.common.openMap
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryListScreen(
    viewModel: EntryListViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onSettings: () -> Unit,
) {
    val items = viewModel.items.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val endedText = stringResource(R.string.task_ended)
    val undoText = stringResource(R.string.undo)
    fun endTask(id: Long) {
        viewModel.endTask(id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(endedText, actionLabel = undoText, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) viewModel.reopenTask(id)
        }
    }
    var filtering by rememberSaveable { mutableStateOf(false) }
    var pickRange by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    fun closeFilter() {
        filtering = false
        viewModel.clearFilter()
    }
    BackHandler(enabled = filtering) { closeFilter() }

    // A new filter result should start from the newest match; coming back from another
    // screen with the same filter keeps the scroll position.
    var shownFilter by rememberSaveable { mutableStateOf(filter.toString()) }
    LaunchedEffect(filter) {
        val key = filter.toString()
        if (key != shownFilter) {
            shownFilter = key
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (filtering) {
                FilterTopBar(
                    query = filter.query,
                    onQueryChange = viewModel::setQuery,
                    onClose = ::closeFilter,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    actions = {
                        IconButton(onClick = { filtering = true }) {
                            Icon(Icons.Default.Search, stringResource(R.string.filter))
                        }
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Default.Settings, stringResource(R.string.settings))
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, stringResource(R.string.add_entry))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (filtering) {
                FilterChips(
                    filter = filter,
                    onPickRange = { pickRange = true },
                    onClearRange = { viewModel.setDateRange(null, null) },
                    onWithLocation = viewModel::setWithLocation,
                )
                HorizontalDivider()
            } else if (running.isNotEmpty()) {
                RunningStrip(running, onOpen = onOpen, onEnd = ::endTask)
            }
            Box(Modifier.weight(1f)) {
                val refresh = items.loadState.refresh
                when {
                    refresh is LoadState.Error && items.itemCount == 0 ->
                        Message(stringResource(R.string.load_error), refresh.error.localizedMessage ?: "") {
                            Button(onClick = items::retry) { Text(stringResource(R.string.retry)) }
                        }
                    refresh is LoadState.NotLoading && items.itemCount == 0 ->
                        if (filter.isActive) {
                            Message(stringResource(R.string.no_matches_title), stringResource(R.string.no_matches_body))
                        } else {
                            Message(stringResource(R.string.empty_title), stringResource(R.string.empty_body))
                        }
                    else -> EntryList(
                        items = items,
                        highlight = remember(filter.query) { FtsQuery.tokens(filter.query) },
                        onOpen = onOpen,
                        onEnd = ::endTask,
                        state = listState,
                    )
                }
            }
        }
    }

    if (pickRange) {
        DateRangeDialog(
            initialFrom = filter.from,
            initialTo = filter.to,
            onDismiss = { pickRange = false },
            onConfirm = { from, to ->
                viewModel.setDateRange(from, to)
                pickRange = false
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryList(
    items: LazyPagingItems<ListItem>,
    highlight: List<String>,
    onOpen: (Long) -> Unit,
    onEnd: (Long) -> Unit,
    state: androidx.compose.foundation.lazy.LazyListState,
) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp), // keep the last entry clear of the FAB
    ) {
        // Only loaded items are counted (placeholders are off), and peek() does not trigger
        // loading, so this walk is cheap; reading items[index] inside a row fetches more pages.
        for (index in 0 until items.itemCount) {
            when (val peeked = items.peek(index)) {
                is ListItem.Header -> stickyHeader(key = "d${peeked.date}", contentType = "header") {
                    DayHeader(peeked.date)
                }
                is ListItem.Row -> item(key = peeked.entry.id, contentType = "entry") {
                    val row = items[index] as? ListItem.Row ?: peeked
                    EntryRow(row.entry, highlight, onClick = { onOpen(row.entry.id) }, onEnd = { onEnd(row.entry.id) })
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate) {
    val fmt = LocalFormatters.current
    val today = remember { LocalDate.now() }
    val relative = when {
        !fmt.relativeDates -> null
        date == today -> stringResource(R.string.today)
        date == today.minusDays(1) -> stringResource(R.string.yesterday)
        date == today.plusDays(1) -> stringResource(R.string.tomorrow)
        else -> null
    }
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                relative ?: fmt.date(date),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (relative != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    fmt.date(date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EntryRow(entry: Entry, highlight: List<String>, onClick: () -> Unit, onEnd: () -> Unit) {
    val fmt = LocalFormatters.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            fmt.time(entry.timestamp),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurface,
            modifier = Modifier.widthIn(min = 64.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (entry.note.isBlank()) {
                Text(
                    stringResource(R.string.no_note),
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = colors.onSurfaceVariant,
                )
            } else {
                val highlightColor = colors.tertiaryContainer
                val text = remember(entry.note, highlight, highlightColor) {
                    highlighted(entry.note, highlight, SpanStyle(background = highlightColor, fontWeight = FontWeight.SemiBold))
                }
                Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            if (entry.running) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(14.dp), tint = colors.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.running),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                }
            } else entry.endTimestamp?.let { end ->
                Text(
                    endSummary(entry.timestamp, end, fmt),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            entry.locationFix?.let { fix ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable { openMap(context, fix.latitude, fix.longitude) },
                ) {
                    Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp), tint = colors.tertiary)
                    Spacer(Modifier.width(4.dp))
                    Text(fix.describe(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
        if (entry.running) {
            Spacer(Modifier.width(8.dp))
            EndButton(onEnd)
        }
    }
}

/** "→ 11:40 · 2h 28m", with the end date when the task ended on another day. */
private fun endSummary(start: Long, end: Long, fmt: Formatters): String {
    val zone = ZoneId.systemDefault()
    val otherDay = Instant.ofEpochMilli(start).atZone(zone).toLocalDate() !=
        Instant.ofEpochMilli(end).atZone(zone).toLocalDate()
    val at = if (otherDay) "${fmt.date(end)} ${fmt.time(end)}" else fmt.time(end)
    return if (end >= start) "→ $at · ${Formatters.duration(end - start)}" else "→ $at"
}

@Composable
private fun EndButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        contentPadding = ButtonDefaults.TextButtonContentPadding,
        modifier = Modifier.heightIn(min = 36.dp),
    ) { Text(stringResource(R.string.end)) }
}

/** Open tasks pinned above the list, so End stays one tap away however far they scrolled. */
@Composable
private fun RunningStrip(tasks: List<Entry>, onOpen: (Long) -> Unit, onEnd: (Long) -> Unit) {
    val fmt = LocalFormatters.current
    val colors = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    Surface(color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            for (task in tasks) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(task.id) }
                        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp), tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            task.note.ifBlank { stringResource(R.string.no_note) },
                            style = MaterialTheme.typography.bodyLarge,
                            fontStyle = if (task.note.isBlank()) FontStyle.Italic else null,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val since = if (task.localDate(zone) == today) {
                            fmt.time(task.timestamp)
                        } else {
                            "${fmt.date(task.timestamp)} ${fmt.time(task.timestamp)}"
                        }
                        Text(
                            stringResource(R.string.since, since),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    EndButton { onEnd(task.id) }
                }
            }
        }
    }
}

/** Marks the parts of [text] that the filter words matched (word starts, case-insensitive). */
private fun highlighted(text: String, words: List<String>, style: SpanStyle): AnnotatedString {
    if (words.isEmpty()) return AnnotatedString(text)
    val lower = text.lowercase()
    if (lower.length != text.length) return AnnotatedString(text) // rare case-mapping length change
    return buildAnnotatedString {
        append(text)
        for (word in words) {
            var i = lower.indexOf(word)
            while (i >= 0) {
                if (i == 0 || !lower[i - 1].isLetterOrDigit()) addStyle(style, i, i + word.length)
                i = lower.indexOf(word, i + word.length)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close_filter))
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.filter_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { keyboard?.hide() }),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, stringResource(R.string.clear))
                        }
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        },
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChips(
    filter: EntryFilter,
    onPickRange: () -> Unit,
    onClearRange: () -> Unit,
    onWithLocation: (Boolean) -> Unit,
) {
    val fmt = LocalFormatters.current
    val hasRange = filter.from != null
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = hasRange,
            onClick = onPickRange,
            leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(FilterChipDefaults.IconSize)) },
            label = {
                Text(
                    when {
                        filter.from == null -> stringResource(R.string.date_range)
                        filter.to == null || filter.to == filter.from -> fmt.date(filter.from)
                        else -> "${fmt.date(filter.from)} – ${fmt.date(filter.to)}"
                    },
                )
            },
            trailingIcon = if (hasRange) {
                {
                    Icon(
                        Icons.Default.Close,
                        stringResource(R.string.clear),
                        Modifier.size(FilterChipDefaults.IconSize).clickable(onClick = onClearRange),
                    )
                }
            } else null,
        )
        FilterChip(
            selected = filter.withLocation,
            onClick = { onWithLocation(!filter.withLocation) },
            leadingIcon = { Icon(Icons.Default.LocationOn, null, Modifier.size(FilterChipDefaults.IconSize)) },
            label = { Text(stringResource(R.string.with_location)) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeDialog(
    initialFrom: LocalDate?,
    initialTo: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    // Material date pickers work in UTC-midnight millis.
    fun LocalDate.utcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    fun Long.utcDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialFrom?.utcMillis(),
        initialSelectedEndDateMillis = initialTo?.utcMillis(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null,
                onClick = {
                    val from = state.selectedStartDateMillis!!.utcDate()
                    val to = state.selectedEndDateMillis?.utcDate() ?: from
                    onConfirm(from, to)
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DateRangePicker(state = state, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Message(title: String, body: String, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}
