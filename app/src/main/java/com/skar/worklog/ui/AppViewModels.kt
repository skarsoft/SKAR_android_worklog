package com.skar.worklog.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.skar.worklog.AppContainer
import com.skar.worklog.WorklogApp
import com.skar.worklog.ui.edit.EditEntryViewModel
import com.skar.worklog.ui.list.EntryListViewModel
import com.skar.worklog.ui.settings.SettingsViewModel

object AppViewModels {
    val Factory = viewModelFactory {
        initializer { EntryListViewModel(container().entries) }
        initializer { EditEntryViewModel(createSavedStateHandle(), container()) }
        initializer { SettingsViewModel(container().settings) }
    }

    private fun CreationExtras.container(): AppContainer =
        (this[APPLICATION_KEY] as WorklogApp).container
}
