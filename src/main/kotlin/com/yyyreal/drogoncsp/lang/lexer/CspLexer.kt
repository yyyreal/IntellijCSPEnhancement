package com.yyyreal.drogoncsp.lang.lexer

import com.intellij.lexer.LexerBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType

/**
 * Hand-written state-machine lexer for Drogon C++ Server Pages (.csp).
 *
 * Handles all official Drogon CSP directives and expressions:
 * - `<%inc ... %>` (supports `#include<...>`, `#include "..."`, C++ declarations, comments)
 * - `<%c++ ... %>` (full C++ token stream + Drogon `$$` and `@@`)
 * - `<%view ... %>` (subview directive)
 * - `<%layout ... %>` (layout directive)
 * - `{% ... %}` (inline C++ expression output, including string literals containing quotes)
 * - `[[ ... ]]` and `[[]]` (HttpViewData key lookup & layout content placeholder)
 */
class CspLexer : LexerBase() {

    private var buffer: CharSequence = ""
    private var startOffset: Int = 0
    private var endOffset: Int = 0
    private var tokenStart: Int = 0
    private var tokenEnd: Int = 0
    private var currentState: Int = STATE_HTML
    private var currentToken: IElementType? = null

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        this.buffer = buffer
        this.startOffset = startOffset
        this.endOffset = endOffset
        this.tokenStart = startOffset
        this.tokenEnd = startOffset
        this.currentState = initialState
        this.currentToken = null
        advance()
    }

    override fun getState(): Int = currentState

    override fun getTokenType(): IElementType? = currentToken

    override fun getTokenStart(): Int = tokenStart

    override fun getTokenEnd(): Int = tokenEnd

    override fun getBufferSequence(): CharSequence = buffer

    override fun getBufferEnd(): Int = endOffset

    override fun advance() {
        tokenStart = tokenEnd
        if (tokenStart >= endOffset) {
            currentToken = null
            return
        }

        when (currentState) {
            STATE_HTML -> lexHtml()
            STATE_INC -> lexCppLike(isExpr = false, expectHeader = false, isInc = true)
            STATE_INC_EXPECT_HEADER -> lexCppLike(isExpr = false, expectHeader = true, isInc = true)
            STATE_CPP -> lexCppLike(isExpr = false, expectHeader = false, isInc = false)
            STATE_CPP_EXPECT_HEADER -> lexCppLike(isExpr = false, expectHeader = true, isInc = false)
            STATE_EXPR -> lexCppLike(isExpr = true, expectHeader = false, isInc = false)
            STATE_VIEW, STATE_LAYOUT -> lexViewOrLayout()
            STATE_VIEW_DATA -> lexViewData()
            else -> {
                currentState = STATE_HTML
                lexHtml()
            }
        }
    }

    private fun lexHtml() {
        val start = tokenStart

        // Check if we are directly at a CSP opening delimiter
        if (matchesTagStart(start, "<%inc")) {
            tokenEnd = start + 5
            currentToken = CspTokenTypes.INC_START
            currentState = STATE_INC
            return
        }
        if (matchesAt(start, "<%c++")) {
            tokenEnd = start + 5
            currentToken = CspTokenTypes.CPP_START
            currentState = STATE_CPP
            return
        }
        if (matchesTagStart(start, "<%view")) {
            tokenEnd = start + 6
            currentToken = CspTokenTypes.VIEW_START
            currentState = STATE_VIEW
            return
        }
        if (matchesTagStart(start, "<%layout")) {
            tokenEnd = start + 8
            currentToken = CspTokenTypes.LAYOUT_START
            currentState = STATE_LAYOUT
            return
        }
        if (matchesAt(start, "{%")) {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.EXPR_START
            currentState = STATE_EXPR
            return
        }
        if (matchesAt(start, "[[")) {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.VIEW_DATA_START
            currentState = STATE_VIEW_DATA
            return
        }

        // Scan outer HTML template data until the next CSP opening delimiter
        var pos = start + 1
        while (pos < endOffset) {
            val ch = buffer[pos]
            if (ch == '<' && pos + 1 < endOffset && buffer[pos + 1] == '%') {
                if (matchesTagStart(pos, "<%inc") ||
                    matchesAt(pos, "<%c++") ||
                    matchesTagStart(pos, "<%view") ||
                    matchesTagStart(pos, "<%layout")
                ) {
                    break
                }
            } else if (ch == '{' && pos + 1 < endOffset && buffer[pos + 1] == '%') {
                break
            } else if (ch == '[' && pos + 1 < endOffset && buffer[pos + 1] == '[') {
                break
            }
            pos++
        }

        tokenEnd = pos
        currentToken = CspTokenTypes.HTML_TEMPLATE_DATA
    }

    private fun lexViewOrLayout() {
        val start = tokenStart
        val ch = buffer[start]

        if (matchesAt(start, "%>")) {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.TAG_END
            currentState = STATE_HTML
            return
        }

        if (ch.isWhitespace()) {
            var pos = start + 1
            while (pos < endOffset && buffer[pos].isWhitespace()) {
                pos++
            }
            tokenEnd = pos
            currentToken = TokenType.WHITE_SPACE
            return
        }

        // Scan view/layout reference until whitespace or %>
        var pos = start
        while (pos < endOffset && !buffer[pos].isWhitespace() && !matchesAt(pos, "%>")) {
            pos++
        }
        tokenEnd = pos
        currentToken = CspTokenTypes.VIEW_REFERENCE
    }

    private fun lexViewData() {
        val start = tokenStart
        val ch = buffer[start]

        if (matchesAt(start, "]]")) {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.VIEW_DATA_END
            currentState = STATE_HTML
            return
        }

        // Drogon [[ ... ]] is single-line; recover cleanly on newline if unclosed
        if (ch == '\n' || ch == '\r') {
            var pos = start + 1
            if (ch == '\r' && pos < endOffset && buffer[pos] == '\n') {
                pos++
            }
            tokenEnd = pos
            currentToken = TokenType.WHITE_SPACE
            currentState = STATE_HTML
            return
        }

        if (ch == ' ' || ch == '\t') {
            var pos = start + 1
            while (pos < endOffset && (buffer[pos] == ' ' || buffer[pos] == '\t')) {
                pos++
            }
            tokenEnd = pos
            currentToken = TokenType.WHITE_SPACE
            return
        }

        // Scan key token until whitespace, newline, or ]]
        var pos = start
        while (pos < endOffset) {
            val c = buffer[pos]
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || matchesAt(pos, "]]")) {
                break
            }
            pos++
        }
        tokenEnd = pos
        currentToken = CspTokenTypes.VIEW_DATA_KEY
    }

    private fun lexCppLike(isExpr: Boolean, expectHeader: Boolean, isInc: Boolean) {
        val start = tokenStart
        val ch = buffer[start]
        val closeDelimiter = if (isExpr) "%}" else "%>"
        val baseState = when {
            isExpr -> STATE_EXPR
            isInc -> STATE_INC
            else -> STATE_CPP
        }

        // Closing delimiter
        if (matchesAt(start, closeDelimiter)) {
            tokenEnd = start + 2
            currentToken = if (isExpr) CspTokenTypes.EXPR_END else CspTokenTypes.TAG_END
            currentState = STATE_HTML
            return
        }

        // Whitespace
        if (ch.isWhitespace()) {
            var pos = start
            var sawNewline = false
            while (pos < endOffset && buffer[pos].isWhitespace()) {
                if (buffer[pos] == '\n' || buffer[pos] == '\r') {
                    sawNewline = true
                }
                pos++
            }
            tokenEnd = pos
            currentToken = TokenType.WHITE_SPACE
            if (expectHeader && sawNewline) {
                currentState = baseState
            }
            return
        }

        // Header name immediately after #include (with zero or more horizontal spaces)
        if (expectHeader && (ch == '<' || ch == '"')) {
            val closing = if (ch == '<') '>' else '"'
            var pos = start + 1
            while (pos < endOffset && buffer[pos] != '\n' && buffer[pos] != '\r' && !matchesAt(pos, closeDelimiter)) {
                if (buffer[pos] == closing) {
                    pos++
                    break
                }
                pos++
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_HEADER_NAME
            currentState = baseState
            return
        }

        // Reset expectHeader if something else followed #include
        if (expectHeader) {
            currentState = baseState
        }

        // Drogon special tokens: $$ and @@
        if (ch == '$' && start + 1 < endOffset && buffer[start + 1] == '$') {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.DROGON_STREAM
            return
        }
        if (ch == '@' && start + 1 < endOffset && buffer[start + 1] == '@') {
            tokenEnd = start + 2
            currentToken = CspTokenTypes.DROGON_VIEW_DATA
            return
        }

        // Line comment // ... (stops before newline or closing tag delimiter)
        if (ch == '/' && start + 1 < endOffset && buffer[start + 1] == '/') {
            var pos = start + 2
            while (pos < endOffset && buffer[pos] != '\n' && buffer[pos] != '\r' && !matchesAt(pos, closeDelimiter)) {
                pos++
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_LINE_COMMENT
            return
        }

        // Block comment /* ... */
        if (ch == '/' && start + 1 < endOffset && buffer[start + 1] == '*') {
            var pos = start + 2
            while (pos < endOffset) {
                if (buffer[pos] == '*' && pos + 1 < endOffset && buffer[pos + 1] == '/') {
                    pos += 2
                    break
                }
                pos++
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_BLOCK_COMMENT
            return
        }

        // Preprocessor directive (#include, #define, #ifdef, #pragma, etc.)
        if (ch == '#') {
            var pos = start + 1
            while (pos < endOffset && (buffer[pos] == ' ' || buffer[pos] == '\t')) {
                pos++
            }
            val wordStart = pos
            while (pos < endOffset && isIdentPart(buffer[pos])) {
                pos++
            }
            val directive = buffer.subSequence(wordStart, pos).toString()
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_PREPROCESSOR
            if (directive == "include" && !isExpr) {
                currentState = if (isInc) STATE_INC_EXPECT_HEADER else STATE_CPP_EXPECT_HEADER
            }
            return
        }

        // C++ Raw string literal: R"delim(...)delim", u8R"...", uR"...", UR"...", LR"..."
        val rawEnd = tryScanRawString(start)
        if (rawEnd > start) {
            tokenEnd = rawEnd
            currentToken = CspTokenTypes.CPP_STRING
            return
        }

        // C++ String literal "..." (and prefixed strings u8"...", L"...", u"...", U"...")
        val strPrefixLen = stringPrefixLength(start, '"')
        if (strPrefixLen >= 0) {
            var pos = start + strPrefixLen + 1
            while (pos < endOffset) {
                val c = buffer[pos]
                if (c == '\\' && pos + 1 < endOffset) {
                    pos += 2
                    continue
                }
                if (c == '"') {
                    pos++
                    break
                }
                if (c == '\n' || c == '\r') {
                    break
                }
                pos++
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_STRING
            return
        }

        // C++ Char literal '...'
        val charPrefixLen = stringPrefixLength(start, '\'')
        if (charPrefixLen >= 0) {
            var pos = start + charPrefixLen + 1
            while (pos < endOffset) {
                val c = buffer[pos]
                if (c == '\\' && pos + 1 < endOffset) {
                    pos += 2
                    continue
                }
                if (c == '\'') {
                    pos++
                    break
                }
                if (c == '\n' || c == '\r') {
                    break
                }
                pos++
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_CHAR
            return
        }

        // Number literal
        if (ch.isDigit() || (ch == '.' && start + 1 < endOffset && buffer[start + 1].isDigit())) {
            var pos = start
            if (ch == '0' && pos + 1 < endOffset && (buffer[pos + 1] == 'x' || buffer[pos + 1] == 'X' || buffer[pos + 1] == 'b' || buffer[pos + 1] == 'B')) {
                pos += 2
                while (pos < endOffset && (buffer[pos].isLetterOrDigit() || buffer[pos] == '\'')) {
                    pos++
                }
            } else {
                while (pos < endOffset && (buffer[pos].isDigit() || buffer[pos] == '\'')) {
                    pos++
                }
                if (pos < endOffset && buffer[pos] == '.') {
                    pos++
                    while (pos < endOffset && (buffer[pos].isDigit() || buffer[pos] == '\'')) {
                        pos++
                    }
                }
                if (pos < endOffset && (buffer[pos] == 'e' || buffer[pos] == 'E')) {
                    pos++
                    if (pos < endOffset && (buffer[pos] == '+' || buffer[pos] == '-')) {
                        pos++
                    }
                    while (pos < endOffset && (buffer[pos].isDigit() || buffer[pos] == '\'')) {
                        pos++
                    }
                }
                // Numeric suffixes (u, ul, ull, f, l, etc.)
                while (pos < endOffset && buffer[pos].isLetter()) {
                    pos++
                }
            }
            tokenEnd = pos
            currentToken = CspTokenTypes.CPP_NUMBER
            return
        }

        // Identifier / Keyword / Primitive Type
        if (isIdentStart(ch)) {
            var pos = start + 1
            while (pos < endOffset && isIdentPart(buffer[pos])) {
                pos++
            }
            val word = buffer.subSequence(start, pos).toString()
            tokenEnd = pos
            currentToken = when {
                word in CPP_KEYWORDS -> CspTokenTypes.CPP_KEYWORD
                word in CPP_BUILTIN_TYPES -> CspTokenTypes.CPP_TYPE
                else -> CspTokenTypes.CPP_IDENTIFIER
            }
            return
        }

        // Punctuation & Braces
        when (ch) {
            '{' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.LBRACE; return }
            '}' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.RBRACE; return }
            '(' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.LPAREN; return }
            ')' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.RPAREN; return }
            '[' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.LBRACKET; return }
            ']' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.RBRACKET; return }
            ';' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.SEMICOLON; return }
            ',' -> { tokenEnd = start + 1; currentToken = CspTokenTypes.COMMA; return }
            '.' -> {
                if (matchesAt(start, "...")) {
                    tokenEnd = start + 3
                    currentToken = CspTokenTypes.CPP_OPERATOR
                } else {
                    tokenEnd = start + 1
                    currentToken = CspTokenTypes.DOT
                }
                return
            }
        }

        // Multi-char C++ operators (guard against swallowing closing delimiter %> or %})
        val opLen = matchOperatorLength(start, closeDelimiter)
        tokenEnd = start + opLen
        currentToken = CspTokenTypes.CPP_OPERATOR
    }

    private fun matchOperatorLength(pos: Int, closeDelimiter: String): Int {
        for (len in 3 downTo 2) {
            if (pos + len <= endOffset) {
                val sub = buffer.subSequence(pos, pos + len).toString()
                if (sub == closeDelimiter) continue
                if (len == 3 && sub in THREE_CHAR_OPS) return 3
                if (len == 2 && sub in TWO_CHAR_OPS) {
                    // Do not eat the first char of closeDelimiter if followed immediately by it
                    return 2
                }
            }
        }
        return 1
    }

    private fun tryScanRawString(start: Int): Int {
        val prefixLen = when {
            matchesAt(start, "u8R\"") -> 4
            matchesAt(start, "uR\"") || matchesAt(start, "UR\"") || matchesAt(start, "LR\"") -> 3
            matchesAt(start, "R\"") -> 2
            else -> return -1
        }
        var pos = start + prefixLen
        val delimStart = pos
        while (pos < endOffset && buffer[pos] != '(' && !buffer[pos].isWhitespace() && buffer[pos] != ')' && buffer[pos] != '\\') {
            pos++
        }
        if (pos >= endOffset || buffer[pos] != '(') {
            return -1
        }
        val closing = ")" + buffer.subSequence(delimStart, pos).toString() + "\""
        pos++ // skip '('
        while (pos < endOffset) {
            if (matchesAt(pos, closing)) {
                return pos + closing.length
            }
            pos++
        }
        return endOffset
    }

    private fun stringPrefixLength(start: Int, quote: Char): Int {
        if (buffer[start] == quote) return 0
        if (start + 2 < endOffset && buffer[start] == 'u' && buffer[start + 1] == '8' && buffer[start + 2] == quote) return 2
        if (start + 1 < endOffset && (buffer[start] == 'u' || buffer[start] == 'U' || buffer[start] == 'L') && buffer[start + 1] == quote) return 1
        return -1
    }

    private fun matchesTagStart(pos: Int, tag: String): Boolean {
        if (!matchesAt(pos, tag)) return false
        val after = pos + tag.length
        if (after >= endOffset) return true
        val next = buffer[after]
        return !isIdentPart(next)
    }

    private fun matchesAt(pos: Int, target: String): Boolean {
        val len = target.length
        if (pos + len > endOffset) return false
        for (i in 0 until len) {
            if (buffer[pos + i] != target[i]) return false
        }
        return true
    }

    private fun isIdentStart(c: Char): Boolean = c == '_' || c in 'a'..'z' || c in 'A'..'Z'
    private fun isIdentPart(c: Char): Boolean = isIdentStart(c) || c in '0'..'9'

    companion object {
        const val STATE_HTML = 0
        const val STATE_INC = 1
        const val STATE_INC_EXPECT_HEADER = 2
        const val STATE_CPP = 3
        const val STATE_CPP_EXPECT_HEADER = 4
        const val STATE_EXPR = 5
        const val STATE_VIEW = 6
        const val STATE_LAYOUT = 7
        const val STATE_VIEW_DATA = 8

        private val THREE_CHAR_OPS = setOf("<<=", ">>=", "<=>", "->*")
        private val TWO_CHAR_OPS = setOf(
            "::", "->", "<<", ">>", "<=", ">=", "==", "!=", "&&", "||",
            "++", "--", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", ".*"
        )

        val CPP_KEYWORDS = setOf(
            "alignas", "alignof", "and", "and_eq", "asm", "auto", "bitand", "bitor",
            "break", "case", "catch", "class", "co_await", "co_return", "co_yield",
            "compl", "concept", "const", "consteval", "constexpr", "constinit",
            "const_cast", "continue", "decltype", "default", "delete", "do",
            "dynamic_cast", "else", "enum", "explicit", "export", "extern", "false",
            "final", "for", "friend", "goto", "if", "inline", "mutable", "namespace",
            "new", "noexcept", "not", "not_eq", "nullptr", "operator", "or", "or_eq",
            "override", "private", "protected", "public", "register", "reinterpret_cast",
            "requires", "return", "sizeof", "static", "static_assert", "static_cast",
            "struct", "switch", "template", "this", "thread_local", "throw", "true",
            "try", "typedef", "typeid", "typename", "union", "using", "virtual",
            "volatile", "while", "xor", "xor_eq"
        )

        val CPP_BUILTIN_TYPES = setOf(
            "bool", "char", "char8_t", "char16_t", "char32_t", "double", "float",
            "int", "long", "short", "signed", "unsigned", "void", "wchar_t",
            "size_t", "ssize_t", "ptrdiff_t", "intptr_t", "uintptr_t",
            "int8_t", "int16_t", "int32_t", "int64_t",
            "uint8_t", "uint16_t", "uint32_t", "uint64_t"
        )
    }
}
