package dev.ankanbera.berafall.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.ankanbera.berafall.core.config.SupportedLanguages
import dev.ankanbera.berafall.ui.BeraFallViewModel
import dev.ankanbera.berafall.ui.screens.ChooseModeScreen
import dev.ankanbera.berafall.ui.screens.HomeScreen
import dev.ankanbera.berafall.ui.screens.PermissionsScreen
import dev.ankanbera.berafall.ui.screens.SettingsScreen
import dev.ankanbera.berafall.ui.screens.WelcomeScreen

object Routes {
    const val WELCOME = "welcome"
    const val PERMISSIONS = "permissions"
    const val CHOOSE_MODE = "choose_mode"
    const val HOME = "home"
    const val SETTINGS = "settings"
}

@Composable
fun BeraFallNavGraph(vm: BeraFallViewModel = viewModel()) {
    val navController = rememberNavController()
    val settings by vm.settings.collectAsState()
    val downloadState by vm.downloadState.collectAsState()
    val readyModes by vm.readyModes.collectAsState()
    val availableBytes by vm.availableBytes.collectAsState()
    val usedBytes by vm.usedModelBytes.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()

    val startDest = if (settings.onboardingCompleted) Routes.HOME else Routes.WELCOME

    NavHost(navController = navController, startDestination = startDest) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                languages = SupportedLanguages.all,
                selectedTag = settings.languageTag,
                onSelectLanguage = vm::selectLanguage,
                onContinue = { navController.navigate(Routes.PERMISSIONS) }
            )
        }
        composable(Routes.PERMISSIONS) {
            PermissionsScreen(
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate(Routes.CHOOSE_MODE) }
            )
        }
        composable(Routes.CHOOSE_MODE) {
            ChooseModeScreen(
                selectedMode = settings.selectedMode,
                readyModes = readyModes,
                downloadState = downloadState,
                availableBytes = availableBytes,
                statusBanner = statusBanner,
                onSelectMode = vm::selectMode,
                onStartDownload = vm::startDownload,
                onPauseDownload = vm::pauseDownload,
                onCancelDownload = vm::cancelDownload,
                onImportSaf = { mode, uri, isMmproj -> vm.importModelFileFromSaf(mode, uri, isMmproj) },
                onLoadModel = vm::loadSelectedMode,
                onDeleteMode = vm::deleteModeModels,
                onBack = { navController.popBackStack() },
                onContinue = {
                    vm.completeOnboarding()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                settings = settings,
                statusBanner = statusBanner,
                onListenClick = vm::triggerListening,
                onPreviewOverlay = vm::triggerOverlayDemo,
                onToggleWakeWord = { enabled -> vm.updateWakeWord(enabled, settings.wakeWord) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                onClearBanner = vm::clearBanner
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                usedModelBytes = usedBytes,
                availableBytes = availableBytes,
                onSelectStt = vm::selectSttEngine,
                onToggleWakeWord = { enabled -> vm.updateWakeWord(enabled, settings.wakeWord) },
                onUpdateWakePhrase = vm::updateWakePhraseOnly,
                onSetBatterySaver = vm::setBatterySaver,
                onAddBlockedPackage = vm::addBlockedPackage,
                onRemoveBlockedPackage = vm::removeBlockedPackage,
                onBack = { navController.popBackStack() },
                onOpenModeManager = { navController.navigate(Routes.CHOOSE_MODE) },
                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) }
            )
        }
    }
}
