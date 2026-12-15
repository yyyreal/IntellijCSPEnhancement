# JetBrains Marketplace Listing (EN / 中文)

---

## English

### Description

**Drogon CSP Enhancer** brings accurate editor support and one-click `drogon_ctl` code generation for [Drogon C++ Server Pages (`.csp`)](https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view) templates in **CLion** (compatible with both **CLion Nova** and **CLion Classic** engines) and other JetBrains IDEs.

**Key Features:**
- **Layered Syntax Highlighting (Zero False Positives)**: Full HTML + C++ + Drogon CSP highlighting for `<%inc ... %>`, `<%c++ ... %>`, `<%view ... %>`, `<%layout ... %>`, `{% ... %}`, `[[ ... ]]`, `[[]]`, `$$`, and `@@` — properly handling edge cases such as `#include<json/json.h>` without spaces, quoted C++ strings inside HTML attributes (`value="{% configs["KEY"].asString() %}"`), and cross-block C++ control flow.
- **Context-Aware Code Completion**: Completions for CSP directives, Drogon symbols (`@@`, `$$`, `HttpViewData`, `Json::Value` methods), C++ keywords and headers, file-local C++ variables, `.csp` view/layout files (with `Ctrl+Click` navigation), and native HTML.
- **HTML-Aware Code Formatting**: Format `.csp` files (`Ctrl+Alt+L` / `Cmd+Alt+L`) using your project's HTML indentation and line-wrapping style while keeping embedded C++/CSP blocks intact.
- **Spell Checking**: Integrated typo checking across HTML, C++ comments, string literals, identifiers, and view-data keys, bundled with a Drogon terminology dictionary.
- **One-Click `drogon_ctl` View Generation**: Compile the current `.csp` file to `.h` and `.cc` (with optional `.cpp` rename and `-n` / `--path-to-namespace` flags) in the same directory, automatically format generated files using your project's active Code Style / `.clang-format`, and confirm a target to insert them directly into `CMakeLists.txt`.

### Getting Started

1. **Install** **Drogon CSP Enhancer** from JetBrains Marketplace (or via *Settings | Plugins | Install Plugin from Disk...*) and restart your IDE.
2. **Open any `.csp` file** to immediately get layered HTML/C++ highlighting, code completion, navigation, and spell checking.
3. **Configure `drogon_ctl`**: Open **Settings / Preferences | Tools | Drogon CSP Enhancer**, set (or **Auto-Detect**) the path to `drogon_ctl`, and optionally enable `.cc` -> `.cpp` renaming or namespace flags.
4. **Generate C++ View Files**: Right-click a `.csp` file in the Editor or Project View (or press `Ctrl+Alt+Shift+D`) and choose **Generate Drogon View (C++/H)**. The plugin generates the files alongside the `.csp` template, formats them according to your project's code style, and prompts you to confirm the target to update `CMakeLists.txt`.

---

## 中文

### Description（插件简介）

**Drogon CSP Enhancer** 为 [Drogon 框架的 C++ Server Pages (`.csp`)](https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view) 模板提供精准的编辑器增强与一键生成工作流，专为 **CLion** 打造（全面兼容 **CLion Nova** 与 **Classic** 引擎），同时适用于其他 JetBrains IDE。

**核心功能：**
- **精准分层代码高亮（零误报红线）**：原生支持 HTML + C++ + Drogon CSP 分层高亮，完整覆盖 `<%inc ... %>`、`<%c++ ... %>`、`<%view ... %>`、`<%layout ... %>`、`{% ... %}`、`[[ ... ]]`、`[[]]`、`$$` 与 `@@`；彻底解决 `<%inc #include<json/json.h>%>`、HTML 属性内嵌带引号表达式 `value="{% configs["KEY"].asString() %}"` 以及跨块 C++ 控制流被误报红线的问题。
- **上下文代码补全**：支持 CSP 模板标签、Drogon 常用符号（`@@`、`$$`、`HttpViewData`、`Json::Value` 成员）、C++ 关键字与头文件、当前文件 C++ 局部变量、同工程 `.csp` 视图/布局文件（支持 `Ctrl+Click` 跳转）及原生 HTML 补全。
- **HTML 感知代码格式化**：支持在 `.csp` 编辑器中使用 `Ctrl+Alt+L` / `Cmd+Alt+L` 按工程 HTML 规范自动调整缩进与换行，同时保持内嵌 C++/CSP 块完整不被破坏。
- **拼写检查**：支持 HTML 文本、C++ 注释、字符串、标识符与视图数据键的拼写检查，内置 Drogon 常用词典避免误报。
- **一键 `drogon_ctl` 生成、格式化与 CMake 集成**：在当前 `.csp` 同目录下生成 `.h` 与 `.cc` 文件（支持可选重命名为 `.cpp`、配置 `-n` 命名空间或 `--path-to-namespace`），自动按当前工程的代码格式规范（含 `.clang-format`）完成格式化，并弹窗让用户确认目标 Target 后直接写入 `CMakeLists.txt`。

### Getting Started（快速上手）

1. **安装插件**：在 JetBrains Marketplace 搜索安装 **Drogon CSP Enhancer**（或通过 *Settings | Plugins | Install Plugin from Disk...* 选择插件 `.zip` 包），重启 IDE。
2. **直接编辑 `.csp` 文件**：打开任意 `.csp` 视图文件，即可体验分层高亮、智能补全、视图跳转与拼写检查。
3. **配置 `drogon_ctl` 路径**：打开 **Settings | Tools | Drogon CSP Enhancer**，指定或点击 **Auto-Detect** 自动识别 `drogon_ctl` 可执行文件路径，按需勾选 `.cc` 重命名为 `.cpp` 或设置命名空间参数。
4. **一键生成并加入 CMake**：在 `.csp` 编辑器或项目目录右键（或使用快捷键 `Ctrl+Alt+Shift+D`）点击 **Generate Drogon View (C++/H)**，插件将在同目录生成并自动格式化 `.h`/`.cc`（`.cpp`）文件，随后弹窗确认 Target 并直接添加到 `CMakeLists.txt`。
