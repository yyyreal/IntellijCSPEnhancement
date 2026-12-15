package com.yyyreal.drogoncsp.settings

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.util.ExecUtil
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.openapi.util.SystemInfo
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.io.File
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

class DrogonCspConfigurable : Configurable {

    private var mainPanel: JPanel? = null
    private lateinit var drogonCtlField: TextFieldWithBrowseButton
    private lateinit var statusLabel: JBLabel
    private lateinit var renameCcToCppCheckBox: JBCheckBox
    private lateinit var namespaceField: JBTextField
    private lateinit var pathToNamespaceCheckBox: JBCheckBox
    private lateinit var extraArgsField: JBTextField
    private lateinit var autoFormatCheckBox: JBCheckBox
    private lateinit var promptCMakeCheckBox: JBCheckBox

    override fun getDisplayName(): String = "Drogon CSP Enhancer"

    override fun createComponent(): JComponent {
        drogonCtlField = TextFieldWithBrowseButton().apply {
            val descriptor = FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor()
                .withTitle("Select drogon_ctl Executable")
                .withDescription("Choose the drogon_ctl (or dg_ctl) executable used to compile .csp views.")
            addBrowseFolderListener(null, descriptor)
        }

        statusLabel = JBLabel(" ")

        val detectButton = JButton("Auto-Detect").apply {
            addActionListener {
                val detected = detectDrogonCtl()
                if (detected != null) {
                    drogonCtlField.text = detected
                    statusLabel.foreground = JBColor(0x1B7F37, 0x6AAB73)
                    statusLabel.text = "Detected: $detected"
                } else {
                    statusLabel.foreground = JBColor.RED
                    statusLabel.text = "Could not find drogon_ctl in PATH or common install locations."
                }
            }
        }

        val testButton = JButton("Test").apply {
            addActionListener {
                val path = drogonCtlField.text.trim()
                if (path.isEmpty()) {
                    statusLabel.foreground = JBColor.RED
                    statusLabel.text = "Please specify the path to drogon_ctl first."
                    return@addActionListener
                }
                testExecutable(path)
            }
        }

        val pathRow = JPanel(BorderLayout(6, 0)).apply {
            add(drogonCtlField, BorderLayout.CENTER)
            val buttons = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply {
                add(detectButton)
                add(testButton)
            }
            add(buttons, BorderLayout.EAST)
        }

        renameCcToCppCheckBox = JBCheckBox("Rename generated .cc file to .cpp (keep native .h + .cc when unchecked)")
        namespaceField = JBTextField().apply {
            emptyText.text = "Optional, e.g. views::admin (passed via -n)"
        }
        pathToNamespaceCheckBox = JBCheckBox("Derive namespace from file path (--path-to-namespace)").apply {
            addActionListener {
                namespaceField.isEnabled = !isSelected
            }
        }
        extraArgsField = JBTextField().apply {
            emptyText.text = "Optional extra CLI arguments for drogon_ctl create view"
        }
        autoFormatCheckBox = JBCheckBox("Automatically format generated .h / .cc (.cpp) files using project code style")
        promptCMakeCheckBox = JBCheckBox("Prompt to confirm CMake target and add generated files to CMakeLists.txt")

        mainPanel = FormBuilder.createFormBuilder()
            .addLabeledComponent(JBLabel("drogon_ctl executable:"), pathRow, 1, false)
            .addComponentToRightColumn(statusLabel, 2)
            .addSeparator(8)
            .addComponent(renameCcToCppCheckBox, 6)
            .addLabeledComponent(JBLabel("Namespace (-n):"), namespaceField, 6, false)
            .addComponent(pathToNamespaceCheckBox, 4)
            .addLabeledComponent(JBLabel("Extra arguments:"), extraArgsField, 6, false)
            .addSeparator(8)
            .addComponent(autoFormatCheckBox, 6)
            .addComponent(promptCMakeCheckBox, 4)
            .addComponentFillVertically(JPanel(), 0)
            .panel

        reset()
        return mainPanel!!
    }

