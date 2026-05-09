package studio.pocket.echoword.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import studio.pocket.echoword.AppContainer
import studio.pocket.echoword.data.importer.DuplicateMode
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
fun EchoWordApp(container: AppContainer) {
    val navController = rememberNavController()
    val context = LocalContext.current
    var importDuplicateMode by remember { mutableStateOf(DuplicateMode.Update) }
    val viewModel: EchoWordAppViewModel = viewModel(
        factory = EchoWordViewModelFactory(container),
    )
    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.use { input ->
            viewModel.importZipPackage(input.readBytes(), importDuplicateMode)
        }
    }
    val homeState by viewModel.homeState.collectAsState()
    val studyState by viewModel.studyState.collectAsState()
    val importState by viewModel.importState.collectAsState()
    val wordListState by viewModel.wordListState.collectAsState()
    val settingsState by viewModel.settingsState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = EchoWordRoute.Home.route,
    ) {
        composable(EchoWordRoute.Home.route) {
            AppScaffold(title = EchoWordRoute.Home.title) { padding ->
                HomeScreen(
                    state = homeState,
                    padding = padding,
                    onStartStudy = {
                        viewModel.startStudySession()
                        navController.navigateSingleTop(EchoWordRoute.Study)
                    },
                    onImport = { navController.navigateSingleTop(EchoWordRoute.Import) },
                    onWordList = { navController.navigateSingleTop(EchoWordRoute.WordList) },
                    onSettings = { navController.navigateSingleTop(EchoWordRoute.Settings) },
                )
            }
        }
        composable(EchoWordRoute.Study.route) {
            AppScaffold(title = EchoWordRoute.Study.title) { padding ->
                StudyScreen(
                    state = studyState,
                    padding = padding,
                    onShowAnswer = viewModel::showAnswer,
                    onRate = { viewModel.answer(it.rating) },
                )
            }
        }
        composable(EchoWordRoute.Import.route) {
            AppScaffold(title = EchoWordRoute.Import.title) { padding ->
                ImportScreen(
                    state = importState,
                    padding = padding,
                    duplicateMode = importDuplicateMode,
                    onDuplicateModeChange = { importDuplicateMode = it },
                    onPickPackage = {
                        zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                )
            }
        }
        composable(EchoWordRoute.WordList.route) {
            AppScaffold(title = EchoWordRoute.WordList.title) { padding ->
                WordListScreen(
                    state = wordListState,
                    padding = padding,
                )
            }
        }
        composable(EchoWordRoute.Settings.route) {
            AppScaffold(title = EchoWordRoute.Settings.title) { padding ->
                SettingsScreen(
                    state = settingsState,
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
