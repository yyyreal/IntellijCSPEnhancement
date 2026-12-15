package com.yyyreal.drogoncsp.lang

import com.intellij.lang.Language
import com.intellij.lang.LanguageParserDefinitions
import com.intellij.lang.html.HTMLLanguage
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.FileViewProvider
import com.intellij.psi.FileViewProviderFactory
import com.intellij.psi.MultiplePsiFilesPerDocumentFileViewProvider
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.impl.source.PsiFileImpl
import com.intellij.psi.templateLanguages.ConfigurableTemplateLanguageFileViewProvider
import com.intellij.psi.templateLanguages.TemplateDataLanguageMappings
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

class CspFileViewProviderFactory : FileViewProviderFactory {
    override fun createFileViewProvider(
        file: VirtualFile,
        language: Language,
        manager: PsiManager,
        eventSystemEnabled: Boolean
    ): FileViewProvider = CspFileViewProvider(manager, file, eventSystemEnabled, language)
}

class CspFileViewProvider(
    manager: PsiManager,
    virtualFile: VirtualFile,
    eventSystemEnabled: Boolean,
    private val baseLang: Language = CspLanguage
) : MultiplePsiFilesPerDocumentFileViewProvider(manager, virtualFile, eventSystemEnabled),
    ConfigurableTemplateLanguageFileViewProvider {

    private val templateDataLang: Language by lazy {
        val mapped = TemplateDataLanguageMappings.getInstance(manager.project).getMapping(virtualFile)
        val candidate = mapped ?: HTMLLanguage.INSTANCE
        if (candidate is CspLanguage) PlainTextLanguage.INSTANCE else candidate
    }

    override fun getBaseLanguage(): Language = baseLang

    override fun getTemplateDataLanguage(): Language = templateDataLang

    override fun getLanguages(): Set<Language> = setOf(baseLanguage, templateDataLanguage)

    override fun cloneInner(fileCopy: VirtualFile): MultiplePsiFilesPerDocumentFileViewProvider =
        CspFileViewProvider(manager, fileCopy, false, baseLang)

    override fun createFile(lang: Language): PsiFile? {
        if (lang === baseLanguage) {
            return LanguageParserDefinitions.INSTANCE.forLanguage(lang)?.createFile(this)
        }
        if (lang === templateDataLanguage) {
            val parserDef = LanguageParserDefinitions.INSTANCE.forLanguage(lang) ?: return null
            val file = parserDef.createFile(this)
            if (file is PsiFileImpl) {
                file.setContentElementType(CspTokenTypes.TEMPLATE_DATA_ELEMENT_TYPE)
            }
            return file
        }
        return null
    }
}
