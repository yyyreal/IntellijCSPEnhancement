package com.yyyreal.drogoncsp.lang.parser

import com.intellij.lang.ASTNode
import com.intellij.lang.PsiBuilder
import com.intellij.lang.PsiParser
import com.intellij.psi.tree.IElementType
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

/**
 * Fault-tolerant recursive descent parser for Drogon CSP templates.
 *
 * Intentionally avoids imposing strict single-block C++ statement grammar so that
 * valid Drogon cross-block control flow (e.g. `<%c++ if (ok) { %> ... <%c++ } %>`)
 * and inline expressions (`value="{% configs["KEY"].asString() %}"`) never trigger
 * false-positive syntax errors.
 */
class CspParser : PsiParser {
    override fun parse(root: IElementType, builder: PsiBuilder): ASTNode {
        val rootMarker = builder.mark()

        while (!builder.eof()) {
            when (builder.tokenType) {
                CspTokenTypes.HTML_TEMPLATE_DATA -> builder.advanceLexer()
                CspTokenTypes.INC_START -> parseDelimitedBlock(
                    builder,
                    CspTokenTypes.INC_BLOCK,
                    CspTokenTypes.TAG_END,
                    "Unclosed <%inc block: expected '%>'"
                )
                CspTokenTypes.CPP_START -> parseDelimitedBlock(
                    builder,
                    CspTokenTypes.CPP_BLOCK,
                    CspTokenTypes.TAG_END,
                    "Unclosed <%c++ block: expected '%>'"
                )
                CspTokenTypes.EXPR_START -> parseDelimitedBlock(
                    builder,
                    CspTokenTypes.EXPR_BLOCK,
                    CspTokenTypes.EXPR_END,
                    "Unclosed {% expression: expected '%}'"
                )
                CspTokenTypes.VIEW_START -> parseDelimitedBlock(
                    builder,
                    CspTokenTypes.VIEW_DIRECTIVE,
                    CspTokenTypes.TAG_END,
                    "Unclosed <%view directive: expected '%>'"
                )
                CspTokenTypes.LAYOUT_START -> parseDelimitedBlock(
                    builder,
                    CspTokenTypes.LAYOUT_DIRECTIVE,
                    CspTokenTypes.TAG_END,
                    "Unclosed <%layout directive: expected '%>'"
                )
                CspTokenTypes.VIEW_DATA_START -> parseViewDataBlock(builder)
                else -> builder.advanceLexer()
            }
        }

        rootMarker.done(root)
        return builder.treeBuilt
    }

    private fun parseDelimitedBlock(
        builder: PsiBuilder,
        blockType: IElementType,
        closingToken: IElementType,
        unclosedMessage: String
    ) {
        val marker = builder.mark()
        builder.advanceLexer() // consume opening tag

        while (!builder.eof() && builder.tokenType != closingToken) {
            builder.advanceLexer()
        }

        if (builder.tokenType == closingToken) {
            builder.advanceLexer()
        } else {
            builder.error(unclosedMessage)
        }

        marker.done(blockType)
    }

    private fun parseViewDataBlock(builder: PsiBuilder) {
        val marker = builder.mark()
        builder.advanceLexer() // consume [[

        while (!builder.eof() &&
            builder.tokenType != CspTokenTypes.VIEW_DATA_END &&
            builder.tokenType != CspTokenTypes.HTML_TEMPLATE_DATA &&
            builder.tokenType !in CspTokenTypes.TAG_DELIMITERS
        ) {
            builder.advanceLexer()
        }

        if (builder.tokenType == CspTokenTypes.VIEW_DATA_END) {
            builder.advanceLexer()
        } else {
            builder.error("Unclosed [[ ... ]] view data tag: expected ']]'")
        }

        marker.done(CspTokenTypes.VIEW_DATA_BLOCK)
    }
}
