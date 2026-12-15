package com.yyyreal.drogoncsp.formatting

import com.intellij.formatting.Alignment
import com.intellij.formatting.Block
import com.intellij.formatting.Indent
import com.intellij.formatting.Spacing
import com.intellij.formatting.Wrap
import com.intellij.formatting.templateLanguages.BlockWithParent
import com.intellij.formatting.templateLanguages.DataLanguageBlockWrapper
import com.intellij.formatting.templateLanguages.TemplateLanguageBlock
import com.intellij.formatting.templateLanguages.TemplateLanguageBlockFactory
import com.intellij.formatting.templateLanguages.TemplateLanguageFormattingModelBuilder
import com.intellij.lang.ASTNode
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.psi.formatter.xml.HtmlCodeStyleSettings
import com.intellij.psi.tree.IElementType
import com.intellij.psi.xml.XmlAttribute
import com.intellij.psi.xml.XmlAttributeValue
import com.intellij.psi.xml.XmlTag
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

/**
 * FormattingModelBuilder for Drogon CSP templates.
 *
 * Delegates outer markup formatting (indentation, wrapping, line breaks) to the
 * underlying template data language (HTML by default) via IntelliJ's
 * [TemplateLanguageFormattingModelBuilder], while keeping embedded C++/CSP blocks
 * intact and properly indented relative to their enclosing HTML tags.
 */
class CspFormattingModelBuilder : TemplateLanguageFormattingModelBuilder() {

    override fun createTemplateLanguageBlock(
        node: ASTNode,
        wrap: Wrap?,
        alignment: Alignment?,
        foreignChildren: MutableList<DataLanguageBlockWrapper>?,
        codeStyleSettings: CodeStyleSettings
    ): TemplateLanguageBlock = CspFormattingBlock(
        node = node,
        wrap = wrap,
        alignment = alignment,
        blockFactory = this,
        settings = codeStyleSettings,
        foreignChildren = foreignChildren
    )
}

class CspFormattingBlock(
    node: ASTNode,
    wrap: Wrap?,
    alignment: Alignment?,
    blockFactory: TemplateLanguageBlockFactory,
    settings: CodeStyleSettings,
    foreignChildren: MutableList<DataLanguageBlockWrapper>?
) : TemplateLanguageBlock(node, wrap, alignment, blockFactory, settings, foreignChildren) {

    override fun getTemplateTextElementType(): IElementType = CspTokenTypes.HTML_TEMPLATE_DATA

    override fun buildChildren(): MutableList<Block> {
        // Keep individual CSP directives/blocks atomic so inner C++ syntax, compact
        // #include<...> headers, and quoted expressions inside HTML attributes are never mangled.
        if (myNode.elementType in ATOMIC_CSP_BLOCKS) {
            return mutableListOf()
        }
        return super.buildChildren()
    }

    override fun isLeaf(): Boolean {
        if (myNode.elementType in ATOMIC_CSP_BLOCKS) {
            return true
        }
        return super.isLeaf()
    }

    override fun getIndent(): Indent {
        val type = myNode.elementType
        if (type == CspTokenTypes.FILE || type == CspTokenTypes.HTML_TEMPLATE_DATA) {
            return Indent.getNoneIndent()
        }

        // Walk up through synthetic XML formatting wrapper blocks to find the enclosing HTML tag
        var current: BlockWithParent? = parent
        while (current is DataLanguageBlockWrapper) {
            val psi = current.node?.psi
            if (psi is XmlAttributeValue || psi is XmlAttribute) {
                return Indent.getNoneIndent()
            }
            if (psi is XmlTag) {
                return if (shouldNotIndentChildrenOf(psi.name)) {
                    Indent.getNoneIndent()
                } else {
                    Indent.getNormalIndent()
                }
            }
            current = current.parent
        }

        return Indent.getNoneIndent()
    }

    override fun getChildIndent(): Indent = Indent.getNoneIndent()

    override fun getSpacing(child1: Block?, child2: Block): Spacing? = null

    private fun shouldNotIndentChildrenOf(tagName: String): Boolean {
        val htmlSettings = settings.getCustomSettings(HtmlCodeStyleSettings::class.java)
        val excluded = htmlSettings.HTML_DO_NOT_INDENT_CHILDREN_OF
        if (excluded.isNullOrBlank()) return false
        return excluded.split(',').any { it.trim().equals(tagName, ignoreCase = true) }
    }

    companion object {
        private val ATOMIC_CSP_BLOCKS = setOf(
            CspTokenTypes.INC_BLOCK,
            CspTokenTypes.CPP_BLOCK,
            CspTokenTypes.EXPR_BLOCK,
            CspTokenTypes.VIEW_DIRECTIVE,
            CspTokenTypes.LAYOUT_DIRECTIVE,
            CspTokenTypes.VIEW_DATA_BLOCK
        )
    }
}
