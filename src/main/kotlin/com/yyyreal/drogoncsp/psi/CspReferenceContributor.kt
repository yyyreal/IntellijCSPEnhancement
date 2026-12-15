package com.yyyreal.drogoncsp.psi

import com.intellij.openapi.util.TextRange
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.*
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.ProcessingContext
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

/**
 * Provides Ctrl+Click navigation from `<%view subview.csp %>` and `<%layout base.csp %>`
 * directives directly to the referenced `.csp` template file.
 */
class CspReferenceContributor : PsiReferenceContributor() {
    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        val pattern = PlatformPatterns.or(
            PlatformPatterns.psiElement(CspViewDirective::class.java),
            PlatformPatterns.psiElement(CspLayoutDirective::class.java)
        )
        registrar.registerReferenceProvider(pattern, object : PsiReferenceProvider() {
            override fun getReferencesByElement(
                element: PsiElement,
                context: ProcessingContext
            ): Array<PsiReference> {
                val refNode = element.node.findChildByType(CspTokenTypes.VIEW_REFERENCE)
                    ?: return PsiReference.EMPTY_ARRAY
                val rawName = refNode.text.trim()
                if (rawName.isEmpty()) return PsiReference.EMPTY_ARRAY

                val startInElement = refNode.startOffset - element.textRange.startOffset
                val range = TextRange(startInElement, startInElement + refNode.textLength)
                return arrayOf(CspViewFileReference(element, range, rawName))
            }
        })
    }
}

class CspViewFileReference(
    element: PsiElement,
    rangeInElement: TextRange,
    private val viewName: String
) : PsiReferenceBase<PsiElement>(element, rangeInElement, true) {

    override fun resolve(): PsiElement? {
        val project = element.project
        val currentFile = element.containingFile?.originalFile?.virtualFile
        val currentDir = currentFile?.parent

        val normalized = viewName.replace("::", "/")
        val candidateNames = if (normalized.endsWith(".csp", ignoreCase = true)) {
            listOf(normalized)
        } else {
            listOf("$normalized.csp")
        }

        // 1. Check relative to current .csp directory first
        if (currentDir != null) {
            for (rel in candidateNames) {
                val found = currentDir.findFileByRelativePath(rel)
                if (found != null && !found.isDirectory) {
                    return PsiManager.getInstance(project).findFile(found)
                }
            }
        }

        // 2. Fallback to project-wide filename lookup
        val simpleName = candidateNames.first().substringAfterLast('/')
        val matches = FilenameIndex.getVirtualFilesByName(
            simpleName,
            GlobalSearchScope.projectScope(project)
        )
        val best = matches.firstOrNull { vf ->
            vf.path.endsWith("/$simpleName") || vf.name == simpleName
        } ?: return null
        return PsiManager.getInstance(project).findFile(best)
    }
}
