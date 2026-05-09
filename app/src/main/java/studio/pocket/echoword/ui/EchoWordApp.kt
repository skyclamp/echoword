package studio.pocket.echoword.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import studio.pocket.echoword.ui.theme.EchoWordTheme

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
                PlaceholderScreen(
                    padding = padding,
                    heading = "学习会话",
                    body = "调度核心接入后，这里会显示单词卡、答案和四个评分按钮。",
                )
            }
        }
        composable(EchoWordRoute.Import.route) {
            AppScaffold(title = EchoWordRoute.Import.title) { padding ->
                PlaceholderScreen(
                    padding = padding,
                    heading = "导入 ZIP 词库",
                    body = "后续会支持包含 words.csv 和 audio/ 的词库包。",
                )
            }
        }
        composable(EchoWordRoute.WordList.route) {
            AppScaffold(title = EchoWordRoute.WordList.title) { padding ->
                PlaceholderScreen(
                    padding = padding,
                    heading = "只读词表",
                    body = "导入或样例加载后，这里会展示已收录的单词。",
                )
            }
        }
        composable(EchoWordRoute.Settings.route) {
            AppScaffold(title = EchoWordRoute.Settings.title) { padding ->
                PlaceholderScreen(
                    padding = padding,
                    heading = "学习设置",
                    body = "后续可调整每日新卡、复习上限、目标保持率和同词搁置。",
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

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    onStartStudy: () -> Unit,
    onImport: () -> Unit,
    onWordList: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "今天的学习",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                label = "新卡",
                value = "0",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "复习",
                value = "0",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "连续",
                value = "0 天",
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = onStartStudy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "开始学习")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "导入词库")
        }
        Button(
            onClick = onWordList,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "查看词表")
        }
        Button(
            onClick = onSettings,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "设置")
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(
    padding: PaddingValues,
    heading: String,
    body: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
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

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    EchoWordTheme {
        HomeScreen(
            padding = PaddingValues(),
            onStartStudy = {},
            onImport = {},
            onWordList = {},
            onSettings = {},
        )
    }
}
