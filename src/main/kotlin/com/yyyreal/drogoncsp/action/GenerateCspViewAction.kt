package com.yyyreal.drogoncsp.action

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.util.ExecUtil
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiManager
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.util.execution.ParametersListUtil
import com.yyyreal.drogoncsp.cmake.AddToCMakeDialog
import com.yyyreal.drogoncsp.cmake.CMakeTargetUpdater
import com.yyyreal.drogoncsp.settings.DrogonCspConfigurable
import com.yyyreal.drogoncsp.settings.DrogonCspSettings
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * One-click action to compile the current `.csp` view via `drogon_ctl create view`,
 * format generated `.h` and `.cc`/`.cpp` files using the project's active code style,
 * and interactively add them to a confirmed `CMakeLists.txt` target.
 */
class GenerateCspViewAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val isCsp = file != null && !file.isDirectory && file.extension.equals("csp", ignoreCase = true)
        e.presentation.isEnabledAndVisible = isCsp
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val cspVirtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        if (!cspVirtualFile.extension.equals("csp", ignoreCase = true)) return

        // Save pending edits before running drogon_ctl
        FileDocumentManager.getInstance().saveAllDocuments()

        val settings = DrogonCspSettings.getInstance().state
        var drogonCtlPath = settings.drogonCtlPath.trim()

        if (drogonCtlPath.isEmpty() || !File(drogonCtlPath).isFile) {
            val choice = Messages.showYesNoDialog(
                project,
                "The path to 'drogon_ctl' is not configured or does not exist.\nWould you like to open Settings to configure it now?",
                "Drogon CSP Enhancer",
                "Open Settings",
                "Cancel",
                Messages.getQuestionIcon()
            )
            if (choice == Messages.YES) {
                ShowSettingsUtil.getInstance().showSettingsDialog(project, DrogonCspConfigurable::class.java)
                drogonCtlPath = DrogonCspSettings.getInstance().state.drogonCtlPath.trim()
                if (drogonCtlPath.isEmpty() || !File(drogonCtlPath).isFile) return
            } else {
                return
            }
        }

        val cspPath = Path.of(cspVirtualFile.path)
        val outputDir = cspPath.parent ?: return
        val baseName = cspVirtualFile.nameWithoutExtension

        val renameToCpp = settings.renameCcToCpp
        val namespaceName = settings.namespaceName.trim()
        val pathToNamespace = settings.pathToNamespace
        val extraArgs = settings.extraArgs.trim()
        val autoFormat = settings.autoFormatGeneratedFiles
        val promptCMake = settings.promptAddToCMake

        ProgressManager.getInstance().run(object : Task.Backgroundable(
            project,
            "Generating Drogon View for ${cspVirtualFile.name}...",
            true
        ) {
            override fun run(indicator: ProgressIndicator) {
                indicator.isIndeterminate = true

                val cmd = buildDrogonCtlCommand(
                    drogonCtlPath = drogonCtlPath,
                    cspFileName = cspVirtualFile.name,
                    outputDir = outputDir,
                    namespaceName = namespaceName,
                    pathToNamespace = pathToNamespace,
                    extraArgs = extraArgs
                )

                val output = try {
                    ExecUtil.execAndGetOutput(cmd, 30_000)
                } catch (ex: Exception) {
                    notify(
                        project,
                        "Failed to run drogon_ctl",
                        ex.message ?: ex.javaClass.simpleName,
                        NotificationType.ERROR
                    )
                    return
                }

                if (output.exitCode != 0) {
                    val details = (output.stderr.ifBlank { output.stdout }).trim()
                        .ifEmpty { "Process exited with code ${output.exitCode}" }
                    notify(project, "drogon_ctl failed", details, NotificationType.ERROR)
                    return
                }

                val headerPath = outputDir.resolve("$baseName.h")
                var sourcePath = outputDir.resolve("$baseName.cc")
                if (!Files.exists(sourcePath) && Files.exists(outputDir.resolve("$baseName.cpp"))) {
                    sourcePath = outputDir.resolve("$baseName.cpp")
                }

                if (renameToCpp && sourcePath.fileName.toString().endsWith(".cc")) {
                    val cppPath = outputDir.resolve("$baseName.cpp")
                    try {
                        Files.move(sourcePath, cppPath, StandardCopyOption.REPLACE_EXISTING)
                        sourcePath = cppPath
                    } catch (ex: Exception) {
                        notify(
                            project,
                            "Warning: could not rename .cc to .cpp",
                            ex.message ?: "File move failed",
                            NotificationType.WARNING
                        )
                    }
                }

                val generatedPaths = listOf(headerPath, sourcePath).filter { Files.exists(it) }
                if (generatedPaths.isEmpty()) {
                    notify(
                        project,
                        "No generated files found",
                        "drogon_ctl succeeded, but expected files ($baseName.h / $baseName.cc) were not found in $outputDir.",
                        NotificationType.WARNING
                    )
                    return
                }

                val lfs = LocalFileSystem.getInstance()
                lfs.refreshNioFiles(listOf(outputDir) + generatedPaths, false, false, null)
                val generatedVirtualFiles = generatedPaths.mapNotNull { lfs.refreshAndFindFileByNioFile(it) }

                ApplicationManager.getApplication().invokeLater {
                    if (project.isDisposed) return@invokeLater

                    // 1. Format generated files using the project's active code style / .clang-format
                    var formattedCount = 0
                    if (autoFormat && generatedVirtualFiles.isNotEmpty()) {
                        formattedCount = formatFiles(project, generatedVirtualFiles)
                    }

                    val fileNamesSummary = generatedPaths.joinToString(", ") { it.fileName.toString() }
                    val formatNote = if (autoFormat && formattedCount > 0) " and formatted" else ""

                    // 2. Prompt to confirm target and update CMakeLists.txt
                    if (promptCMake) {
                        val cmakeFiles = findAncestorCMakeFiles(project, cspVirtualFile.parent)
                        if (cmakeFiles.isNotEmpty()) {
                            val dialog = AddToCMakeDialog(project, cmakeFiles, generatedPaths)
                            if (dialog.showAndGet()) {
                                val selection = dialog.getSelection()
                                if (selection != null && selection.relativeFilesToAdd.isNotEmpty()) {
                                    applyCMakeUpdate(project, selection, fileNamesSummary, formatNote)
                                    return@invokeLater
                                }
                            }
                        } else {
                            notify(
                                project,
                                "Drogon View Generated",
                                "Generated$formatNote: $fileNamesSummary. Remember to add them to your CMakeLists.txt.",
                                NotificationType.INFORMATION
                            )
                            return@invokeLater
                        }
                    }

                    notify(
                        project,
                        "Drogon View Generated",
                        "Generated$formatNote: $fileNamesSummary",
                        NotificationType.INFORMATION
                    )
                }
            }
        })
    }

    private fun formatFiles(project: Project, files: List<VirtualFile>): Int {
        val psiManager = PsiManager.getInstance(project)
        val psiDocManager = PsiDocumentManager.getInstance(project)
        val codeStyleManager = CodeStyleManager.getInstance(project)
        val fileDocManager = FileDocumentManager.getInstance()

        var count = 0
        WriteCommandAction.runWriteCommandAction(project, "Format Generated Drogon View Files", null, {
            for (vf in files) {
                val psiFile = psiManager.findFile(vf) ?: continue
                codeStyleManager.reformat(psiFile)
                psiDocManager.getDocument(psiFile)?.let { doc ->
                    psiDocManager.doPostponedOperationsAndUnblockDocument(doc)
                    fileDocManager.saveDocument(doc)
                }
                count++
            }
        })
        return count
    }

    private fun applyCMakeUpdate(
        project: Project,
        selection: AddToCMakeDialog.Selection,
        fileNamesSummary: String,
        formatNote: String
    ) {
        val cmakeVf = selection.cmakeFile
        val docManager = FileDocumentManager.getInstance()
        val psiDocManager = PsiDocumentManager.getInstance(project)
        val document = docManager.getDocument(cmakeVf)

        val currentText = document?.text ?: runCatching { VfsUtilCore.loadText(cmakeVf) }.getOrNull() ?: return
        val updateResult = if (selection.targetCommand != null) {
            // Re-parse in case document changed slightly
            val freshTargets = CMakeTargetUpdater.parseTargets(currentText)
            val matched = freshTargets.firstOrNull {
                it.targetName == selection.targetCommand.targetName &&
                    it.commandName == selection.targetCommand.commandName &&
                    it.lineNumber == selection.targetCommand.lineNumber
            } ?: selection.targetCommand

            CMakeTargetUpdater.computeUpdatedContent(
                currentText,
                matched,
                selection.relativeFilesToAdd,
                selection.insertionMode
            )
        } else {
            val targetName = selection.customTargetName?.trim().orEmpty()
            if (targetName.isEmpty()) return
            CMakeTargetUpdater.appendStandaloneTargetSources(currentText, targetName, selection.relativeFilesToAdd)
        }

        if (updateResult.addedFiles.isEmpty()) {
            notify(
                project,
                "Drogon View Generated",
                "Generated$formatNote: $fileNamesSummary (already listed in CMakeLists.txt).",
                NotificationType.INFORMATION
            )
            return
        }

        WriteCommandAction.runWriteCommandAction(project, "Add Drogon View Files to CMakeLists.txt", null, {
            if (document != null) {
                document.setText(updateResult.updatedContent)
                psiDocManager.commitDocument(document)
                docManager.saveDocument(document)
            } else {
                cmakeVf.setBinaryContent(updateResult.updatedContent.toByteArray(Charsets.UTF_8))
            }
        })

        val targetLabel = selection.targetCommand?.targetName ?: selection.customTargetName.orEmpty()
        notify(
            project,
            "Drogon View Generated & Added to CMake",
            "Generated$formatNote: $fileNamesSummary. Added ${updateResult.addedFiles.joinToString(", ")} to target '$targetLabel' in ${cmakeVf.name}.",
            NotificationType.INFORMATION
        )
        FileEditorManager.getInstance(project).openFile(cmakeVf, false)
    }

    companion object {
        fun buildDrogonCtlCommand(
            drogonCtlPath: String,
            cspFileName: String,
            outputDir: Path,
            namespaceName: String,
            pathToNamespace: Boolean,
            extraArgs: String
        ): GeneralCommandLine {
            val cmd = GeneralCommandLine(drogonCtlPath)
                .withWorkDirectory(outputDir.toFile())
                .withParameters("create", "view", cspFileName, "-o", outputDir.toAbsolutePath().toString())

            if (pathToNamespace) {
                cmd.addParameter("--path-to-namespace")
            } else if (namespaceName.isNotBlank()) {
                cmd.addParameters("-n", namespaceName)
            }

            if (extraArgs.isNotBlank()) {
                cmd.addParameters(ParametersListUtil.parse(extraArgs))
            }
            return cmd
        }

        fun findAncestorCMakeFiles(project: Project, startDir: VirtualFile?): List<VirtualFile> {
            val found = mutableListOf<VirtualFile>()
            val projectRoot = project.basePath?.let { Path.of(it).toAbsolutePath().normalize() }
            var dir = startDir

            while (dir != null) {
                val cmake = dir.findChild("CMakeLists.txt")
                if (cmake != null && !cmake.isDirectory) {
                    found.add(cmake)
                }
                val currentPath = runCatching { Path.of(dir.path).toAbsolutePath().normalize() }.getOrNull()
                if (projectRoot != null && currentPath == projectRoot) {
                    break
                }
                dir = dir.parent
            }
            return found
        }

        private fun notify(project: Project, title: String, content: String, type: NotificationType) {
            NotificationGroupManager.getInstance()
                .getNotificationGroup("Drogon CSP Enhancer")
                .createNotification(title, content, type)
                .notify(project)
        }
    }
}
