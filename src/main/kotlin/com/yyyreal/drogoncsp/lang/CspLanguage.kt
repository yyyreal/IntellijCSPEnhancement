package com.yyyreal.drogoncsp.lang

import com.intellij.lang.Language
import com.intellij.psi.templateLanguages.TemplateLanguage

object CspLanguage : Language("DrogonCSP"), TemplateLanguage {
    override fun getDisplayName(): String = "Drogon CSP"
    override fun isCaseSensitive(): Boolean = true
}
