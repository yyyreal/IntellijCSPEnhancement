package com.yyyreal.drogoncsp.spellcheck

import com.intellij.spellchecker.BundledDictionaryProvider

class DrogonBundledDictionaryProvider : BundledDictionaryProvider {
    override fun getBundledDictionaries(): Array<String> = arrayOf("/dictionaries/drogon.dic")
}
