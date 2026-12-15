package com.yyyreal.drogoncsp.completion

import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.util.ProcessingContext
import com.yyyreal.drogoncsp.lang.CspIcons
import com.yyyreal.drogoncsp.lang.CspLanguage
import com.yyyreal.drogoncsp.lang.lexer.CspLexer
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes
import com.yyyreal.drogoncsp.psi.*

class CspCompletionContributor : CompletionContributor() {

    init {
        // Inside <%inc ... %>
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(CspLanguage)
                .inside(CspIncBlock::class.java),
            IncCompletionProvider()
        )

        // Inside <%c++ ... %> or {% ... %}
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(CspLanguage).andOr(
                PlatformPatterns.psiElement().inside(CspCppBlock::class.java),
                PlatformPatterns.psiElement().inside(CspExprBlock::class.java)
            ),
            CppCompletionProvider()
        )

        // Inside <%view ... %> or <%layout ... %>
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(CspLanguage).andOr(
                PlatformPatterns.psiElement().inside(CspViewDirective::class.java),
                PlatformPatterns.psiElement().inside(CspLayoutDirective::class.java)
            ),
            ViewReferenceCompletionProvider()
        )

        // Inside [[ ... ]]
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(CspLanguage)
                .inside(CspViewDataBlock::class.java),
            ViewDataKeyCompletionProvider()
        )
    }

    private class IncCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            val position = parameters.position
            val elementType = position.node?.elementType

            // Completing header name inside #include <...> or #include "..."
            if (elementType == CspTokenTypes.CPP_HEADER_NAME) {
                val rawText = position.text.removeSuffix(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)
                val isQuoted = rawText.startsWith("\"")
                val prefix = rawText.removePrefix("<").removePrefix("\"")
                val headerResult = result.withPrefixMatcher(prefix)

                if (!isQuoted) {
                    COMMON_SYSTEM_HEADERS.forEach { header ->
                        headerResult.addElement(
                            PrioritizedLookupElement.withPriority(
                                LookupElementBuilder.create(header)
                                    .withTypeText("header", true)
                                    .withInsertHandler { ctx, _ ->
                                        val doc = ctx.document
                                        val tail = ctx.tailOffset
                                        if (tail >= doc.textLength || doc.charsSequence[tail] != '>') {
                                            doc.insertString(tail, ">")
                                            ctx.editor.caretModel.moveToOffset(tail + 1)
                                        }
                                    },
                                80.0
                            )
                        )
                    }
                }

                addProjectHeaders(parameters.originalFile, headerResult, isQuoted)
                return
            }

            // Directive & statement completions inside <%inc ... %>
            INC_DIRECTIVES.forEach { (snippet, desc, caretBack) ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(snippet)
                            .bold()
                            .withTypeText(desc, true)
                            .withInsertHandler { ctx, _ ->
                                if (caretBack > 0) {
                                    ctx.editor.caretModel.moveToOffset(ctx.tailOffset - caretBack)
                                }
                            },
                        90.0
                    )
                )
            }
        }

        private fun addProjectHeaders(originalFile: PsiFile, result: CompletionResultSet, isQuoted: Boolean) {
            val project = originalFile.project
            val scope = GlobalSearchScope.projectScope(project)
            val currentDir = originalFile.virtualFile?.parent
            val closing = if (isQuoted) "\"" else ">"

            val headerFiles = FilenameIndex.getAllFilesByExt(project, "h", scope) +
                FilenameIndex.getAllFilesByExt(project, "hpp", scope)

            headerFiles.take(150).forEach { vf ->
                val rel = currentDir?.let { VfsUtilCore.findRelativePath(it, vf, '/') } ?: vf.name
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(rel)
                            .withTypeText("project header", true)
                            .withInsertHandler { ctx, _ ->
                                val doc = ctx.document
                                val tail = ctx.tailOffset
                                if (tail >= doc.textLength || doc.charsSequence[tail].toString() != closing) {
                                    doc.insertString(tail, closing)
                                    ctx.editor.caretModel.moveToOffset(tail + 1)
                                }
                            },
                        70.0
                    )
                )
            }
        }
    }

    private class CppCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            val position = parameters.position
            val file = parameters.originalFile

            // Check if triggered right after "." or "->"
            val prevLeaf = PsiTreeUtil.prevVisibleLeaf(position)
            val isMemberAccess = prevLeaf != null &&
                (prevLeaf.node?.elementType == CspTokenTypes.DOT || prevLeaf.text == "->")

            if (isMemberAccess) {
                val receiver = PsiTreeUtil.prevVisibleLeaf(prevLeaf)
                if (receiver?.node?.elementType == CspTokenTypes.DROGON_VIEW_DATA) {
                    addMethodItems(result, HTTP_VIEW_DATA_METHODS, 100.0)
                    return
                }
                addMethodItems(result, JSON_AND_STL_METHODS, 85.0)
                addMethodItems(result, HTTP_VIEW_DATA_METHODS, 60.0)
                return
            }

            // 1. Drogon special context variables & helpers
            DROGON_SYMBOLS.forEach { (text, tail, type, caretBack) ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(text)
                            .bold()
                            .withIcon(CspIcons.FILE)
                            .withTailText(tail, true)
                            .withTypeText(type, true)
                            .withInsertHandler { ctx, _ ->
                                if (caretBack > 0) {
                                    ctx.editor.caretModel.moveToOffset(ctx.tailOffset - caretBack)
                                }
                            },
                        100.0
                    )
                )
            }

            // 2. Local C++ identifiers collected from current .csp file
            val currentWord = position.text.removeSuffix(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)
            collectFileIdentifiers(file).forEach { id ->
                if (id != currentWord) {
                    result.addElement(
                        PrioritizedLookupElement.withPriority(
                            LookupElementBuilder.create(id)
                                .withTypeText("local", true),
                            90.0
                        )
                    )
                }
            }

            // 3. Common STL / Drogon types
            COMMON_CPP_TYPES.forEach { typeName ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(typeName)
                            .withTypeText("C++ type", true),
                        70.0
                    )
                )
            }

            // 4. C++ keywords & builtin types
            CspLexer.CPP_KEYWORDS.forEach { kw ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(kw).bold(),
                        50.0
                    )
                )
            }
            CspLexer.CPP_BUILTIN_TYPES.forEach { t ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(t).bold().withTypeText("builtin", true),
                        45.0
                    )
                )
            }
        }

        private fun addMethodItems(
            result: CompletionResultSet,
            methods: List<MethodSpec>,
            priority: Double
        ) {
            methods.forEach { m ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(m.insertText)
                            .withPresentableText(m.presentable)
                            .withTypeText(m.returnType, true)
                            .withInsertHandler { ctx, _ ->
                                if (m.caretBack > 0) {
                                    ctx.editor.caretModel.moveToOffset(ctx.tailOffset - m.caretBack)
                                }
                            },
                        priority
                    )
                )
            }
        }

        private fun collectFileIdentifiers(file: PsiFile): Set<String> {
            val ids = LinkedHashSet<String>()
            val lexer = CspLexer()
            val text = file.text
            lexer.start(text)
            while (lexer.tokenType != null) {
                if (lexer.tokenType == CspTokenTypes.CPP_IDENTIFIER) {
                    val tokenText = lexer.tokenText
                    if (tokenText.length > 1 && !tokenText.contains(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)) {
                        ids.add(tokenText)
                    }
                }
                lexer.advance()
            }
            return ids
        }
    }

    private class ViewReferenceCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            val originalFile = parameters.originalFile
            val currentVf = originalFile.virtualFile
            val currentDir = currentVf?.parent
            val project: Project = originalFile.project

            val cspFiles = FilenameIndex.getAllFilesByExt(project, "csp", GlobalSearchScope.projectScope(project))
            cspFiles.forEach { vf ->
                if (vf == currentVf) return@forEach
                val rel = currentDir?.let { VfsUtilCore.findRelativePath(it, vf, '/') } ?: vf.name
                val priority = if (vf.parent == currentDir) 100.0 else 75.0
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(rel)
                            .withIcon(CspIcons.FILE)
                            .withTypeText("CSP view", true),
                        priority
                    )
                )
            }
        }
    }

    private class ViewDataKeyCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            val text = parameters.originalFile.text
            val keys = LinkedHashSet<String>()

            // Extract keys from @@.get<...>("key") and @@.find("key")
            VIEW_DATA_GET_REGEX.findAll(text).forEach { match ->
                keys.add(match.groupValues[1])
            }
            // Extract existing [[key]] usages in the file
            BRACKET_KEY_REGEX.findAll(text).forEach { match ->
                val key = match.groupValues[1].trim()
                if (key.isNotEmpty() && !key.contains(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)) {
                    keys.add(key)
                }
            }

            keys.forEach { key ->
                result.addElement(
                    PrioritizedLookupElement.withPriority(
                        LookupElementBuilder.create(key)
                            .withIcon(CspIcons.FILE)
                            .withTypeText("HttpViewData key", true),
                        95.0
                    )
                )
            }
        }
    }

    private data class MethodSpec(
        val presentable: String,
        val insertText: String,
        val returnType: String,
        val caretBack: Int
    )

    private data class DrogonSymbol(
        val text: String,
        val tail: String,
        val type: String,
        val caretBack: Int
    )

    companion object {
        private val VIEW_DATA_GET_REGEX = Regex("""@@\s*\.\s*(?:get\s*<[^>]+>|find)\s*\(\s*"([^"]+)"\s*\)""")
        private val BRACKET_KEY_REGEX = Regex("""\[\[\s*([^\]\r\n]+?)\s*\]\]""")

        private val INC_DIRECTIVES = listOf(
            Triple("#include <>", "system header", 1),
            Triple("#include \"\"", "local header", 1),
            Triple("#define ", "macro", 0),
            Triple("#pragma once", "pragma", 0),
            Triple("using namespace drogon;", "namespace", 0),
            Triple("using namespace std;", "namespace", 0)
        )

        private val COMMON_SYSTEM_HEADERS = listOf(
            "drogon/drogon.h",
            "drogon/HttpViewData.h",
            "drogon/HttpResponse.h",
            "drogon/HttpRequest.h",
            "drogon/utils/Utilities.h",
            "json/json.h",
            "string",
            "string_view",
            "vector",
            "map",
            "unordered_map",
            "set",
            "unordered_set",
            "memory",
            "algorithm",
            "optional",
            "sstream",
            "chrono",
            "cstdint"
        )

        private val DROGON_SYMBOLS = listOf(
            DrogonSymbol("@@", " (HttpViewData)", "drogon::HttpViewData", 0),
            DrogonSymbol("$$", " (output stream)", "OStringStream", 0),
            DrogonSymbol("$$ << ", "", "stream output", 0),
            DrogonSymbol("@@.get<std::string>(\"\")", "", "std::string", 2),
            DrogonSymbol("@@.get<Json::Value>(\"\")", "", "Json::Value", 2),
            DrogonSymbol("drogon::HttpViewUtils::toHtmlEncoded()", "", "std::string", 1),
            DrogonSymbol("drogon::HttpViewData", "", "class", 0),
            DrogonSymbol("Json::Value", "", "class", 0)
        )

        private val HTTP_VIEW_DATA_METHODS = listOf(
            MethodSpec("get<std::string>(key)", "get<std::string>(\"\")", "const std::string&", 2),
            MethodSpec("get<int>(key)", "get<int>(\"\")", "int", 2),
            MethodSpec("get<Json::Value>(key)", "get<Json::Value>(\"\")", "const Json::Value&", 2),
            MethodSpec("get<T>(key)", "get<>(\"\")", "const T&", 5),
            MethodSpec("find(key)", "find(\"\")", "bool", 2),
            MethodSpec("insert(key, val)", "insert(\"\", )", "void", 4),
            MethodSpec("insertAsString(key, val)", "insertAsString(\"\", )", "void", 4),
            MethodSpec("insertFormattedString(key, fmt, ...)", "insertFormattedString(\"\", )", "void", 4),
            MethodSpec("getParameters()", "getParameters()", "const unordered_map&", 0),
            MethodSpec("needTranslation(key)", "needTranslation(\"\")", "bool", 2)
        )

        private val JSON_AND_STL_METHODS = listOf(
            MethodSpec("asString()", "asString()", "std::string", 0),
            MethodSpec("asInt()", "asInt()", "int", 0),
            MethodSpec("asInt64()", "asInt64()", "int64_t", 0),
            MethodSpec("asUInt()", "asUInt()", "unsigned int", 0),
            MethodSpec("asDouble()", "asDouble()", "double", 0),
            MethodSpec("asBool()", "asBool()", "bool", 0),
            MethodSpec("isMember(key)", "isMember(\"\")", "bool", 2),
            MethodSpec("isNull()", "isNull()", "bool", 0),
            MethodSpec("isArray()", "isArray()", "bool", 0),
            MethodSpec("isObject()", "isObject()", "bool", 0),
            MethodSpec("empty()", "empty()", "bool", 0),
            MethodSpec("size()", "size()", "size_t", 0),
            MethodSpec("length()", "length()", "size_t", 0),
            MethodSpec("c_str()", "c_str()", "const char*", 0),
            MethodSpec("substr(pos, count)", "substr()", "std::string", 1),
            MethodSpec("find(val)", "find()", "size_t", 1),
            MethodSpec("begin()", "begin()", "iterator", 0),
            MethodSpec("end()", "end()", "iterator", 0),
            MethodSpec("at(index)", "at()", "reference", 1)
        )

        private val COMMON_CPP_TYPES = listOf(
            "std::string",
            "std::string_view",
            "std::vector",
            "std::map",
            "std::unordered_map",
            "std::set",
            "std::pair",
            "std::optional",
            "std::shared_ptr",
            "std::unique_ptr",
            "std::stringstream",
            "std::to_string"
        )
    }
}
