package com.yyyreal.drogoncsp.cmake

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import java.awt.Dimension
import java.awt.Font
import java.nio.file.Path
import javax.swing.BoxLayout
import javax.swing.DefaultComboBoxModel
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Interactive confirmation dialog allowing the user to pick the CMakeLists.txt file,
 * confirm the CMake target, choose insertion mode, and preview the exact files being added.
 */
class AddToCMakeDialog(
    private val project: Project,
    private val cmakeFiles: List<VirtualFile>,
    private val generatedFiles: List<Path>
) : DialogWrapper(project, true) {

    private lateinit var cmakeFileCombo: ComboBox<CMakeFileItem>
    private lateinit var targetCombo: ComboBox<TargetItem>
    private lateinit var customTargetField: JBTextField
    private lateinit var modeCombo: ComboBox<ModeItem>
    private lateinit var filesPanel: JPanel
    private lateinit var previewArea: JBTextArea

    private val fileCheckBoxes = mutableListOf<Pair<Path, JBCheckBox>>()
    private var currentContent: String = ""

    data class Selection(
        val cmakeFile: VirtualFile,
        val targetCommand: CMakeTargetUpdater.CMakeTargetCommand?,
        val customTargetName: String?,
        val insertionMode: CMakeTargetUpdater.InsertionMode,
        val relativeFilesToAdd: List<String>
    )

    private data class CMakeFileItem(val file: VirtualFile, val label: String) {
        override fun toString(): String = label
    }

    private data class TargetItem(val command: CMakeTargetUpdater.CMakeTargetCommand?, val label: String) {
        override fun toString(): String = label
    }

    private data class ModeItem(val mode: CMakeTargetUpdater.InsertionMode, val label: String) {
        override fun toString(): String = label
    }

    init {
        title = "Add Generated View Files to CMakeLists.txt"
        setOKButtonText("Add to CMakeLists.txt")
        setCancelButtonText("Skip")
        init()
    }

    override fun createCenterPanel(): JComponent {
        val basePath = project.basePath?.let { Path.of(it) }
        val cmakeItems = cmakeFiles.map { vf ->
            val label = basePath?.let {
                try {
                    it.relativize(Path.of(vf.path)).toString().replace('\\', '/')
                } catch (_: Exception) {
                    vf.path
                }
            } ?: vf.path
            CMakeFileItem(vf, label)
        }

        cmakeFileCombo = ComboBox(DefaultComboBoxModel(cmakeItems.toTypedArray()))
        targetCombo = ComboBox()
        customTargetField = JBTextField().apply {
            emptyText.text = "Enter CMake target name (e.g. \${PROJECT_NAME})"
            isVisible = false
        }
        modeCombo = ComboBox(
            DefaultComboBoxModel(
                arrayOf(
                    ModeItem(
                        CMakeTargetUpdater.InsertionMode.INTO_TARGET_COMMAND,
                        "Insert directly into target command (add_executable / add_library / target_sources)"
                    ),
                    ModeItem(
                        CMakeTargetUpdater.InsertionMode.APPEND_TARGET_SOURCES,
                        "Append target_sources(<target> PRIVATE ...) after target"
                    )
                )
            )
        )

        filesPanel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
        }

        previewArea = JBTextArea(8, 60).apply {
            isEditable = false
            font = Font(Font.MONOSPACED, Font.PLAIN, 12)
        }

        cmakeFileCombo.addActionListener { reloadSelectedCMakeFile() }
        targetCombo.addActionListener {
            val selectedTarget = targetCombo.selectedItem as? TargetItem
            val isCustom = selectedTarget?.command == null
            customTargetField.isVisible = isCustom
            modeCombo.isEnabled = !isCustom
            refreshFileCheckBoxes()
            updatePreview()
        }
        modeCombo.addActionListener { updatePreview() }
        customTargetField.document.addDocumentListener(object : javax.swing.event.DocumentListener {
            override fun insertUpdate(e: javax.swing.event.DocumentEvent?) = updatePreview()
            override fun removeUpdate(e: javax.swing.event.DocumentEvent?) = updatePreview()
            override fun changedUpdate(e: javax.swing.event.DocumentEvent?) = updatePreview()
        })

        // Pick first CMakeLists.txt that contains at least one target
        val bestIndex = cmakeItems.indexOfFirst { item ->
            val text = runCatching { VfsUtilCore.loadText(item.file) }.getOrDefault("")
            CMakeTargetUpdater.parseTargets(text).isNotEmpty()
        }.takeIf { it >= 0 } ?: 0
        if (cmakeItems.isNotEmpty()) {
            cmakeFileCombo.selectedIndex = bestIndex
        }

        reloadSelectedCMakeFile()

        val panel = FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("CMakeLists.txt:"), cmakeFileCombo, 1, false)
            .addLabeledComponent(JBLabel("Target:"), targetCombo, 6, false)
            .addComponentToRightColumn(customTargetField, 2)
            .addLabeledComponent(JBLabel("Insert mode:"), modeCombo, 6, false)
            .addLabeledComponent(JBLabel("Files to add:"), filesPanel, 6, false)
            .addLabeledComponent(JBLabel("Preview:"), JBScrollPane(previewArea), 6, true)
            .panel

        panel.preferredSize = Dimension(620, 400)
        return panel
    }

    private fun reloadSelectedCMakeFile() {
        val item = cmakeFileCombo.selectedItem as? CMakeFileItem ?: return
        currentContent = runCatching { VfsUtilCore.loadText(item.file) }.getOrDefault("")
        val targets = CMakeTargetUpdater.parseTargets(currentContent)

        val model = DefaultComboBoxModel<TargetItem>()
        targets.forEach { t -> model.addElement(TargetItem(t, t.displayLabel)) }
        model.addElement(TargetItem(null, "<Custom target name (append target_sources)>"))
        targetCombo.model = model
        targetCombo.selectedIndex = 0

        val isCustom = (targetCombo.selectedItem as? TargetItem)?.command == null
        customTargetField.isVisible = isCustom
        modeCombo.isEnabled = !isCustom

        refreshFileCheckBoxes()
        updatePreview()
    }

    private fun refreshFileCheckBoxes() {
        filesPanel.removeAll()
        fileCheckBoxes.clear()

        val cmakeFile = (cmakeFileCombo.selectedItem as? CMakeFileItem)?.file ?: return
        val cmakeDir = Path.of(cmakeFile.parent.path)
        val selectedTarget = (targetCombo.selectedItem as? TargetItem)?.command

        for (genFile in generatedFiles) {
            val rel = CMakeTargetUpdater.computeRelativeCMakePath(cmakeDir, genFile)
            val alreadyIn = selectedTarget != null && CMakeTargetUpdater.isFileAlreadyPresent(selectedTarget, rel)
            val label = if (alreadyIn) "$rel  (already in target)" else rel
            val cb = JBCheckBox(label, !alreadyIn).apply {
                isEnabled = !alreadyIn
                addActionListener { updatePreview() }
            }
            fileCheckBoxes.add(genFile to cb)
            filesPanel.add(cb)
        }

        filesPanel.revalidate()
        filesPanel.repaint()
    }

    private fun updatePreview() {
        val selection = getSelection()
        if (selection == null) {
            previewArea.text = "Select a target and at least one file to add."
            isOKActionEnabled = false
            return
        }

        if (selection.relativeFilesToAdd.isEmpty()) {
            previewArea.text = "All selected files are already present in the target."
            isOKActionEnabled = false
            return
        }

        val targetCmd = selection.targetCommand
        if (targetCmd != null) {
            val result = CMakeTargetUpdater.computeUpdatedContent(
                currentContent,
                targetCmd,
                selection.relativeFilesToAdd,
                selection.insertionMode
            )
            previewArea.text = extractRelevantSnippet(result.updatedContent, targetCmd.lineNumber)
            isOKActionEnabled = result.addedFiles.isNotEmpty()
        } else {
            val customName = selection.customTargetName?.trim().orEmpty()
            if (customName.isEmpty()) {
                previewArea.text = "Enter a CMake target name above."
                isOKActionEnabled = false
            } else {
                previewArea.text = buildString {
                    append("target_sources(").append(customName).append(" PRIVATE\n")
                    selection.relativeFilesToAdd.forEach { append("    ").append(it).append("\n") }
                    append(")")
                }
                isOKActionEnabled = true
            }
        }
        previewArea.caretPosition = 0
    }

    private fun extractRelevantSnippet(updatedContent: String, startLineOneBased: Int): String {
        val lines = updatedContent.lines()
        val from = (startLineOneBased - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        val to = (from + 20).coerceAtMost(lines.size)
        return lines.subList(from, to).joinToString("\n")
    }

    fun getSelection(): Selection? {
        val cmakeItem = cmakeFileCombo.selectedItem as? CMakeFileItem ?: return null
        val targetItem = targetCombo.selectedItem as? TargetItem ?: return null
        val modeItem = modeCombo.selectedItem as? ModeItem ?: return null
        val cmakeDir = Path.of(cmakeItem.file.parent.path)

        val selectedRelFiles = fileCheckBoxes
            .filter { (_, cb) -> cb.isSelected && cb.isEnabled }
            .map { (path, _) -> CMakeTargetUpdater.computeRelativeCMakePath(cmakeDir, path) }

        return Selection(
            cmakeFile = cmakeItem.file,
            targetCommand = targetItem.command,
            customTargetName = if (targetItem.command == null) customTargetField.text.trim() else null,
            insertionMode = modeItem.mode,
            relativeFilesToAdd = selectedRelFiles
        )
    }
}
