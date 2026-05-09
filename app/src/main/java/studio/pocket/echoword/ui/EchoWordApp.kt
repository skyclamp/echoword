package studio.pocket.echoword.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import studio.pocket.echoword.ui.demo.DemoUiStates
import studio.pocket.echoword.ui.screens.HomeScreen
import studio.pocket.echoword.ui.screens.ImportScreen
import studio.pocket.echoword.ui.screens.SettingsScreen
import studio.pocket.echoword.ui.screens.StudyScreen
import studio.pocket.echoword.ui.screens.WordListScreen

private enum class EchoWordRoute(
    val route: String,
    val title: String,
) {
    Home("home", "EchoWord"),
    Study("study", "学习"),
    Import("import", "导入词库"),
    WordList("wordList", "词表"),
    Settings("settings", "设置"),
}

@Composable
fun EchoWordApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = EchoWordRoute.Home.route,
    ) {
        composable(EchoWordRoute.Home.route) {
            AppScaffold(title = EchoWordRoute.Home.title) { padding ->
                HomeScreen(
                    state = DemoUiStates.home,
                    padding = padding,
                    onStartStudy = { navController.navigateSingleTop(EchoWordRoute.Study) },
                    onImport = { navController.navigateSingleTop(EchoWordRoute.Import) },
                    onWordList = { navController.navigateSingleTop(EchoWordRoute.WordList) },
                    onSettings = { navController.navigateSingleTop(EchoWordRoute.Settings) },
                )
            }
        }
        composable(EchoWordRoute.Study.route) {
            AppScaffold(title = EchoWordRoute.Study.title) { padding ->
                StudyScreen(
                    state = DemoUiStates.studyAnswer,
                    padding = padding,
                    onShowAnswer = {},
                    onRate = {},
                )
            }
        }
        composable(EchoWordRoute.Import.route) {
            AppScaffold(title = EchoWordRoute.Import.title) { padding ->
                ImportScreen(
                    state = DemoUiStates.importSummary,
                    padding = padding,
                    onPickPackage = {},
                )
            }
        }
        composable(EchoWordRoute.WordList.route) {
            AppScaffold(title = EchoWordRoute.WordList.title) { padding ->
                WordListScreen(
                    state = DemoUiStates.wordList,
                    padding = padding,
                )
            }
        }
        composable(EchoWordRoute.Settings.route) {
            AppScaffold(title = EchoWordRoute.Settings.title) { padding ->
                SettingsScreen(
                    state = DemoUiStates.settings,
                    padding = padding,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(
    title: String,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = title)
                },
            )
        },
        content = content,
    )
}

private fun NavController.navigateSingleTop(route: EchoWordRoute) {
    navigate(route.route) {
        launchSingleTop = true
        restoreState = true
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
    }
}
