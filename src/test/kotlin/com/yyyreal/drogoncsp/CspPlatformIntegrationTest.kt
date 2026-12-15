package com.yyyreal.drogoncsp

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.lang.html.HTMLLanguage
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.yyyreal.drogoncsp.lang.CspLanguage

class CspPlatformIntegrationTest : BasePlatformTestCase() {

    fun testUserReportedHtmlAttributeWithNestedQuotesHasNoErrors() {
        val code = """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <body>
            <table>
                <tr>
                    <td rowspan="3">服务器配置</td>
                    <td>上传服务器IP地址</td>
                    <td><label><input type="text" name="UPLOAD_SERVER_IP"
                                      value="{% configs["UPLOAD_SERVER_IP"].asString() %}"></label></td>
                </tr>
            </table>
            </body>
            </html>
        """.trimIndent()

        val psiFile = myFixture.configureByText("server_config.csp", code)
        val cspPsi = psiFile.viewProvider.getPsi(CspLanguage)
        val htmlPsi = psiFile.viewProvider.getPsi(HTMLLanguage.INSTANCE)

        assertNotNull("CSP PSI should exist", cspPsi)
        assertNotNull("HTML PSI should exist", htmlPsi)

        val cspErrors = PsiTreeUtil.findChildrenOfType(cspPsi, PsiErrorElement::class.java)
        val htmlErrors = PsiTreeUtil.findChildrenOfType(htmlPsi, PsiErrorElement::class.java)

        assertTrue("Expected no CSP PSI errors, got: ${cspErrors.map { it.errorDescription }}", cspErrors.isEmpty())
        assertTrue("Expected no HTML PSI errors, got: ${htmlErrors.map { it.errorDescription }}", htmlErrors.isEmpty())

        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue(
            "Expected zero editor ERROR highlights, got: ${highlightErrors.map { it.description }}",
            highlightErrors.isEmpty()
        )
    }

    fun testUserReportedCompactIncIncludeHasNoErrors() {
        val code = """
            <%inc #include<json/json.h>%>

            <!DOCTYPE html>
            <html lang="en">
            <head><title>Test</title></head>
            <body><p>Hello</p></body>
            </html>
        """.trimIndent()

        val psiFile = myFixture.configureByText("inc_compact.csp", code)
        val cspPsi = psiFile.viewProvider.getPsi(CspLanguage)
        val htmlPsi = psiFile.viewProvider.getPsi(HTMLLanguage.INSTANCE)

        val cspErrors = PsiTreeUtil.findChildrenOfType(cspPsi, PsiErrorElement::class.java)
        val htmlErrors = PsiTreeUtil.findChildrenOfType(htmlPsi, PsiErrorElement::class.java)

        assertTrue("Expected no CSP PSI errors, got: ${cspErrors.map { it.errorDescription }}", cspErrors.isEmpty())
        assertTrue("Expected no HTML PSI errors, got: ${htmlErrors.map { it.errorDescription }}", htmlErrors.isEmpty())

        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue(
            "Expected zero editor ERROR highlights, got: ${highlightErrors.map { it.description }}",
            highlightErrors.isEmpty()
        )
    }

    fun testCrossBlockCppControlFlowHasNoErrors() {
        val code = """
            <%inc
            #include <vector>
            #include <string>
            %>
            <%c++
            auto items = @@.get<std::vector<std::string>>("items");
            %>
            <!DOCTYPE html>
            <html lang="en">
            <body>
            <ul>
            <%c++ for (const auto &item : items) { %>
                <li>{% item %}</li>
            <%c++ } %>
            </ul>
            </body>
            </html>
        """.trimIndent()

        myFixture.configureByText("loop_view.csp", code)
        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue(
            "Expected zero editor ERROR highlights, got: ${highlightErrors.map { it.description }}",
            highlightErrors.isEmpty()
        )
    }

    fun testCompletionInsideCppAndExprBlocks() {
        val code = """
            <%c++
            auto myServerConfig = @@.get<Json::Value>("configs");
            %>
            <input value="{% myServer<caret> %}">
        """.trimIndent()

        myFixture.configureByText("complete_var.csp", code)
        val variants = myFixture.completeBasic()
        val lookups = variants?.map { it.lookupString } ?: myFixture.lookupElementStrings.orEmpty()
        assertTrue(
            "Expected file-local variable 'myServerConfig' in completion, got: $lookups",
            "myServerConfig" in lookups || myFixture.file.text.contains("{% myServerConfig %}")
        )
    }

    fun testCompletionAfterDrogonViewDataDot() {
        val code = """
            <%c++
            auto v = @@.<caret>
            %>
        """.trimIndent()

        myFixture.configureByText("complete_viewdata.csp", code)
        myFixture.completeBasic()
        val lookups = myFixture.lookupElementStrings.orEmpty()
        assertTrue("Expected HttpViewData get completion, got: $lookups", lookups.any { it.startsWith("get<") })
        assertTrue("Expected HttpViewData find completion, got: $lookups", lookups.any { it.startsWith("find(") })
    }

    fun testCodeFormattingIndentsHtmlAndPreservesCspBlocks() {
        val unformatted = """
<%inc #include<json/json.h>%>
<!DOCTYPE html>
<html lang="zh-CN">
<body>
<table>
<tr>
<td rowspan="3">服务器配置</td>
<td><label><input type="text" name="UPLOAD_SERVER_IP" value="{% configs["UPLOAD_SERVER_IP"].asString() %}"></label></td>
</tr>
</table>
<ul>
<%c++ for (const auto &item : items) { %>
<li>{% item %}</li>
<%c++ } %>
</ul>
</body>
</html>
        """.trimIndent()

        val psiFile = myFixture.configureByText("format_test.csp", unformatted)
        WriteCommandAction.runWriteCommandAction(project) {
            CodeStyleManager.getInstance(project).reformat(psiFile)
        }

        val formatted = psiFile.text
        // Verify HTML hierarchy indentation was applied
        assertTrue(
            "Expected <tr> to be indented inside <table>, got:\n$formatted",
            formatted.contains("\n    <tr>\n")
        )
        assertTrue(
            "Expected <td> to be indented inside <tr>, got:\n$formatted",
            formatted.contains("\n        <td rowspan=\"3\">服务器配置</td>\n")
        )
        // Verify CSP blocks inside <ul> are indented and preserved intact
        assertTrue(
            "Expected <%c++ ... %> inside <ul> to be indented, got:\n$formatted",
            formatted.contains("\n    <%c++ for (const auto &item : items) { %>\n")
        )
        assertTrue(
            "Expected <li> inside <ul> to be indented, got:\n$formatted",
            formatted.contains("\n    <li>{% item %}</li>\n")
        )
        // Verify compact #include and quoted expression attribute remain completely intact
        assertTrue(formatted.contains("<%inc #include<json/json.h>%>"))
        assertTrue(formatted.contains("""value="{% configs["UPLOAD_SERVER_IP"].asString() %}""""))

        // Verify zero errors after formatting
        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR)
        assertTrue(
            "Expected zero errors after formatting, got: ${highlightErrors.map { it.description }}",
            highlightErrors.isEmpty()
        )
    }
}
