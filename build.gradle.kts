import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    id("java")
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

val localIdePath: String? = providers.gradleProperty("localIdePath").orNull

repositories {
    mavenCentral()
    intellijPlatform {
        releases()
        intellijDependencies()
        marketplace()
        jetbrainsRuntime()
        jetbrainsIdeInstallers()
        if (!System.getProperty("os.name").lowercase().contains("win")) {
            localPlatformArtifacts()
        }
    }

    if (System.getProperty("os.name").lowercase().contains("win")) {
        // Avoid probing all A:..Z: drive letters (which hangs on disconnected Windows network drives)
        val localArtifactsDir = layout.projectDirectory.dir(".intellijPlatform/localPlatformArtifacts").asFile
        val basePath = localArtifactsDir.absolutePath.replace('\\', '/')
        val activeDrives = listOfNotNull(
            projectDir.toPath().root?.toString()?.firstOrNull()?.uppercaseChar(),
            gradle.gradleUserHomeDir.toPath().root?.toString()?.firstOrNull()?.uppercaseChar(),
            localIdePath?.let { File(it).toPath().root?.toString()?.firstOrNull()?.uppercaseChar() }
        ).distinct()

        ivy {
            name = "IntelliJ Platform Local Artifacts"
            url = localArtifactsDir.toURI()
            patternLayout {
                ivy("[revision]/[organization]-[module]-[revision].[ext]")
                activeDrives.forEach { drive ->
                    artifact("file:///$drive:/[artifact]")
                }
            }
            metadataSources {
                ivyDescriptor()
            }
            content {
                includeGroup("bundledModule")
                includeGroup("bundledPlugin")
                includeGroup("localIde")
                includeGroup("localPlugin")
                includeGroup("localJetBrainsRuntime")
            }
        }
    }
}

dependencies {
    intellijPlatform {
        if (localIdePath != null && File(localIdePath).isDirectory) {
            local(localIdePath)
            bundledPlugin("com.intellij.xml")
        } else {
            create(
                providers.gradleProperty("platformType").get(),
                providers.gradleProperty("platformVersion").get()
            )
        }

        testFramework(TestFrameworkType.Platform)
    }

    testImplementation("junit:junit:4.13.2")
}

val currentJdkVersion = JavaVersion.current().majorVersion.toInt().coerceAtLeast(21)

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(currentJdkVersion))
    }
}

kotlin {
    jvmToolchain(currentJdkVersion)
}

intellijPlatform {
    pluginConfiguration {
        id = providers.gradleProperty("pluginId")
        name = providers.gradleProperty("pluginName")
        version = providers.gradleProperty("pluginVersion")

        description = """
            <p><strong>Drogon CSP Enhancer</strong> provides comprehensive editor support and workflow automation for
            <a href="https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view">Drogon C++ Server Pages (.csp)</a>
            templates in CLion (compatible with both CLion Nova and Classic engines) and other JetBrains IDEs.</p>
            <ul>
              <li><strong>Accurate Syntax Highlighting</strong>: Layered HTML + C++ + Drogon CSP highlighting for
                  <code>&lt;%inc%&gt;</code>, <code>&lt;%c++%&gt;</code>, <code>&lt;%view%&gt;</code>,
                  <code>&lt;%layout%&gt;</code>, <code>{% ... %}</code>, <code>[[ ... ]]</code>, <code>$$</code>, and <code>@@</code>,
                  without false-positive HTML/CSP syntax errors.</li>
              <li><strong>Smart Code Completion</strong>: Auto-completion for CSP directives, Drogon context symbols
                  (<code>@@</code>, <code>$$</code>, <code>HttpViewData</code>, <code>Json::Value</code>), C++ keywords, headers,
                  file-local variables, view/layout files, and native HTML.</li>
              <li><strong>HTML-Aware Code Formatting</strong>: Reformat <code>.csp</code> files (<code>Ctrl+Alt+L</code> /
                  <code>Cmd+Alt+L</code>) using your project's HTML indentation &amp; line-wrapping rules while keeping
                  embedded C++ and CSP directives intact.</li>
              <li><strong>Spell Checking</strong>: Integrated typo detection across HTML, C++ comments, strings, identifiers,
                  and view-data keys, bundled with a Drogon dictionary.</li>
              <li><strong>One-Click <code>drogon_ctl</code> Generation</strong>: Generate <code>.h</code> &amp; <code>.cc</code>
                  (or optionally <code>.cpp</code>) next to the current <code>.csp</code> file, automatically format with your project's
                  active code style / <code>.clang-format</code>, and add the generated files to a confirmed <code>CMakeLists.txt</code> target.</li>
            </ul>
        """.trimIndent()

        changeNotes = """
            <h3>1.1.0</h3>
            <ul>
              <li>Added HTML-aware code formatting (<code>Ctrl+Alt+L</code> / <code>Cmd+Alt+L</code>) and auto-indentation
                  for <code>.csp</code> files via <code>TemplateLanguageFormattingModelBuilder</code>, preserving embedded
                  C++ blocks, compact <code>#include&lt;...&gt;</code> directives, and quoted attribute expressions.</li>
            </ul>
            <h3>1.0.0</h3>
            <ul>
              <li>Initial release of Drogon CSP Enhancer.</li>
              <li>Full Drogon CSP lexer, parser, layered HTML+C++ syntax highlighting, and customizable color settings.</li>
              <li>Context-aware code completion, brace matching, commenting, and view/layout file navigation.</li>
              <li>Integrated spell checking with bundled Drogon dictionary.</li>
              <li>One-click <code>drogon_ctl create view</code> runner with optional <code>.cc</code> to <code>.cpp</code> rename,
                  namespace options, automatic project code formatting, and interactive <code>CMakeLists.txt</code> target updater.</li>
            </ul>
        """.trimIndent()

        vendor {
            name = "Yangyang Real"
            email = "c070533@gmail.com"
            url = "https://github.com/yyyreal"
        }

        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }

    buildSearchableOptions = false
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
            freeCompilerArgs.addAll("-Xjsr305=strict")
        }
    }

    test {
        useJUnit()
    }
}
