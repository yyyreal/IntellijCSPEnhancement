package com.yyyreal.drogoncsp.psi

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry

open class CspPsiElement(node: ASTNode) : ASTWrapperPsiElement(node) {
    override fun getReferences(): Array<PsiReference> =
        ReferenceProvidersRegistry.getReferencesFromProviders(this)
}

class CspIncBlock(node: ASTNode) : CspPsiElement(node)
class CspCppBlock(node: ASTNode) : CspPsiElement(node)
class CspExprBlock(node: ASTNode) : CspPsiElement(node)
class CspViewDirective(node: ASTNode) : CspPsiElement(node)
class CspLayoutDirective(node: ASTNode) : CspPsiElement(node)
class CspViewDataBlock(node: ASTNode) : CspPsiElement(node)
