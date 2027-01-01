package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.CodeText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SyntaxAnnotation
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxType

private val KOTLIN_KEYWORDS = setOf(
    "class", "object", "interface", "data", "sealed", "enum", "fun", "val", "var",
    "private", "public", "internal", "protected", "override", "suspend", "inline",
    "return", "if", "else", "when", "for", "while", "try", "catch", "finally",
    "throw", "is", "in", "as", "by", "true", "false", "null", "import", "package",
    "this", "super", "launch", "async", "await",
)

private val SHELL_KEYWORDS = setOf(
    "git", "curl", "http", "GET", "POST", "PUT", "PATCH", "DELETE", "HEAD",
    "OPTIONS", "rebase", "commit", "checkout", "switch", "fetch", "pull", "push",
    "stash", "cherry-pick", "reset", "bisect", "log", "status", "diff", "merge",
)

private val TOKEN_REGEX = Regex(
    pattern = """(//[^\n]*|#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|@[A-Za-z_][A-Za-z0-9_]*|\b\d+(?:[._]\d+)*[fFLu]?\b|\b[A-Za-z_][A-Za-z0-9_-]*\b)"""
)

fun highlightCode(raw: String, language: String): AnnotatedString {
    val normalizedLang = language.trim().lowercase()
    val isCommentHash = normalizedLang in setOf("bash", "sh", "shell", "git", "http", "yaml", "toml")
    val keywords = when {
        normalizedLang in setOf("kotlin", "kt", "java") -> KOTLIN_KEYWORDS
        isCommentHash -> SHELL_KEYWORDS
        else -> KOTLIN_KEYWORDS + SHELL_KEYWORDS
    }

    return buildAnnotatedString {
        var cursor = 0
        for (match in TOKEN_REGEX.findAll(raw)) {
            val start = match.range.first
            val end = match.range.last + 1
            if (start > cursor) {
                withStyle(SpanStyle(color = CodeText)) {
                    append(raw.substring(cursor, start))
                }
            }

            val token = match.value
            val style = when {
                token.startsWith("//") -> SpanStyle(color = SyntaxComment)
                token.startsWith("#") && isCommentHash -> SpanStyle(color = SyntaxComment)
                token.startsWith("\"") || token.startsWith("'") -> SpanStyle(color = SyntaxString)
                token.startsWith("@") -> SpanStyle(color = SyntaxAnnotation)
                token.first().isDigit() -> SpanStyle(color = SyntaxNumber)
                token in keywords -> SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.Medium)
                token.first().isUpperCase() && normalizedLang in setOf("kotlin", "kt", "java") -> {
                    SpanStyle(color = SyntaxType)
                }
                else -> SpanStyle(color = CodeText)
            }

            withStyle(style) { append(token) }
            cursor = end
        }
        if (cursor < raw.length) {
            withStyle(SpanStyle(color = CodeText)) {
                append(raw.substring(cursor))
            }
        }
    }
}

fun buildInlineCodeText(
    text: String,
    inlineBg: Color,
    inlineFg: Color,
): AnnotatedString {
    if (!text.contains('`')) return AnnotatedString(text)
    return buildAnnotatedString {
        var inCode = false
        val segments = text.split('`')
        segments.forEachIndexed { index, segment ->
            if (inCode) {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = inlineFg,
                        background = inlineBg,
                    )
                ) {
                    append(" $segment ")
                }
            } else {
                append(segment)
            }
            if (index < segments.lastIndex) {
                inCode = !inCode
            }
        }
    }
}
