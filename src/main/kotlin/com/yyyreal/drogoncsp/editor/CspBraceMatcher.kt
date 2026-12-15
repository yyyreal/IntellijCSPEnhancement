package com.yyyreal.drogoncsp.editor

import com.intellij.lang.BracePair
import com.intellij.lang.PairedBraceMatcher
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IElementType
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

class CspBraceMatcher : PairedBraceMatcher {
    override fun getPairs(): Array<BracePair> = PAIRS

    override fun isPairedBracesAllowedBeforeType(lbraceType: IElementType, contextType: IElementType?): Boolean = true

    override fun getCodeConstructStart(file: PsiFile?, openingBraceOffset: Int): Int = openingBraceOffset

    companion object {
        private val PAIRS = arrayOf(
            BracePair(CspTokenTypes.INC_START, CspTokenTypes.TAG_END, true),
            BracePair(CspTokenTypes.CPP_START, CspTokenTypes.TAG_END, true),
            BracePair(CspTokenTypes.VIEW_START, CspTokenTypes.TAG_END, true),
            BracePair(CspTokenTypes.LAYOUT_START, CspTokenTypes.TAG_END, true),
            BracePair(CspTokenTypes.EXPR_START, CspTokenTypes.EXPR_END, true),
            BracePair(CspTokenTypes.VIEW_DATA_START, CspTokenTypes.VIEW_DATA_END, false),
            BracePair(CspTokenTypes.LBRACE, CspTokenTypes.RBRACE, true),
            BracePair(CspTokenTypes.LPAREN, CspTokenTypes.RPAREN, false),
            BracePair(CspTokenTypes.LBRACKET, CspTokenTypes.RBRACKET, false)
        )
    }
}
