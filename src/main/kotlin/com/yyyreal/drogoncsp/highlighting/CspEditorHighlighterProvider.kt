package com.yyyreal.drogoncsp.highlighting

import com.intellij.ide.highlighter.HtmlFileType
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.editor.ex.util.LayerDescriptor
import com.intellij.openapi.editor.ex.util.LayeredLexerEditorHighlighter
import com.intellij.openapi.editor.highlighter.EditorHighlighter
import com.intellij.openapi.fileTypes.EditorHighlighterProvider
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.templateLanguages.TemplateDataLanguageMappings
import com.yyyreal.drogoncsp.lang.CspLanguage
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

class CspEditorHighlighterProvider : EditorHighlighterProvider {
    override fun getEditorHighlighter(
        project: Project?,
        fileType: FileType,
        virtualFile: VirtualFile?,
        colors: EditorColorsScheme
    ): EditorHighlighter = CspLayeredEditorHighlighter(project, virtualFile, colors)
}

class CspLayeredEditorHighlighter(
    project: Project?,
    virtualFile: VirtualFile?,
    colors: EditorColorsScheme
) : LayeredLexerEditorHighlighter(CspSyntaxHighlighter(), colors) {

    init {
        val dataFileType = resolveTemplateDataFileType(project, virtualFile)
        val outerHighlighter = SyntaxHighlighterFactory.getSyntaxHighlighter(dataFileType, project, virtualFile)
        if (outerHighlighter != null) {
            registerLayer(CspTokenTypes.HTML_TEMPLATE_DATA, LayerDescriptor(outerHighlighter, ""))
        }
    }

    companion object {
        private fun resolveTemplateDataFileType(project: Project?, virtualFile: VirtualFile?): FileType {
            if (project != null && virtualFile != null) {
                val mappedLang = TemplateDataLanguageMappings.getInstance(project).getMapping(virtualFile)
                if (mappedLang != null && mappedLang !is CspLanguage) {
                    return mappedLang.associatedFileType ?: PlainTextFileType.INSTANCE
                }
            }
            return HtmlFileType.INSTANCE
        }
    }
}
