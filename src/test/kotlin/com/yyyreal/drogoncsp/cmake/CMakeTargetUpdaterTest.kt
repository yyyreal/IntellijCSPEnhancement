package com.yyyreal.drogoncsp.cmake

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Path

class CMakeTargetUpdaterTest {

    @Test
    fun `parses executable library and target_sources while skipping alias and comments`() {
        val cmake = """
            cmake_minimum_required(VERSION 3.20)
            project(demo)
            # add_executable(commented_out main.cc)

            add_executable(demo_app
                src/main.cc
            )

            add_library(demo_lib STATIC
                src/helper.cc
            )

            add_library(demo::lib ALIAS demo_lib)

            target_sources(demo_app PRIVATE
                src/extra.cc
            )
        """.trimIndent()

        val targets = CMakeTargetUpdater.parseTargets(cmake)
        assertEquals(3, targets.size)
        assertEquals("demo_app", targets[0].targetName)
        assertEquals("add_executable", targets[0].commandName)
        assertEquals("demo_lib", targets[1].targetName)
        assertEquals("add_library", targets[1].commandName)
        assertEquals("demo_app", targets[2].targetName)
        assertEquals("target_sources", targets[2].commandName)
    }

    @Test
    fun `inserts generated files into multiline target preserving indentation and skipping duplicates`() {
        val cmake = """
            add_executable(demo_app
                src/main.cc
                views/ConfigView.h
            )
        """.trimIndent()

        val target = CMakeTargetUpdater.parseTargets(cmake).single()
        val result = CMakeTargetUpdater.computeUpdatedContent(
            cmake,
            target,
            listOf("views/ConfigView.h", "views/ConfigView.cc"),
            CMakeTargetUpdater.InsertionMode.INTO_TARGET_COMMAND
        )

        assertEquals(listOf("views/ConfigView.cc"), result.addedFiles)
        assertEquals(listOf("views/ConfigView.h"), result.skippedDuplicates)
        assertTrue(result.updatedContent.contains("    views/ConfigView.cc\n)"))
        assertEquals(1, Regex("views/ConfigView\\.h").findAll(result.updatedContent).count())
    }

    @Test
    fun `appends target_sources block after selected target`() {
        val cmake = "add_executable(server main.cc)\n"
        val target = CMakeTargetUpdater.parseTargets(cmake).single()

        val result = CMakeTargetUpdater.computeUpdatedContent(
            cmake,
            target,
            listOf("views/Home.h", "views/Home.cpp"),
            CMakeTargetUpdater.InsertionMode.APPEND_TARGET_SOURCES
        )

        assertEquals(2, result.addedFiles.size)
        assertTrue(result.updatedContent.contains("target_sources(server PRIVATE"))
        assertTrue(result.updatedContent.contains("    views/Home.h"))
        assertTrue(result.updatedContent.contains("    views/Home.cpp"))
    }

    @Test
    fun `computes forward-slash relative path for CMake`() {
        val cmakeDir = Path.of("C:/project/demo")
        val genFile = Path.of("C:/project/demo/views/admin/Config.cc")
        val rel = CMakeTargetUpdater.computeRelativeCMakePath(cmakeDir, genFile)
        assertEquals("views/admin/Config.cc", rel)
        assertFalse(rel.contains('\\'))
    }
}
