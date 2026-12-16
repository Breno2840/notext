package com.breno2840.notext

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Lightweight, extension-based syntax coloring for the editor.
 * The source text and editing history remain plain TextFieldValues;
 * highlighting is applied only to the value rendered by BasicTextField.
 */
internal object SyntaxHighlighter {
    private enum class Kind {
        KOTLIN, JAVA, JAVASCRIPT, TYPESCRIPT, PYTHON, JSON, XML, CSS, SQL, SHELL, PLAIN
    }

    private val kotlinKeywords = setOf(
        "as", "as?", "break", "class", "continue", "do", "else", "false", "for",
        "fun", "if", "in", "!in", "interface", "is", "!is", "null", "object",
        "package", "return", "super", "this", "throw", "true", "try", "typealias",
        "typeof", "val", "var", "when", "while", "by", "catch", "constructor",
        "delegate", "dynamic", "field", "file", "finally", "get", "import", "init",
        "param", "property", "receiver", "set", "setparam", "where", "actual",
        "abstract", "annotation", "companion", "const", "crossinline", "data",
        "enum", "expect", "external", "final", "infix", "inline", "inner",
        "internal", "lateinit", "noinline", "open", "operator", "out", "override",
        "private", "protected", "public", "reified", "sealed", "suspend", "tailrec",
        "vararg"
    )
    private val javaKeywords = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
        "class", "const", "continue", "default", "do", "double", "else", "enum",
        "extends", "final", "finally", "float", "for", "goto", "if", "implements",
        "import", "instanceof", "int", "interface", "long", "native", "new",
        "package", "private", "protected", "public", "return", "short", "static",
        "strictfp", "super", "switch", "synchronized", "this", "throw", "throws",
        "transient", "try", "void", "volatile", "while", "true", "false", "null",
        "var", "record", "sealed", "permits", "yield"
    )
    private val jsKeywords = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue",
        "debugger", "default", "delete", "do", "else", "export", "extends", "false",
        "finally", "for", "from", "function", "if", "import", "in", "instanceof",
        "let", "new", "null", "of", "return", "static", "super", "switch", "this",
        "throw", "true", "try", "typeof", "var", "void", "while", "with", "yield"
    )
    private val pythonKeywords = setOf(
        "and", "as", "assert", "async", "await", "break", "class", "continue",
        "def", "del", "elif", "else", "except", "False", "finally", "for", "from",
        "global", "if", "import", "in", "is", "lambda", "None", "nonlocal", "not",
        "or", "pass", "raise", "return", "True", "try", "while", "with", "yield"
    )
    private val sqlKeywords = setOf(
        "add", "all", "alter", "and", "as", "asc", "begin", "between", "by", "case",
        "cast", "check", "column", "commit", "constraint", "create", "cross",
        "current_date", "database", "default", "delete", "desc", "distinct", "drop",
        "else", "end", "except", "exists", "false", "fetch", "foreign", "from",
        "full", "group", "having", "in", "index", "inner", "insert", "into", "is",
        "join", "key", "left", "like", "limit", "not", "null", "offset", "on",
        "or", "order", "outer", "primary", "references", "right", "rollback",
        "select", "set", "table", "then", "true", "union", "unique", "update",
        "using", "values", "when", "where"
    )

    fun languageLabel(fileName: String): String? = when (kind(fileName)) {
        Kind.KOTLIN -> "Kotlin"
        Kind.JAVA -> "Java"
        Kind.JAVASCRIPT -> "JavaScript"
        Kind.TYPESCRIPT -> "TypeScript"
        Kind.PYTHON -> "Python"
        Kind.JSON -> "JSON"
        Kind.XML -> "XML / HTML"
        Kind.CSS -> "CSS"
        Kind.SQL -> "SQL"
        Kind.SHELL -> "Shell"
        Kind.PLAIN -> null
    }

    fun highlight(
        value: TextFieldValue,
        fileName: String,
        colors: ColorScheme
    ): TextFieldValue {
        val source = value.text
        val language = kind(fileName)
        if (language == Kind.PLAIN || source.isEmpty() || source.length > 120_000) return value

        val keywords = when (language) {
            Kind.KOTLIN -> kotlinKeywords
            Kind.JAVA -> javaKeywords
            Kind.JAVASCRIPT, Kind.TYPESCRIPT -> jsKeywords
            Kind.PYTHON -> pythonKeywords
            Kind.SQL -> sqlKeywords
            else -> emptySet()
        }
        val lineComments = when (language) {
            Kind.KOTLIN, Kind.JAVA, Kind.JAVASCRIPT, Kind.TYPESCRIPT -> listOf("//")
            Kind.PYTHON, Kind.SHELL -> listOf("#")
            Kind.SQL -> listOf("--")
            else -> emptyList()
        }
        val supportsBlockComments = language in setOf(
            Kind.KOTLIN, Kind.JAVA, Kind.JAVASCRIPT, Kind.TYPESCRIPT, Kind.CSS, Kind.SQL
        )
        val markupComments = language == Kind.XML
        val builder = AnnotatedString.Builder(source)

        fun paint(start: Int, end: Int, style: SpanStyle) {
            if (start < end) builder.addStyle(style, start, end)
        }

        val keywordStyle = SpanStyle(color = colors.primary)
        val stringStyle = SpanStyle(color = colors.tertiary)
        val commentStyle = SpanStyle(color = colors.onSurfaceVariant)
        val numberStyle = SpanStyle(color = colors.secondary)
        val literalStyle = SpanStyle(color = colors.error)
        val annotationStyle = SpanStyle(color = colors.primary.copy(alpha = 0.78f))

        var index = 0
        while (index < source.length) {
            val current = source[index]

            if (markupComments && source.startsWith("<!--", index)) {
                val end = source.indexOf("-->", index + 4).let {
                    if (it < 0) source.length else it + 3
                }
                paint(index, end, commentStyle)
                index = end
                continue
            }

            val lineMarker = lineComments.firstOrNull { source.startsWith(it, index) }
            if (lineMarker != null) {
                val end = source.indexOf('\n', index).let { if (it < 0) source.length else it }
                paint(index, end, commentStyle)
                index = end
                continue
            }

            if (supportsBlockComments && source.startsWith("/*", index)) {
                val end = source.indexOf("*/", index + 2).let {
                    if (it < 0) source.length else it + 2
                }
                paint(index, end, commentStyle)
                index = end
                continue
            }

            if (current == '"' || current == '\'' || (current == '`' &&
                    language in setOf(Kind.JAVASCRIPT, Kind.TYPESCRIPT))) {
                val quote = current
                val triple = quote == '"' && source.startsWith("\"\"\"", index)
                val delimiterLength = if (triple) 3 else 1
                var end = index + delimiterLength
                while (end < source.length) {
                    if (source[end] == '\\') {
                        end = (end + 2).coerceAtMost(source.length)
                        continue
                    }
                    if (triple && source.startsWith("\"\"\"", end)) {
                        end += 3
                        break
                    }
                    if (!triple && source[end] == quote) {
                        end++
                        break
                    }
                    if (!triple && source[end] == '\n' && quote != '`') break
                    end++
                }
                paint(index, end, stringStyle)
                index = end
                continue
            }

            if (current == '@' && index + 1 < source.length &&
                (source[index + 1].isLetter() || source[index + 1] == '_')) {
                var end = index + 2
                while (end < source.length && (source[end].isLetterOrDigit() ||
                            source[end] == '_' || source[end] == '.')) end++
                paint(index, end, annotationStyle)
                index = end
                continue
            }

            if (current.isDigit()) {
                var end = index + 1
                while (end < source.length && (source[end].isLetterOrDigit() ||
                            source[end] == '_' || source[end] == '.')) end++
                paint(index, end, numberStyle)
                index = end
                continue
            }

            if (current.isLetter() || current == '_') {
                var end = index + 1
                while (end < source.length && (source[end].isLetterOrDigit() ||
                            source[end] == '_' || source[end] == '$')) end++
                val word = source.substring(index, end)
                val style = when {
                    word in keywords -> keywordStyle
                    word in setOf("true", "false", "null", "None", "True", "False") ->
                        literalStyle
                    else -> null
                }
                if (style != null) paint(index, end, style)
                index = end
                continue
            }

            index++
        }

        val annotated = builder.toAnnotatedString()
        return TextFieldValue(
            annotatedString = annotated,
            selection = TextRange(
                value.selection.start.coerceIn(0, source.length),
                value.selection.end.coerceIn(0, source.length)
            ),
            composition = value.composition
        )
    }

    private fun kind(fileName: String): Kind {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "kt", "kts" -> Kind.KOTLIN
            "java" -> Kind.JAVA
            "js", "jsx", "mjs", "cjs" -> Kind.JAVASCRIPT
            "ts", "tsx" -> Kind.TYPESCRIPT
            "py", "pyw" -> Kind.PYTHON
            "json", "jsonc" -> Kind.JSON
            "xml", "html", "htm", "xhtml" -> Kind.XML
            "css", "scss", "less" -> Kind.CSS
            "sql" -> Kind.SQL
            "sh", "bash", "zsh" -> Kind.SHELL
            else -> Kind.PLAIN
        }
    }
}
