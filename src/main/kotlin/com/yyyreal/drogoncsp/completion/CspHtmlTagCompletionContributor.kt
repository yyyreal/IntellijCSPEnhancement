package com.yyyreal.drogoncsp.completion

import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.patterns.PlatformPatterns
import com.intellij.util.ProcessingContext
import com.yyyreal.drogoncsp.lang.CspFileViewProvider
import com.yyyreal.drogoncsp.lang.CspIcons

/**
 * Provides Drogon CSP template tag snippets (`<%c++ %>`, `<%inc %>`, `<%view %>`,
 * `<%layout %>`, `{% %}`, `[[ ]]`, `[[]]`) inside HTML regions of `.csp` files.
 */
class CspHtmlTagCompletionContributor : CompletionContributor() {
    init {
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement(),
            object : CompletionProvider<CompletionParameters>() {
                override fun addCompletions(
                    parameters: CompletionParameters,
                    context: ProcessingContext,
                    result: CompletionResultSet
                ) {
                    if (parameters.originalFile.viewProvider !is CspFileViewProvider) {
                        return
                    }

                    SNIPPETS.forEach { snippet ->
                        result.addElement(
                            PrioritizedLookupElement.withPriority(
                                LookupElementBuilder.create(snippet.lookup)
                                    .withPresentableText(snippet.presentable)
                                    .withIcon(CspIcons.FILE)
                                    .withTypeText(snippet.description, true)
                                    .withInsertHandler { ctx, _ ->
                                        val doc = ctx.document
                                        val start = ctx.startOffset
                                        val end = ctx.tailOffset
                                        doc.replaceString(start, end, snippet.template)
                                        ctx.editor.caretModel.moveToOffset(start + snippet.caretOffset)
                                    },
                                65.0
                            )
                        )
                    }
                }
            }
        )
    }

    private data class TagSnippet(
        val lookup: String,
        val presentable: String,
        val description: String,
        val template: String,
        val caretOffset: Int
    )

    companion object {
        private val SNIPPETS = listOf(
            TagSnippet("csp_cpp", "<%c++ ... %>", "Drogon C++ block", "<%c++  %>", 6),
            TagSnippet("csp_inc", "<%inc ... %>", "Drogon #include block", "<%inc #include <> %>", 16),
            TagSnippet("csp_expr", "{% ... %}", "Drogon C++ expression", "{%  %}", 3),
            TagSnippet("csp_var", "[[ ... ]]", "Drogon HttpViewData variable", "[[  ]]", 3),
            TagSnippet("csp_view", "<%view ... %>", "Drogon subview directive", "<%view  %>", 7),
            TagSnippet("csp_layout", "<%layout ... %>", "Drogon layout directive", "<%layout  %>", 9),
            TagSnippet("csp_slot", "[[]]", "Drogon layout content slot", "[[]]", 4)
        )
    }
}
