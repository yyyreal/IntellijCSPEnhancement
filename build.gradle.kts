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
            <h3>English</h3>
            <p><strong>Drogon CSP Enhancer</strong> provides accurate editor support and one-click <code>drogon_ctl</code>
            code generation for <a href="https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view">Drogon C++ Server Pages (.csp)</a>
            templates in <strong>CLion</strong> (compatible with both CLion Nova and Classic engines) and other JetBrains IDEs.</p>
            <ul>
              <li><strong>Layered Syntax Highlighting (Zero False Positives)</strong>: HTML + C++ + Drogon CSP highlighting for
                  <code>&lt;%inc%&gt;</code>, <code>&lt;%c++%&gt;</code>, <code>&lt;%view%&gt;</code>, <code>&lt;%layout%&gt;</code>,
                  <code>{% ... %}</code>, <code>[[ ... ]]</code>, <code>[[]]</code>, <code>$$</code>, and <code>@@</code>.</li>
              <li><strong>Context-Aware Completion &amp; Navigation</strong>: Completions for CSP directives, Drogon symbols
                  (<code>@@</code>, <code>$$</code>, <code>HttpViewData</code>, <code>Json::Value</code>), C++ keywords/headers,
                  file-local variables, <code>.csp</code> views (with <code>Ctrl+Click</code>), and HTML.</li>
              <li><strong>HTML-Aware Code Formatting</strong>: Format <code>.csp</code> files (<code>Ctrl+Alt+L</code> / <code>Cmd+Alt+L</code>)
                  following your project's HTML style while keeping embedded C++ and CSP blocks intact.</li>
              <li><strong>Spell Checking</strong>: Typo detection across HTML, C++ comments, strings, identifiers, and view-data keys,
                  bundled with a Drogon dictionary.</li>
              <li><strong>One-Click <code>drogon_ctl</code> Generation</strong>: Generate <code>.h</code> &amp; <code>.cc</code>
                  (optional <code>.cpp</code> rename &amp; namespace flags) alongside the <code>.csp</code> file, auto-format with
                  your project's Code Style / <code>.clang-format</code>, and add them to a confirmed <code>CMakeLists.txt</code> target.</li>
            </ul>
            <h4>Getting Started</h4>
            <ol>
              <li>Install <strong>Drogon CSP Enhancer</strong> and restart your IDE.</li>
              <li>Open any <code>.csp</code> file for immediate highlighting, completion, formatting, and spell checking.</li>
              <li>Configure <code>drogon_ctl</code> in <em>Settings | Tools | Drogon CSP Enhancer</em> (supports <strong>Auto-Detect</strong> &amp; <strong>Test</strong>).</li>
              <li>Right-click a <code>.csp</code> file (or press <code>Ctrl+Alt+Shift+D</code>) and select <strong>Generate Drogon View (C++/H)</strong> to generate, format, and update <code>CMakeLists.txt</code>.</li>
            </ol>

            <hr/>

            <h3>中文</h3>
            <p><strong>Drogon CSP Enhancer</strong> 为 <a href="https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view">Drogon 框架 C++ Server Pages (.csp)</a>
            模板提供精准的编辑器增强与 <code>drogon_ctl</code> 一键生成工作流，专为 <strong>CLion</strong> 打造（全面兼容 CLion Nova 与 Classic 引擎），同时适用于其他 JetBrains IDE。</p>
            <ul>
              <li><strong>精准分层高亮（零误报红线）</strong>：支持 HTML + C++ + Drogon CSP 分层高亮，完整覆盖
                  <code>&lt;%inc%&gt;</code>、<code>&lt;%c++%&gt;</code>、<code>&lt;%view%&gt;</code>、<code>&lt;%layout%&gt;</code>、
                  <code>{% ... %}</code>、<code>[[ ... ]]</code>、<code>[[]]</code>、<code>$$</code> 与 <code>@@</code>。</li>
              <li><strong>智能代码补全与跳转</strong>：支持 CSP 指令、Drogon 上下文符号（<code>@@</code>、<code>$$</code>、<code>HttpViewData</code>、<code>Json::Value</code>）、
                  C++ 关键字与头文件、当前文件局部变量、同工程 <code>.csp</code> 视图/布局（支持 <code>Ctrl+Click</code> 跳转）及原生 HTML 补全。</li>
              <li><strong>HTML 感知代码格式化</strong>：支持在 <code>.csp</code> 中使用 <code>Ctrl+Alt+L</code> / <code>Cmd+Alt+L</code>
                  按工程 HTML 规范自动调整缩进与换行，保持内嵌 C++/CSP 块完整不被破坏。</li>
              <li><strong>拼写检查</strong>：覆盖 HTML、C++ 注释、字符串、标识符与视图数据键，内置 Drogon 专用词典。</li>
              <li><strong>一键 <code>drogon_ctl</code> 生成与 CMake 集成</strong>：在当前 <code>.csp</code> 同目录生成 <code>.h</code> 与 <code>.cc</code>
                  （支持可选重命名为 <code>.cpp</code> 与命名空间参数），按工程代码规范/<code>.clang-format</code> 自动格式化，并确认 Target 后直接写入 <code>CMakeLists.txt</code>。</li>
            </ul>
            <h4>快速上手（Getting Started）</h4>
            <ol>
              <li>安装 <strong>Drogon CSP Enhancer</strong> 并重启 IDE。</li>
              <li>打开任意 <code>.csp</code> 文件，即可直接使用分层高亮、补全、格式化与拼写检查。</li>
              <li>在 <em>Settings | Tools | Drogon CSP Enhancer</em> 中配置 <code>drogon_ctl</code> 路径（支持自动识别与测试）及可选参数。</li>
              <li>在 <code>.csp</code> 编辑器或项目视图右键（或按 <code>Ctrl+Alt+Shift+D</code>）选择 <strong>Generate Drogon View (C++/H)</strong>，一键生成、格式化并添加到 <code>CMakeLists.txt</code>。</li>
            </ol>
        """.trimIndent()

        changeNotes = """
            <h3>1.1.1</h3>
            <ul>
              <li>Added bilingual (English &amp; Chinese) Description and Getting Started directly into plugin metadata (<code>plugin.xml</code>) for JetBrains Marketplace and IDE Plugin Manager.</li>
              <li>在插件元数据（<code>plugin.xml</code>）中补充中英文双语插件简介（Description）与快速上手（Getting Started）。</li>
            </ul>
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
