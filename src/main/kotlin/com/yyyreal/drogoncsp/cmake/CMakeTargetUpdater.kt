package com.yyyreal.drogoncsp.cmake

import java.nio.file.Path

/**
 * Parses CMake targets (`add_executable`, `add_library`, `target_sources`) and
 * cleanly inserts generated Drogon view files into a user-confirmed target.
 */
object CMakeTargetUpdater {

    enum class InsertionMode {
        INTO_TARGET_COMMAND,
        APPEND_TARGET_SOURCES
    }

    data class CMakeTargetCommand(
        val commandName: String,
        val targetName: String,
        val commandStartOffset: Int,
        val openParenOffset: Int,
        val closeParenOffset: Int,
        val existingTokens: List<String>,
        val lineNumber: Int
    ) {
        val displayLabel: String
            get() = "$targetName  [$commandName, line $lineNumber]"
    }

    data class UpdateResult(
        val updatedContent: String,
        val addedFiles: List<String>,
        val skippedDuplicates: List<String>
    )

    private val SUPPORTED_COMMANDS = setOf("add_executable", "add_library", "target_sources")
    private val NON_EDITABLE_FLAGS = setOf("ALIAS", "IMPORTED")
    private val VISIBILITY_KEYWORDS = setOf("PRIVATE", "PUBLIC", "INTERFACE")

    fun parseTargets(content: String): List<CMakeTargetCommand> {
        val results = mutableListOf<CMakeTargetCommand>()
        val len = content.length
        var i = 0
        var line = 1

        while (i < len) {
            val c = content[i]

            // Skip line comments
            if (c == '#') {
                while (i < len && content[i] != '\n') i++
                continue
            }

            // Skip quoted strings
            if (c == '"') {
                i++
                while (i < len) {
                    if (content[i] == '\\' && i + 1 < len) {
                        i += 2
                        continue
                    }
                    if (content[i] == '\n') line++
                    if (content[i] == '"') {
                        i++
                        break
                    }
                    i++
                }
                continue
            }

            if (c == '\n') {
                line++
                i++
                continue
            }

            if (isIdentStart(c)) {
                val cmdStart = i
                val cmdLine = line
                while (i < len && isIdentPart(content[i])) i++
                val cmdName = content.substring(cmdStart, i)
                val lowerCmd = cmdName.lowercase()

                // Skip horizontal spaces before '('
                var p = i
                while (p < len && (content[p] == ' ' || content[p] == '\t')) p++

                if (lowerCmd in SUPPORTED_COMMANDS && p < len && content[p] == '(') {
                    val openParen = p
                    val closeParen = findMatchingParen(content, openParen)
                    if (closeParen > openParen) {
                        val argSlice = content.substring(openParen + 1, closeParen)
                        val tokens = tokenizeArgs(argSlice)
                        if (tokens.isNotEmpty()) {
                            val targetName = tokens.first()
                            val hasNonEditableFlag = tokens.drop(1).any { it.uppercase() in NON_EDITABLE_FLAGS }
                            if (!hasNonEditableFlag) {
                                results.add(
                                    CMakeTargetCommand(
                                        commandName = lowerCmd,
                                        targetName = targetName,
                                        commandStartOffset = cmdStart,
                                        openParenOffset = openParen,
                                        closeParenOffset = closeParen,
                                        existingTokens = tokens.drop(1),
                                        lineNumber = cmdLine
                                    )
                                )
                            }
                        }
                        // Advance line counter across command body
                        for (k in i..closeParen) {
                            if (content[k] == '\n') line++
                        }
                        i = closeParen + 1
                        continue
                    }
                }
                continue
            }

            i++
        }

        return results
    }

    fun computeRelativeCMakePath(cmakeDir: Path, generatedFile: Path): String {
        val relative = cmakeDir.toAbsolutePath().normalize()
            .relativize(generatedFile.toAbsolutePath().normalize())
        return relative.toString().replace('\\', '/')
    }

    fun isFileAlreadyPresent(target: CMakeTargetCommand, relativePath: String): Boolean {
        val normalized = normalizeToken(relativePath)
        return target.existingTokens.any { normalizeToken(it) == normalized }
    }

    fun computeUpdatedContent(
        content: String,
        target: CMakeTargetCommand,
        filesToAdd: List<String>,
        mode: InsertionMode
    ): UpdateResult {
        val toAdd = mutableListOf<String>()
        val skipped = mutableListOf<String>()

        for (file in filesToAdd) {
            if (isFileAlreadyPresent(target, file)) {
                skipped.add(file)
            } else {
                toAdd.add(file)
            }
        }

        if (toAdd.isEmpty()) {
            return UpdateResult(content, emptyList(), skipped)
        }

        val lineSep = if (content.contains("\r\n")) "\r\n" else "\n"

        val updated = when (mode) {
            InsertionMode.INTO_TARGET_COMMAND -> insertIntoCommand(content, target, toAdd, lineSep)
            InsertionMode.APPEND_TARGET_SOURCES -> appendTargetSources(content, target.targetName, target.closeParenOffset + 1, toAdd, lineSep)
        }

        return UpdateResult(updated, toAdd, skipped)
    }

    fun appendStandaloneTargetSources(
        content: String,
        targetName: String,
        filesToAdd: List<String>
    ): UpdateResult {
        if (filesToAdd.isEmpty()) {
            return UpdateResult(content, emptyList(), emptyList())
        }
        val lineSep = if (content.contains("\r\n")) "\r\n" else "\n"
        val updated = appendTargetSources(content, targetName, content.length, filesToAdd, lineSep)
        return UpdateResult(updated, filesToAdd, emptyList())
    }

