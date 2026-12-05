package com.skar.worklog.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.skar.worklog.settings.AppSettings
import com.skar.worklog.ui.edit.EditEntryScreen
import com.skar.worklog.ui.list.EntryListScreen
import com.skar.worklog.ui.settings.SettingsScreen

private object Routes {
    const val LIST = "list"
    const val ENTRY = "entry?id={id}&time={time}"
    const val SETTINGS = "settings"
    fun newEntry(time: Long) = "entry?time=$time"
    fun editEntry(id: Long) = "entry?id=$id"
}

/** Ignores repeated taps that would act on a screen which is already leaving. */
private fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

@Composable
fun WorklogNavHost(settings: AppSettings) {
    val nav = rememberNavController()
    // No screen transitions: Navigation Compose would otherwise cross-fade every screen
    // change over 700 ms, which makes the app feel slow (e.g. after tapping +).
    NavHost(
        navController = nav,
        startDestination = Routes.LIST,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(Routes.LIST) { entry ->
            EntryListScreen(
                viewModel = viewModel(factory = AppViewModels.Factory),
                onAdd = {
                    // The moment of the tap is the timestamp.
                    val now = System.currentTimeMillis()
                    entry.ifResumed { nav.navigate(Routes.newEntry(now)) }
                },
                onOpen = { id -> entry.ifResumed { nav.navigate(Routes.editEntry(id)) } },
                onSettings = { entry.ifResumed { nav.navigate(Routes.SETTINGS) } },
            )
        }
        composable(
            Routes.ENTRY,
            arguments = listOf(
                navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                navArgument("time") { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            EditEntryScreen(
                viewModel = viewModel(factory = AppViewModels.Factory),
                onClose = { entry.ifResumed { nav.popBackStack() } },
            )
        }
        composable(Routes.SETTINGS) { entry ->
            SettingsScreen(
                settings = settings,
                viewModel = viewModel(factory = AppViewModels.Factory),
                onBack = { entry.ifResumed { nav.popBackStack() } },
            )
        }
    }
}
