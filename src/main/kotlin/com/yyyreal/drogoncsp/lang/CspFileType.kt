package com.yyyreal.drogoncsp.lang

import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

class CspFileType private constructor() : LanguageFileType(CspLanguage) {
    override fun getName(): String = "Drogon CSP"

    override fun getDescription(): String = "Drogon C++ Server Pages template file"

    override fun getDefaultExtension(): String = "csp"

    override fun getIcon(): Icon = CspIcons.FILE

    companion object {
        @JvmField
        val INSTANCE = CspFileType()
    }
}
