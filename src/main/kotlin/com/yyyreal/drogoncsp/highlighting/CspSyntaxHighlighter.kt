package com.yyyreal.drogoncsp.highlighting

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.yyyreal.drogoncsp.lang.lexer.CspLexer
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

class CspSyntaxHighlighter : SyntaxHighlighterBase() {

    override fun getHighlightingLexer(): Lexer = CspLexer()

    override fun getTokenHighlights(tokenType: IElementType?): Array<TextAttributesKey> = when (tokenType) {
        CspTokenTypes.INC_START,
        CspTokenTypes.CPP_START,
        CspTokenTypes.VIEW_START,
        CspTokenTypes.LAYOUT_START,
        CspTokenTypes.TAG_END,
        CspTokenTypes.EXPR_START,
        CspTokenTypes.EXPR_END,
        CspTokenTypes.VIEW_DATA_START,
        CspTokenTypes.VIEW_DATA_END -> TAG_DELIMITER_KEYS

        CspTokenTypes.DROGON_STREAM,
        CspTokenTypes.DROGON_VIEW_DATA -> DROGON_SPECIAL_KEYS

        CspTokenTypes.VIEW_REFERENCE -> VIEW_REFERENCE_KEYS
        CspTokenTypes.VIEW_DATA_KEY -> VIEW_DATA_KEY_KEYS

        CspTokenTypes.CPP_PREPROCESSOR -> PREPROCESSOR_KEYS
        CspTokenTypes.CPP_HEADER_NAME -> HEADER_NAME_KEYS
        CspTokenTypes.CPP_KEYWORD -> KEYWORD_KEYS
        CspTokenTypes.CPP_TYPE -> TYPE_KEYS
        CspTokenTypes.CPP_IDENTIFIER -> IDENTIFIER_KEYS
        CspTokenTypes.CPP_NUMBER -> NUMBER_KEYS
        CspTokenTypes.CPP_STRING, CspTokenTypes.CPP_CHAR -> STRING_KEYS
        CspTokenTypes.CPP_LINE_COMMENT -> LINE_COMMENT_KEYS
        CspTokenTypes.CPP_BLOCK_COMMENT -> BLOCK_COMMENT_KEYS
        CspTokenTypes.CPP_OPERATOR -> OPERATOR_KEYS

        CspTokenTypes.LBRACE, CspTokenTypes.RBRACE -> BRACES_KEYS
        CspTokenTypes.LPAREN, CspTokenTypes.RPAREN -> PARENTHESES_KEYS
        CspTokenTypes.LBRACKET, CspTokenTypes.RBRACKET -> BRACKETS_KEYS
        CspTokenTypes.SEMICOLON -> SEMICOLON_KEYS
        CspTokenTypes.COMMA -> COMMA_KEYS
        CspTokenTypes.DOT -> DOT_KEYS

        TokenType.BAD_CHARACTER -> BAD_CHAR_KEYS
        else -> EMPTY_KEYS
    }

    companion object {
        val TAG_DELIMITER: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_TAG_DELIMITER", DefaultLanguageHighlighterColors.TEMPLATE_LANGUAGE_COLOR)
        val DROGON_SPECIAL: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_SPECIAL_VAR", DefaultLanguageHighlighterColors.PREDEFINED_SYMBOL)
        val VIEW_REFERENCE: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_VIEW_REFERENCE", DefaultLanguageHighlighterColors.CLASS_REFERENCE)
        val VIEW_DATA_KEY: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_VIEW_DATA_KEY", DefaultLanguageHighlighterColors.INSTANCE_FIELD)

        val PREPROCESSOR: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_PREPROCESSOR", DefaultLanguageHighlighterColors.METADATA)
        val HEADER_NAME: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_HEADER_NAME", DefaultLanguageHighlighterColors.STRING)
        val KEYWORD: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_KEYWORD", DefaultLanguageHighlighterColors.KEYWORD)
        val TYPE: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_TYPE", DefaultLanguageHighlighterColors.KEYWORD)
        val IDENTIFIER: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER)
        val NUMBER: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_NUMBER", DefaultLanguageHighlighterColors.NUMBER)
        val STRING: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_STRING", DefaultLanguageHighlighterColors.STRING)
        val LINE_COMMENT: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_LINE_COMMENT", DefaultLanguageHighlighterColors.LINE_COMMENT)
        val BLOCK_COMMENT: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_BLOCK_COMMENT", DefaultLanguageHighlighterColors.BLOCK_COMMENT)
        val OPERATOR: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_OPERATOR", DefaultLanguageHighlighterColors.OPERATION_SIGN)
        val BRACES: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_BRACES", DefaultLanguageHighlighterColors.BRACES)
        val PARENTHESES: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_PARENTHESES", DefaultLanguageHighlighterColors.PARENTHESES)
        val BRACKETS: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_BRACKETS", DefaultLanguageHighlighterColors.BRACKETS)
        val SEMICOLON: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_SEMICOLON", DefaultLanguageHighlighterColors.SEMICOLON)
        val COMMA: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_COMMA", DefaultLanguageHighlighterColors.COMMA)
        val DOT: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_DOT", DefaultLanguageHighlighterColors.DOT)
        val BAD_CHARACTER: TextAttributesKey =
            createTextAttributesKey("DROGON_CSP_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER)

        private val TAG_DELIMITER_KEYS = arrayOf(TAG_DELIMITER)
        private val DROGON_SPECIAL_KEYS = arrayOf(DROGON_SPECIAL)
        private val VIEW_REFERENCE_KEYS = arrayOf(VIEW_REFERENCE)
        private val VIEW_DATA_KEY_KEYS = arrayOf(VIEW_DATA_KEY)
        private val PREPROCESSOR_KEYS = arrayOf(PREPROCESSOR)
        private val HEADER_NAME_KEYS = arrayOf(HEADER_NAME)
        private val KEYWORD_KEYS = arrayOf(KEYWORD)
        private val TYPE_KEYS = arrayOf(TYPE)
        private val IDENTIFIER_KEYS = arrayOf(IDENTIFIER)
        private val NUMBER_KEYS = arrayOf(NUMBER)
        private val STRING_KEYS = arrayOf(STRING)
        private val LINE_COMMENT_KEYS = arrayOf(LINE_COMMENT)
        private val BLOCK_COMMENT_KEYS = arrayOf(BLOCK_COMMENT)
        private val OPERATOR_KEYS = arrayOf(OPERATOR)
        private val BRACES_KEYS = arrayOf(BRACES)
        private val PARENTHESES_KEYS = arrayOf(PARENTHESES)
        private val BRACKETS_KEYS = arrayOf(BRACKETS)
        private val SEMICOLON_KEYS = arrayOf(SEMICOLON)
        private val COMMA_KEYS = arrayOf(COMMA)
        private val DOT_KEYS = arrayOf(DOT)
        private val BAD_CHAR_KEYS = arrayOf(BAD_CHARACTER)
        private val EMPTY_KEYS = emptyArray<TextAttributesKey>()
    }
}
