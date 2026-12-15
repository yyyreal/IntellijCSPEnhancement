package com.yyyreal.drogoncsp.psi

import com.intellij.extapi.psi.PsiFileBase
import com.intellij.openapi.fileTypes.FileType
import com.intellij.psi.FileViewProvider
import com.yyyreal.drogoncsp.lang.CspFileType
import com.yyyreal.drogoncsp.lang.CspLanguage

class CspFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, CspLanguage) {
    override fun getFileType(): FileType = CspFileType.INSTANCE

    override fun toString(): String = "Drogon CSP File"
}
