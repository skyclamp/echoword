package studio.pocket.echoword.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import studio.pocket.echoword.ui.demo.DemoUiStates
import studio.pocket.echoword.data.importer.DuplicateMode
import studio.pocket.echoword.ui.model.AnswerButtonUiState
import studio.pocket.echoword.ui.model.HomeUiState
import studio.pocket.echoword.ui.model.ImportUiState
import studio.pocket.echoword.ui.model.SettingsUiState
import studio.pocket.echoword.ui.model.StudyCardUiState
import studio.pocket.echoword.ui.model.StudyUiState
import studio.pocket.echoword.ui.model.WordListUiState
import studio.pocket.echoword.ui.model.WordRowUiState
import studio.pocket.echoword.ui.theme.EchoWordTheme

@Composable
fun HomeScreen(
    state: HomeUiState,
    padding: PaddingValues,
    onStartStudy: () -> Unit,
    onImport: () -> Unit,
    onWordList: () -> Unit,
    onSettings: () -> Unit,
) {
    ScreenColumn(padding = padding) {
        Text(
            text = "今天的学习",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard("新卡", state.newDue.toString(), Modifier.weight(1f))
            StatCard("复习", state.reviewDue.toString(), Modifier.weight(1f))
            StatCard("连续", "${state.streakDays} 天", Modifier.weight(1f))
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("下一张", style = MaterialTheme.typography.labelLarge)
                Text(state.nextCardSummary, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "学习中 ${state.learningDue} 张 · 词库 ${state.totalWords} 词",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        PrimaryActionButton("开始学习", onStartStudy)
        Spacer(modifier = Modifier.height(8.dp))
        PrimaryActionButton("导入词库", onImport)
        PrimaryActionButton("查看词表", onWordList)
        PrimaryActionButton("设置", onSettings)
    }
}

@Composable
fun StudyScreen(
    state: StudyUiState,
    padding: PaddingValues,
    onShowAnswer: () -> Unit,
    onRate: (AnswerButtonUiState) -> Unit,
) {
    ScreenColumn(padding = padding) {
        Text(
            text = state.progressText,
            style = MaterialTheme.typography.labelLarge,
        )
        LinearProgressIndicator(
            progress = { 0.11f },
            modifier = Modifier.fillMaxWidth(),
        )
        val card = state.card
        if (card == null) {
            EmptyState(
                title = "今天完成了",
                body = "没有更多到期卡片。",
            )
        } else {
            StudyCard(card = card, answerVisible = state.answerVisible)
            if (state.answerVisible) {
                AnswerButtons(
                    buttons = state.answerButtons,
                    onRate = onRate,
                )
            } else {
                PrimaryActionButton("显示答案", onShowAnswer)
            }
        }
    }
}

@Composable
fun ImportScreen(
    state: ImportUiState,
    padding: PaddingValues,
    duplicateMode: DuplicateMode,
    onDuplicateModeChange: (DuplicateMode) -> Unit,
    onPickPackage: () -> Unit,
) {
    ScreenColumn(padding = padding) {
        Text(
            text = "ZIP 导入预览",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "MVP 接受根目录 words.csv 和 audio/ 下的音频文件。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("重复单词处理", style = MaterialTheme.typography.titleMedium)
        DuplicateModeSelector(
            selected = duplicateMode,
            onSelected = onDuplicateModeChange,
        )
        PrimaryActionButton("选择词库 ZIP", onPickPackage)
        SummaryCard(
            title = state.packageName,
            rows = listOf(
                "导入词条" to state.rowsImported.toString(),
                "生成卡片" to state.cardsCreated.toString(),
                "关联音频" to state.audioFilesLinked.toString(),
            ),
        )
        if (state.issues.isNotEmpty()) {
            Text("需要确认", style = MaterialTheme.typography.titleMedium)
            state.issues.forEach { issue ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = issue,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun DuplicateModeSelector(
    selected: DuplicateMode,
    onSelected: (DuplicateMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DuplicateMode.entries.forEach { mode ->
            OutlinedButton(
                onClick = { onSelected(mode) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (mode == selected) {
                        "✓ ${mode.toDisplayLabel()}"
                    } else {
                        mode.toDisplayLabel()
                    },
                )
            }
        }
    }
}

@Composable
fun WordListScreen(
    state: WordListUiState,
    padding: PaddingValues,
) {
    ScreenColumn(padding = padding) {
        Text(
            text = "词表",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        state.rows.forEachIndexed { index, row ->
            WordRow(row)
            if (index != state.rows.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    padding: PaddingValues,
) {
    ScreenColumn(padding = padding) {
        Text(
            text = "调度设置",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        SummaryCard(
            title = "每日负载",
            rows = listOf(
                "新卡上限" to "${state.newPerDay} 张",
                "复习上限" to "${state.reviewsPerDay} 张",
                "提前学习" to "${state.learnAheadMinutes} 分钟",
                "目标保持率" to "${state.desiredRetentionPercent}%",
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("同词搁置", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "同一个单词的多张卡片当天只展示一张。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(
                checked = state.sameWordBuryEnabled,
                onCheckedChange = null,
                modifier = Modifier.semantics {
                    contentDescription = "同词搁置已开启"
                },
            )
        }
    }
}

@Composable
private fun ScreenColumn(
    padding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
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
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StudyCard(
    card: StudyCardUiState,
    answerVisible: Boolean,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(card.cardKindLabel) },
                )
                if (card.audioAvailable) {
                    AssistChip(
                        onClick = {},
                        label = { Text("有音频") },
                    )
                }
            }
            Text(
                text = card.prompt,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            card.pronunciation?.let {
                Text(it, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = card.example,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (answerVisible) {
                HorizontalDivider()
                Text("答案", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = card.answer,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AnswerButtons(
    buttons: List<AnswerButtonUiState>,
    onRate: (AnswerButtonUiState) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        buttons.forEach { button ->
            OutlinedButton(
                onClick = { onRate(button) },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "${button.label}，${button.intervalLabel} 后再复习"
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(button.label)
                    Text(button.intervalLabel)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    rows: List<Pair<String, String>>,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WordRow(row: WordRowUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(row.word, style = MaterialTheme.typography.titleMedium)
            Text(row.dueLabel, style = MaterialTheme.typography.labelLarge)
        }
        Text(row.meaning, style = MaterialTheme.typography.bodyMedium)
        Text("${row.activeCards} 张卡片", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EmptyState(
    title: String,
    body: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text)
    }
}

private fun DuplicateMode.toDisplayLabel(): String = when (this) {
    DuplicateMode.Skip -> "跳过重复单词"
    DuplicateMode.Update -> "更新重复单词并保留进度"
    DuplicateMode.CreateDuplicate -> "创建重复副本"
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    EchoWordTheme {
        HomeScreen(
            state = DemoUiStates.home,
            padding = PaddingValues(),
            onStartStudy = {},
            onImport = {},
            onWordList = {},
            onSettings = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StudyQuestionPreview() {
    EchoWordTheme {
        StudyScreen(
            state = DemoUiStates.studyQuestion,
            padding = PaddingValues(),
            onShowAnswer = {},
            onRate = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StudyAnswerPreview() {
    EchoWordTheme {
        StudyScreen(
            state = DemoUiStates.studyAnswer,
            padding = PaddingValues(),
            onShowAnswer = {},
            onRate = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ImportSummaryPreview() {
    EchoWordTheme {
        ImportScreen(
            state = DemoUiStates.importSummary,
            padding = PaddingValues(),
            duplicateMode = DuplicateMode.Update,
            onDuplicateModeChange = {},
            onPickPackage = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WordListPreview() {
    EchoWordTheme {
        WordListScreen(
            state = DemoUiStates.wordList,
            padding = PaddingValues(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    EchoWordTheme {
        SettingsScreen(
            state = DemoUiStates.settings,
            padding = PaddingValues(),
        )
    }
}
