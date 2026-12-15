package com.yyyreal.drogoncsp.lang.parser

import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet
import com.yyyreal.drogoncsp.lang.lexer.CspLexer
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes
import com.yyyreal.drogoncsp.psi.*

class CspParserDefinition : ParserDefinition {
    override fun createLexer(project: Project?): Lexer = CspLexer()

    override fun createParser(project: Project?): PsiParser = CspParser()

    override fun getFileNodeType(): IFileElementType = CspTokenTypes.FILE

    override fun getWhitespaceTokens(): TokenSet = CspTokenTypes.WHITE_SPACES

    override fun getCommentTokens(): TokenSet = CspTokenTypes.COMMENTS

    override fun getStringLiteralElements(): TokenSet = CspTokenTypes.STRINGS

    override fun createElement(node: ASTNode): PsiElement = when (node.elementType) {
        CspTokenTypes.INC_BLOCK -> CspIncBlock(node)
        CspTokenTypes.CPP_BLOCK -> CspCppBlock(node)
        CspTokenTypes.EXPR_BLOCK -> CspExprBlock(node)
        CspTokenTypes.VIEW_DIRECTIVE -> CspViewDirective(node)
        CspTokenTypes.LAYOUT_DIRECTIVE -> CspLayoutDirective(node)
        CspTokenTypes.VIEW_DATA_BLOCK -> CspViewDataBlock(node)
        else -> CspPsiElement(node)
    }

    override fun createFile(viewProvider: FileViewProvider): PsiFile = CspFile(viewProvider)
}
