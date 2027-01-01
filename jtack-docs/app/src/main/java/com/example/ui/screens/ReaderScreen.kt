package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DocCatalog
import com.example.model.DocBlock
import com.example.model.ReaderFontScale
import com.example.model.UserPrefs
import com.example.ui.components.CalloutCard
import com.example.ui.components.CategoryPill
import com.example.ui.components.ChecklistCard
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.DifficultyDot
import com.example.ui.components.SpecTableCard
import com.example.ui.components.buildInlineCodeText
import com.example.ui.theme.TechDocsThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    docId: String,
    prefs: UserPrefs,
    onBack: () -> Unit,
    onOpenDoc: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onUpdateProgress: (String, Float) -> Unit,
    onChangeFontScale: (ReaderFontScale) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val doc = remember(docId) { DocCatalog.findById(docId) }
    val (prevDoc, nextDoc) = remember(docId) { DocCatalog.neighbors(docId) }
    val extended = TechDocsThemeTokens.extended
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showTocSheet by remember { mutableStateOf(false) }

    val codeCopiedMessage = stringResource(R.string.reader_copied_snackbar)

    val scrollProgress by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) return@derivedStateOf 0f
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            ((lastVisible + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = scrollProgress,
        label = "reader_progress",
    )

    LaunchedEffect(docId, scrollProgress) {
        if (doc != null && scrollProgress > 0.05f) {
            onUpdateProgress(docId, scrollProgress)
        }
    }

    if (doc == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                            )
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.reader_doc_not_found),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.reader_doc_not_found_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onBack) {
                    Text(stringResource(R.string.browse_docs))
                }
            }
        }
        return
    }

    val isBookmarked = doc.id in prefs.bookmarkedIds
    val isCompleted = doc.id in prefs.completedIds
    val fontScale = prefs.readerFontScale.multiplier

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                            )
                        }
                    },
                    title = {
                        Text(
                            text = doc.category.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showTocSheet = true },
                            modifier = Modifier.testTag("reader_toc_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.List,
                                contentDescription = stringResource(R.string.reader_toc),
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextScale = when (prefs.readerFontScale) {
                                    ReaderFontScale.COMPACT -> ReaderFontScale.DEFAULT
                                    ReaderFontScale.DEFAULT -> ReaderFontScale.LARGE
                                    ReaderFontScale.LARGE -> ReaderFontScale.COMPACT
                                }
                                onChangeFontScale(nextScale)
                            },
                            modifier = Modifier.testTag("reader_font_scale_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FormatSize,
                                contentDescription = stringResource(R.string.reader_font_size),
                            )
                        }
                        IconButton(
                            onClick = { onToggleBookmark(doc.id) },
                            modifier = Modifier.testTag("reader_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) {
                                    Icons.Rounded.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = stringResource(
                                    if (isBookmarked) R.string.bookmark_remove else R.string.bookmark_add
                                ),
                                tint = if (isBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${doc.title} — jtack-docs")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${doc.title}\n${doc.summary}\n\nRead in jtack-docs by: Qc Challenger",
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, doc.title))
                            },
                            modifier = Modifier.testTag("reader_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.reader_share),
                            )
                        }
                    },
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = extended.hairline,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("reader_scroll_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item(key = "doc_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryPill(category = doc.category)
                            Text(
                                text = doc.versionTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "•",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.updated_fmt, doc.lastUpdated),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = (30f * fontScale).sp,
                                lineHeight = (36f * fontScale).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )

                        Text(
                            text = doc.summary,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (16f * fontScale).sp,
                                lineHeight = (24.5f * fontScale).sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.read_time_fmt, doc.readTimeMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DifficultyDot(difficulty = doc.difficulty)
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(doc.tags) { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = extended.mutedSurface,
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = extended.hairline)
                    }
                }

                items(doc.sections, key = { it.id }) { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = (21f * fontScale).sp,
                                lineHeight = (27f * fontScale).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        section.blocks.forEach { block ->
                            when (block) {
                                is DocBlock.Paragraph -> Text(
                                    text = buildInlineCodeText(
                                        text = block.text,
                                        inlineBg = extended.inlineCodeBg,
                                        inlineFg = extended.inlineCodeText,
                                    ),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = (15.5f * fontScale).sp,
                                        lineHeight = (24.5f * fontScale).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                )
                                is DocBlock.Code -> CodeBlockCard(
                                    block = block,
                                    showLineNumbers = prefs.showLineNumbers,
                                    fontScale = fontScale,
                                    onCopy = { code ->
                                        clipboard.setText(AnnotatedString(code))
                                        onShowMessage(codeCopiedMessage)
                                    },
                                )
                                is DocBlock.Callout -> CalloutCard(
                                    block = block,
                                    fontScale = fontScale,
                                )
                                is DocBlock.SpecTable -> SpecTableCard(
                                    block = block,
                                    fontScale = fontScale,
                                )
                                is DocBlock.Checklist -> ChecklistCard(
                                    block = block,
                                    fontScale = fontScale,
                                )
                            }
                        }
                    }
                }

                item(key = "completion_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HorizontalDivider(color = extended.hairline)

                        if (isCompleted) {
                            OutlinedButton(
                                onClick = { onToggleCompleted(doc.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reader_complete_button"),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = extended.success,
                                ),
                                border = BorderStroke(1.dp, extended.success),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(stringResource(R.string.reader_completed))
                            }
                        } else {
                            Button(
                                onClick = { onToggleCompleted(doc.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reader_complete_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(stringResource(R.string.reader_mark_read))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (prevDoc != null) {
                                NeighborDocCard(
                                    label = stringResource(R.string.reader_previous),
                                    title = prevDoc.title,
                                    isNext = false,
                                    onClick = { onOpenDoc(prevDoc.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (nextDoc != null) {
                                NeighborDocCard(
                                    label = stringResource(R.string.reader_next),
                                    title = nextDoc.title,
                                    isNext = true,
                                    onClick = { onOpenDoc(nextDoc.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_version),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 8.dp, bottom = 12.dp),
                        )
                    }
                }
            }
        }
    }

    if (showTocSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.reader_on_this_page),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                doc.sections.forEachIndexed { index, section ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                showTocSheet = false
                                scope.launch {
                                    listState.animateScrollToItem(index + 1)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeighborDocCard(
    label: String,
    title: String,
    isNext: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.hairline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = if (isNext) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
