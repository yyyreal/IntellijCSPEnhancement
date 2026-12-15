package com.yyyreal.drogoncsp.lang.lexer

import com.intellij.psi.tree.IElementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CspLexerTest {

    private fun tokenize(input: String): List<Pair<IElementType, String>> {
        val lexer = CspLexer()
        lexer.start(input)
        val tokens = mutableListOf<Pair<IElementType, String>>()
        while (lexer.tokenType != null) {
            tokens.add(lexer.tokenType!! to lexer.tokenText)
            lexer.advance()
        }
        return tokens
    }

    @Test
    fun `lexes compact inc include without spaces around angle brackets or closing tag`() {
        val input = "<%inc #include<json/json.h>%>\n<!DOCTYPE html>"
        val tokens = tokenize(input)

        val nonWs = tokens.filter { it.first != com.intellij.psi.TokenType.WHITE_SPACE }
        assertEquals(CspTokenTypes.INC_START, nonWs[0].first)
        assertEquals("<%inc", nonWs[0].second)

        assertEquals(CspTokenTypes.CPP_PREPROCESSOR, nonWs[1].first)
        assertEquals("#include", nonWs[1].second)

        assertEquals(CspTokenTypes.CPP_HEADER_NAME, nonWs[2].first)
        assertEquals("<json/json.h>", nonWs[2].second)

        assertEquals(CspTokenTypes.TAG_END, nonWs[3].first)
        assertEquals("%>", nonWs[3].second)

        assertEquals(CspTokenTypes.HTML_TEMPLATE_DATA, nonWs[4].first)
        assertEquals("\n<!DOCTYPE html>", nonWs[4].second)
    }

    @Test
    fun `lexes expression with double-quoted string inside HTML attribute value`() {
        val input = """
            <tr>
                <td rowspan="3">服务器配置</td>
                <td>上传服务器IP地址</td>
                <td><label><input type="text" name="UPLOAD_SERVER_IP"
                                  value="{% configs["UPLOAD_SERVER_IP"].asString() %}"></label></td>
            </tr>
        """.trimIndent()

        val tokens = tokenize(input)
        val htmlChunks = tokens.filter { it.first == CspTokenTypes.HTML_TEMPLATE_DATA }.joinToString("") { it.second }

        // The HTML layer must see value="" with no leaked inner quotes
        assertTrue(htmlChunks.contains("""value="""""))
        assertFalse(htmlChunks.contains("configs"))
        assertFalse(htmlChunks.contains("asString"))

        // Inside {% ... %}, "UPLOAD_SERVER_IP" is a C++ string token
        assertTrue(tokens.any { it.first == CspTokenTypes.EXPR_START && it.second == "{%" })
        assertTrue(tokens.any { it.first == CspTokenTypes.CPP_STRING && it.second == "\"UPLOAD_SERVER_IP\"" })
        assertTrue(tokens.any { it.first == CspTokenTypes.EXPR_END && it.second == "%}" })
    }

    @Test
    fun `lexes all drogon directives special symbols comments and placeholders`() {
        val input = """
            <%layout base_layout.csp %>
            <%view header.csp %>
            <%c++
                // inline comment %>
            <%c++
                auto title = @@.get<std::string>("title");
                $$ << title;
            %>
            <h1>[[title]]</h1>
            <main>[[]]</main>
        """.trimIndent()

        val tokens = tokenize(input)

        assertTrue(tokens.any { it.first == CspTokenTypes.LAYOUT_START })
        assertTrue(tokens.any { it.first == CspTokenTypes.VIEW_REFERENCE && it.second == "base_layout.csp" })
        assertTrue(tokens.any { it.first == CspTokenTypes.VIEW_START })
        assertTrue(tokens.any { it.first == CspTokenTypes.VIEW_REFERENCE && it.second == "header.csp" })
        assertTrue(tokens.any { it.first == CspTokenTypes.CPP_LINE_COMMENT && it.second.contains("inline comment") })
        assertTrue(tokens.any { it.first == CspTokenTypes.DROGON_VIEW_DATA && it.second == "@@" })
        assertTrue(tokens.any { it.first == CspTokenTypes.DROGON_STREAM && it.second == "$$" })
        assertTrue(tokens.any { it.first == CspTokenTypes.VIEW_DATA_KEY && it.second == "title" })
        assertEquals(2, tokens.count { it.first == CspTokenTypes.VIEW_DATA_START })
        assertEquals(2, tokens.count { it.first == CspTokenTypes.VIEW_DATA_END })
    }
}
