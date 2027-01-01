package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CalloutType
import com.example.model.DocBlock
import com.example.model.DocCategory
import com.example.model.DocDifficulty
import com.example.model.TechDoc
import com.example.ui.theme.CodeLineNumber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TechDocsThemeTokens
import kotlinx.coroutines.delay

@Composable
fun CategoryPill(
    category: DocCategory,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    val (bg, fg) = when (category) {
        DocCategory.KOTLIN -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        DocCategory.COMPOSE -> extended.infoContainer to extended.info
        DocCategory.ARCHITECTURE -> extended.successContainer to extended.success
        DocCategory.NETWORKING -> extended.warningContainer to extended.warning
        DocCategory.GIT -> extended.mutedSurface to MaterialTheme.colorScheme.onSurfaceVariant
        DocCategory.ALL -> extended.mutedSurface to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = category.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun DifficultyDot(
    difficulty: DocDifficulty,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    val color = when (difficulty) {
        DocDifficulty.FOUNDATION -> extended.success
        DocDifficulty.INTERMEDIATE -> extended.info
        DocDifficulty.ADVANCED -> extended.warning
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = difficulty.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun DocListCard(
    doc: TechDoc,
    isBookmarked: Boolean,
    isCompleted: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpen)
            .testTag("doc_card_${doc.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.hairline),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    CategoryPill(category = doc.category)
                    Text(
                        text = doc.versionTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_btn_${doc.id}"),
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
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = doc.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.read_time_fmt, doc.readTimeMinutes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DifficultyDot(difficulty = doc.difficulty)
                }

                if (isCompleted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.reader_completed),
                            style = MaterialTheme.typography.labelLarge,
                            color = extended.success,
                        )
                    }
                } else if (progress > 0.04f) {
                    Text(
                        text = stringResource(R.string.progress_fmt, (progress * 100).toInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (!isCompleted && progress > 0.04f) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = extended.mutedSurface,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun CodeBlockCard(
    block: DocBlock.Code,
    showLineNumbers: Boolean,
    fontScale: Float,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    var copied by remember(block.code) { mutableStateOf(false) }
    val highlighted = remember(block.code, block.language) {
        highlightCode(block.code, block.language)
    }
    val lines = remember(block.code) { block.code.lines() }
    val horizontalScroll = rememberScrollState()

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800)
            copied = false
        }
    }

    val copyColor by animateColorAsState(
        targetValue = if (copied) extended.success else extended.info,
        animationSpec = tween(180),
        label = "copy_btn_color",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extended.codeSurface,
        border = BorderStroke(1.dp, extended.codeBorder),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extended.codeHeader)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = CodeLineNumber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = block.caption ?: block.language.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onCopy(block.code)
                            copied = true
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("copy_code_button"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(
                            if (copied) R.string.reader_copied else R.string.reader_copy
                        ),
                        tint = copyColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(
                            if (copied) R.string.reader_copied else R.string.reader_copy
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = copyColor,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScroll)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                if (showLineNumbers) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        lines.forEachIndexed { idx, _ ->
                            Text(
                                text = (idx + 1).toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = (12.5f * fontScale).sp,
                                lineHeight = (19.5f * fontScale).sp,
                                color = CodeLineNumber,
                            )
                        }
                    }
                }

                Text(
                    text = highlighted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (12.5f * fontScale).sp,
                    lineHeight = (19.5f * fontScale).sp,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun CalloutCard(
    block: DocBlock.Callout,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    val (accent, container, icon) = when (block.type) {
        CalloutType.NOTE -> Triple(extended.info, extended.infoContainer, Icons.Rounded.Info)
        CalloutType.TIP -> Triple(extended.success, extended.successContainer, Icons.Outlined.Lightbulb)
        CalloutType.WARNING -> Triple(extended.warning, extended.warningContainer, Icons.Rounded.WarningAmber)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = block.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = (14f * fontScale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildInlineCodeText(
                        text = block.body,
                        inlineBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        inlineFg = accent,
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (13.8f * fontScale).sp,
                        lineHeight = (20.5f * fontScale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
fun SpecTableCard(
    block: DocBlock.SpecTable,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.hairline),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extended.mutedSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = block.keyHeader.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.38f),
                )
                Text(
                    text = block.valueHeader.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.62f),
                )
            }
            block.rows.forEachIndexed { index, (key, value) ->
                if (index > 0) {
                    HorizontalDivider(color = extended.hairline, thickness = 1.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = key,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (12.2f * fontScale).sp,
                        lineHeight = (18f * fontScale).sp,
                        color = extended.inlineCodeText,
                        modifier = Modifier.weight(0.38f),
                    )
                    Text(
                        text = buildInlineCodeText(
                            text = value,
                            inlineBg = extended.inlineCodeBg,
                            inlineFg = extended.inlineCodeText,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (13.4f * fontScale).sp,
                            lineHeight = (19.5f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.62f),
                    )
                }
            }
        }
    }
}

@Composable
fun ChecklistCard(
    block: DocBlock.Checklist,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    val extended = TechDocsThemeTokens.extended
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.hairline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = (14.2f * fontScale).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            block.items.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(extended.successContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = buildInlineCodeText(
                            text = item,
                            inlineBg = extended.inlineCodeBg,
                            inlineFg = extended.inlineCodeText,
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (13.8f * fontScale).sp,
                            lineHeight = (20.5f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
