package com.yyyreal.drogoncsp.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@State(
    name = "com.yyyreal.drogoncsp.settings.DrogonCspSettings",
    storages = [Storage("DrogonCspEnhancer.xml")]
)
class DrogonCspSettings : PersistentStateComponent<DrogonCspSettings.State> {

    data class State(
        var drogonCtlPath: String = "",
        var renameCcToCpp: Boolean = false,
        var namespaceName: String = "",
        var pathToNamespace: Boolean = false,
        var extraArgs: String = "",
        var autoFormatGeneratedFiles: Boolean = true,
        var promptAddToCMake: Boolean = true
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, myState)
    }

    companion object {
        fun getInstance(): DrogonCspSettings =
            ApplicationManager.getApplication().getService(DrogonCspSettings::class.java)
    }
}
