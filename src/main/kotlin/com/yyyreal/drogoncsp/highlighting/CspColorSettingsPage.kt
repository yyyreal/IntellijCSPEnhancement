package com.yyyreal.drogoncsp.highlighting

import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.ColorSettingsPage
import com.yyyreal.drogoncsp.lang.CspIcons
import javax.swing.Icon

class CspColorSettingsPage : ColorSettingsPage {

    override fun getIcon(): Icon = CspIcons.FILE

    override fun getHighlighter(): SyntaxHighlighter = CspSyntaxHighlighter()

    override fun getDemoText(): String = """
        <%inc
        #include<json/json.h>
        #include <vector>
        #include "models/ServerConfig.h"
        %>
        <%layout base_layout.csp %>
        <%c++
        // Fetch configuration map from HttpViewData
        auto configs = @@.get<Json::Value>("configs");
        int port = configs["UPLOAD_SERVER_PORT"].asInt();
        %>
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <title>[[title]]</title>
        </head>
        <body>
            <%view header_bar.csp %>
            <table>
                <tr>
                    <td>Upload Server IP</td>
                    <td>
                        <label>
                            <input type="text" name="UPLOAD_SERVER_IP"
                                   value="{% configs["UPLOAD_SERVER_IP"].asString() %}">
                        </label>
                    </td>
                </tr>
            </table>
            <%c++ if (port > 0) {
                $$ << "<p>Port: " << port << "</p>";
            } %>
            [[]]
        </body>
        </html>
    """.trimIndent()

    override fun getAdditionalHighlightingTagToDescriptorMap(): Map<String, TextAttributesKey>? = null

    override fun getAttributeDescriptors(): Array<AttributesDescriptor> = DESCRIPTORS

    override fun getColorDescriptors(): Array<ColorDescriptor> = ColorDescriptor.EMPTY_ARRAY

    override fun getDisplayName(): String = "Drogon CSP"

    companion object {
        private val DESCRIPTORS = arrayOf(
            AttributesDescriptor("CSP//Tag delimiters (<%...%>, {%...%}, [[...]])", CspSyntaxHighlighter.TAG_DELIMITER),
            AttributesDescriptor("CSP//Drogon special symbols ($$, @@)", CspSyntaxHighlighter.DROGON_SPECIAL),
            AttributesDescriptor("CSP//View / layout target", CspSyntaxHighlighter.VIEW_REFERENCE),
            AttributesDescriptor("CSP//View data key ([[key]])", CspSyntaxHighlighter.VIEW_DATA_KEY),
            AttributesDescriptor("C++//Preprocessor directive", CspSyntaxHighlighter.PREPROCESSOR),
            AttributesDescriptor("C++//Header file name", CspSyntaxHighlighter.HEADER_NAME),
            AttributesDescriptor("C++//Keyword", CspSyntaxHighlighter.KEYWORD),
            AttributesDescriptor("C++//Built-in type", CspSyntaxHighlighter.TYPE),
            AttributesDescriptor("C++//Identifier", CspSyntaxHighlighter.IDENTIFIER),
            AttributesDescriptor("C++//Number", CspSyntaxHighlighter.NUMBER),
            AttributesDescriptor("C++//String / character literal", CspSyntaxHighlighter.STRING),
            AttributesDescriptor("C++//Line comment", CspSyntaxHighlighter.LINE_COMMENT),
            AttributesDescriptor("C++//Block comment", CspSyntaxHighlighter.BLOCK_COMMENT),
            AttributesDescriptor("C++//Operator", CspSyntaxHighlighter.OPERATOR),
            AttributesDescriptor("C++//Braces", CspSyntaxHighlighter.BRACES),
            AttributesDescriptor("C++//Parentheses", CspSyntaxHighlighter.PARENTHESES),
            AttributesDescriptor("C++//Brackets", CspSyntaxHighlighter.BRACKETS),
            AttributesDescriptor("C++//Semicolon", CspSyntaxHighlighter.SEMICOLON),
            AttributesDescriptor("C++//Comma", CspSyntaxHighlighter.COMMA),
            AttributesDescriptor("C++//Dot", CspSyntaxHighlighter.DOT)
        )
    }
}