    private fun insertIntoCommand(
        content: String,
        target: CMakeTargetCommand,
        filesToAdd: List<String>,
        lineSep: String
    ): String {
        val body = content.substring(target.openParenOffset + 1, target.closeParenOffset)
        val isMultiLine = body.contains('\n')
        val needsVisibility = target.commandName == "target_sources" &&
            target.existingTokens.none { it.uppercase() in VISIBILITY_KEYWORDS }

        val formattedEntries = filesToAdd.map { formatCMakeArg(it) }

        if (!isMultiLine) {
            val prefix = if (needsVisibility) " PRIVATE " else " "
            val insertion = prefix + formattedEntries.joinToString(" ")
            return content.substring(0, target.closeParenOffset) +
                insertion +
                content.substring(target.closeParenOffset)
        }

        val itemIndent = detectItemIndent(content, target)
        val closingLineStart = content.lastIndexOf('\n', target.closeParenOffset - 1).let {
            if (it == -1) 0 else it + 1
        }
        val beforeCloseOnLine = content.substring(closingLineStart, target.closeParenOffset)
        val closingIsOnOwnLine = beforeCloseOnLine.isBlank()

        val sb = StringBuilder()
        if (closingIsOnOwnLine) {
            // Insert before closingLineStart so closing ')' keeps its own indentation
            if (needsVisibility) {
                sb.append(itemIndent).append("PRIVATE").append(lineSep)
            }
            for (entry in formattedEntries) {
                sb.append(itemIndent).append(entry).append(lineSep)
            }
            return content.substring(0, closingLineStart) +
                sb.toString() +
                content.substring(closingLineStart)
        } else {
            // Closing ')' is on the same line as the last argument
            sb.append(lineSep)
            if (needsVisibility) {
                sb.append(itemIndent).append("PRIVATE").append(lineSep)
            }
            for (entry in formattedEntries) {
                sb.append(itemIndent).append(entry).append(lineSep)
            }
            val cmdIndent = detectLineIndent(content, target.commandStartOffset)
            sb.append(cmdIndent)
            return content.substring(0, target.closeParenOffset) +
                sb.toString() +
                content.substring(target.closeParenOffset)
        }
    }

    private fun appendTargetSources(
        content: String,
        targetName: String,
        insertOffset: Int,
        filesToAdd: List<String>,
        lineSep: String
    ): String {
        val before = content.substring(0, insertOffset)
        val after = content.substring(insertOffset)

        val block = buildString {
            if (before.isNotEmpty() && !before.endsWith("\n")) {
                append(lineSep)
            }
            append(lineSep)
            append("target_sources(").append(targetName).append(" PRIVATE").append(lineSep)
            for (file in filesToAdd) {
                append("    ").append(formatCMakeArg(file)).append(lineSep)
            }
            append(")")
            if (after.isEmpty() || !after.startsWith("\n") && !after.startsWith("\r\n")) {
                append(lineSep)
            }
        }

        return before + block + after
    }

    private fun detectItemIndent(content: String, target: CMakeTargetCommand): String {
        val body = content.substring(target.openParenOffset + 1, target.closeParenOffset)
        val lines = body.lines().drop(1)
        for (l in lines) {
            val trimmed = l.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                return l.takeWhile { it == ' ' || it == '\t' }.ifEmpty { "    " }
            }
        }
        return detectLineIndent(content, target.commandStartOffset) + "    "
    }

    private fun detectLineIndent(content: String, offset: Int): String {
        val lineStart = content.lastIndexOf('\n', (offset - 1).coerceAtLeast(0)).let {
            if (it == -1) 0 else it + 1
        }
        var p = lineStart
        while (p < offset && (content[p] == ' ' || content[p] == '\t')) p++
        return content.substring(lineStart, p)
    }

    private fun formatCMakeArg(path: String): String =
        if (path.any { it.isWhitespace() }) "\"$path\"" else path

    private fun normalizeToken(token: String): String =
        token.trim().removeSurrounding("\"").removePrefix("./").replace('\\', '/')

    private fun findMatchingParen(content: String, openParen: Int): Int {
        var depth = 0
        var i = openParen
        val len = content.length
        while (i < len) {
            when (content[i]) {
                '#' -> {
                    while (i < len && content[i] != '\n') i++
                    continue
                }
                '"' -> {
                    i++
                    while (i < len) {
                        if (content[i] == '\\' && i + 1 < len) {
                            i += 2
                            continue
                        }
                        if (content[i] == '"') {
                            i++
                            break
                        }
                        i++
                    }
                    continue
                }
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return -1
    }

    private fun tokenizeArgs(argSlice: String): List<String> {
        val tokens = mutableListOf<String>()
        val len = argSlice.length
        var i = 0
        while (i < len) {
            val c = argSlice[i]
            if (c.isWhitespace()) {
                i++
                continue
            }
            if (c == '#') {
                while (i < len && argSlice[i] != '\n') i++
                continue
            }
            if (c == '"') {
                val start = i
                i++
                while (i < len) {
                    if (argSlice[i] == '\\' && i + 1 < len) {
                        i += 2
                        continue
                    }
                    if (argSlice[i] == '"') {
                        i++
                        break
                    }
                    i++
                }
                tokens.add(argSlice.substring(start, i))
                continue
            }
            val start = i
            while (i < len && !argSlice[i].isWhitespace() && argSlice[i] != '#') {
                i++
            }
            tokens.add(argSlice.substring(start, i))
        }
        return tokens
    }

    private fun isIdentStart(c: Char): Boolean = c == '_' || c in 'a'..'z' || c in 'A'..'Z'
    private fun isIdentPart(c: Char): Boolean = isIdentStart(c) || c in '0'..'9'
}
