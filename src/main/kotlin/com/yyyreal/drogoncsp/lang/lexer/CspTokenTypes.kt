package com.yyyreal.drogoncsp.lang.lexer

import com.intellij.psi.TokenType
import com.intellij.psi.templateLanguages.TemplateDataElementType
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.OuterLanguageElementType
import com.intellij.psi.tree.TokenSet
import com.yyyreal.drogoncsp.lang.CspLanguage

class CspTokenType(debugName: String) : IElementType(debugName, CspLanguage) {
    override fun toString(): String = "CspTokenType.${super.toString()}"
}

class CspElementType(debugName: String) : IElementType(debugName, CspLanguage)

object CspTokenTypes {
    @JvmField
    val FILE = IFileElementType("DROGON_CSP_FILE", CspLanguage)

    // Template data & outer language glue
    @JvmField
    val HTML_TEMPLATE_DATA: IElementType = CspTokenType("HTML_TEMPLATE_DATA")

    @JvmField
    val OUTER_CSP_ELEMENT: IElementType = OuterLanguageElementType("OUTER_CSP_ELEMENT", CspLanguage)

    @JvmField
    val TEMPLATE_DATA_ELEMENT_TYPE = TemplateDataElementType(
        "CSP_TEMPLATE_DATA",
        CspLanguage,
        HTML_TEMPLATE_DATA,
        OUTER_CSP_ELEMENT
    )

    // CSP tag delimiters
    @JvmField val INC_START: IElementType = CspTokenType("INC_START")          // <%inc
    @JvmField val CPP_START: IElementType = CspTokenType("CPP_START")          // <%c++
    @JvmField val VIEW_START: IElementType = CspTokenType("VIEW_START")        // <%view
    @JvmField val LAYOUT_START: IElementType = CspTokenType("LAYOUT_START")    // <%layout
    @JvmField val TAG_END: IElementType = CspTokenType("TAG_END")              // %>

    @JvmField val EXPR_START: IElementType = CspTokenType("EXPR_START")        // {%
    @JvmField val EXPR_END: IElementType = CspTokenType("EXPR_END")            // %}

    @JvmField val VIEW_DATA_START: IElementType = CspTokenType("VIEW_DATA_START") // [[
    @JvmField val VIEW_DATA_END: IElementType = CspTokenType("VIEW_DATA_END")     // ]]

    // Drogon special tokens
    @JvmField val DROGON_STREAM: IElementType = CspTokenType("DROGON_STREAM")         // $$
    @JvmField val DROGON_VIEW_DATA: IElementType = CspTokenType("DROGON_VIEW_DATA")   // @@
    @JvmField val VIEW_REFERENCE: IElementType = CspTokenType("VIEW_REFERENCE")       // subview / layout target
    @JvmField val VIEW_DATA_KEY: IElementType = CspTokenType("VIEW_DATA_KEY")         // key inside [[ key ]]

    // Embedded C++ tokens
    @JvmField val CPP_PREPROCESSOR: IElementType = CspTokenType("CPP_PREPROCESSOR")
    @JvmField val CPP_HEADER_NAME: IElementType = CspTokenType("CPP_HEADER_NAME")
    @JvmField val CPP_KEYWORD: IElementType = CspTokenType("CPP_KEYWORD")
    @JvmField val CPP_TYPE: IElementType = CspTokenType("CPP_TYPE")
    @JvmField val CPP_IDENTIFIER: IElementType = CspTokenType("CPP_IDENTIFIER")
    @JvmField val CPP_NUMBER: IElementType = CspTokenType("CPP_NUMBER")
    @JvmField val CPP_STRING: IElementType = CspTokenType("CPP_STRING")
    @JvmField val CPP_CHAR: IElementType = CspTokenType("CPP_CHAR")
    @JvmField val CPP_LINE_COMMENT: IElementType = CspTokenType("CPP_LINE_COMMENT")
    @JvmField val CPP_BLOCK_COMMENT: IElementType = CspTokenType("CPP_BLOCK_COMMENT")
    @JvmField val CPP_OPERATOR: IElementType = CspTokenType("CPP_OPERATOR")

    // Punctuation / Braces
    @JvmField val LBRACE: IElementType = CspTokenType("LBRACE")       // {
    @JvmField val RBRACE: IElementType = CspTokenType("RBRACE")       // }
    @JvmField val LPAREN: IElementType = CspTokenType("LPAREN")       // (
    @JvmField val RPAREN: IElementType = CspTokenType("RPAREN")       // )
    @JvmField val LBRACKET: IElementType = CspTokenType("LBRACKET")   // [
    @JvmField val RBRACKET: IElementType = CspTokenType("RBRACKET")   // ]
    @JvmField val SEMICOLON: IElementType = CspTokenType("SEMICOLON") // ;
    @JvmField val COMMA: IElementType = CspTokenType("COMMA")         // ,
    @JvmField val DOT: IElementType = CspTokenType("DOT")             // .

    // Composite PSI element types
    @JvmField val INC_BLOCK: IElementType = CspElementType("INC_BLOCK")
    @JvmField val CPP_BLOCK: IElementType = CspElementType("CPP_BLOCK")
    @JvmField val EXPR_BLOCK: IElementType = CspElementType("EXPR_BLOCK")
    @JvmField val VIEW_DIRECTIVE: IElementType = CspElementType("VIEW_DIRECTIVE")
    @JvmField val LAYOUT_DIRECTIVE: IElementType = CspElementType("LAYOUT_DIRECTIVE")
    @JvmField val VIEW_DATA_BLOCK: IElementType = CspElementType("VIEW_DATA_BLOCK")

    // Token sets
    @JvmField
    val WHITE_SPACES = TokenSet.create(TokenType.WHITE_SPACE)

    @JvmField
    val COMMENTS = TokenSet.create(CPP_LINE_COMMENT, CPP_BLOCK_COMMENT)

    @JvmField
    val STRINGS = TokenSet.create(CPP_STRING, CPP_CHAR, CPP_HEADER_NAME)

    @JvmField
    val TAG_DELIMITERS = TokenSet.create(
        INC_START, CPP_START, VIEW_START, LAYOUT_START, TAG_END,
        EXPR_START, EXPR_END,
        VIEW_DATA_START, VIEW_DATA_END
    )
}