    private fun testExecutable(path: String) {
        try {
            val cmd = GeneralCommandLine(path, "-v")
            val output = ExecUtil.execAndGetOutput(cmd, 5000)
            val firstLine = (output.stdout.ifBlank { output.stderr })
                .lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() }
                ?: "exit code ${output.exitCode}"
            if (output.exitCode == 0) {
                statusLabel.foreground = JBColor(0x1B7F37, 0x6AAB73)
                statusLabel.text = "OK: $firstLine"
            } else {
                statusLabel.foreground = JBColor.RED
                statusLabel.text = "Failed (exit ${output.exitCode}): $firstLine"
            }
        } catch (ex: Exception) {
            statusLabel.foreground = JBColor.RED
            statusLabel.text = "Error: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }

    override fun isModified(): Boolean {
        val state = DrogonCspSettings.getInstance().state
        return drogonCtlField.text.trim() != state.drogonCtlPath ||
            renameCcToCppCheckBox.isSelected != state.renameCcToCpp ||
            namespaceField.text.trim() != state.namespaceName ||
            pathToNamespaceCheckBox.isSelected != state.pathToNamespace ||
            extraArgsField.text.trim() != state.extraArgs ||
            autoFormatCheckBox.isSelected != state.autoFormatGeneratedFiles ||
            promptCMakeCheckBox.isSelected != state.promptAddToCMake
    }

    override fun apply() {
        val state = DrogonCspSettings.getInstance().state
        state.drogonCtlPath = drogonCtlField.text.trim()
        state.renameCcToCpp = renameCcToCppCheckBox.isSelected
        state.namespaceName = namespaceField.text.trim()
        state.pathToNamespace = pathToNamespaceCheckBox.isSelected
        state.extraArgs = extraArgsField.text.trim()
        state.autoFormatGeneratedFiles = autoFormatCheckBox.isSelected
        state.promptAddToCMake = promptCMakeCheckBox.isSelected
    }

    override fun reset() {
        val state = DrogonCspSettings.getInstance().state
        drogonCtlField.text = state.drogonCtlPath
        renameCcToCppCheckBox.isSelected = state.renameCcToCpp
        namespaceField.text = state.namespaceName
        pathToNamespaceCheckBox.isSelected = state.pathToNamespace
        namespaceField.isEnabled = !state.pathToNamespace
        extraArgsField.text = state.extraArgs
        autoFormatCheckBox.isSelected = state.autoFormatGeneratedFiles
        promptCMakeCheckBox.isSelected = state.promptAddToCMake
        statusLabel.text = " "
    }

    override fun disposeUIResources() {
        mainPanel = null
    }

    companion object {
        fun detectDrogonCtl(): String? {
            val names = if (SystemInfo.isWindows) {
                listOf("drogon_ctl.exe", "dg_ctl.exe")
            } else {
                listOf("drogon_ctl", "dg_ctl")
            }

            // 1. Search PATH
            val pathEnv = System.getenv("PATH") ?: ""
            for (dir in pathEnv.split(File.pathSeparatorChar)) {
                if (dir.isBlank()) continue
                for (name in names) {
                    val candidate = File(dir, name)
                    if (candidate.isFile && candidate.canExecute()) {
                        return candidate.absolutePath
                    }
                }
            }

            // 2. Search common installation directories
            val commonDirs = if (SystemInfo.isWindows) {
                listOf(
                    "C:\\vcpkg\\installed\\x64-windows\\tools\\drogon",
                    "D:\\vcpkg\\installed\\x64-windows\\tools\\drogon",
                    "C:\\msys64\\ucrt64\\bin",
                    "C:\\msys64\\mingw64\\bin",
                    "C:\\Program Files\\drogon\\bin"
                )
            } else {
                listOf(
                    "/usr/local/bin",
                    "/usr/bin",
                    "/opt/homebrew/bin"
                )
            }

            for (dir in commonDirs) {
                for (name in names) {
                    val candidate = File(dir, name)
                    if (candidate.isFile) {
                        return candidate.absolutePath
                    }
                }
            }
            return null
        }
    }
}
