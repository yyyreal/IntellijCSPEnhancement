# Drogon CSP Enhancer

[![JetBrains Marketplace](https://img.shields.io/badge/JetBrains%20Marketplace-Get%20Plugin-000000?style=for-the-badge&logo=jetbrains&logoColor=white)](https://plugins.jetbrains.com/plugin/37367)

[![Version](https://img.shields.io/jetbrains/plugin/v/37367.svg?label=Marketplace%20Version)](https://plugins.jetbrains.com/plugin/37367)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/37367.svg?label=Downloads)](https://plugins.jetbrains.com/plugin/37367)
[![Rating](https://img.shields.io/jetbrains/plugin/r/rating/37367.svg?label=Rating)](https://plugins.jetbrains.com/plugin/37367)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

An IntelliJ Platform plugin (primarily targeting **CLion**, compatible with both **CLion Nova** and **CLion Classic** engines) that enhances editing and code generation for [Drogon C++ Server Pages (`.csp`)](https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view) files.

## Installation / 安装

- **JetBrains Marketplace (Recommended)**:
  - Open **Settings / Preferences | Plugins | Marketplace** in CLion (or any JetBrains IDE 2024.3+), search for **Drogon CSP Enhancer**, and click **Install**.
  - Or visit the [JetBrains Marketplace Plugin Page](https://plugins.jetbrains.com/plugin/37367).
- **Note**: If another `.csp` plugin (such as *CSP Drogon*) is installed, disable or uninstall it to avoid file-type association conflicts.

## Screenshots / 界面预览

| Syntax Highlighting & Formatting | Code Completion & Spell Checking |
| --- | --- |
| ![Syntax Highlighting & Formatting](docs/screenshots/01-syntax-highlighting-and-formatting.png) | ![Code Completion & Spell Checking](docs/screenshots/02-smart-code-completion-and-spellcheck.png) |

| One-Click `drogon_ctl` & CMake Integration | Settings (`Tools \| Drogon CSP Enhancer`) |
| --- | --- |
| ![One-Click drogon_ctl & CMake](docs/screenshots/03-one-click-drogon-ctl-and-cmake.png) | ![Settings](docs/screenshots/04-settings-drogon-ctl-configuration.png) |

## Features / 主要特性

- **Syntax Highlighting / 代码高亮**: Layered HTML + C++ + Drogon CSP highlighting with customizable color scheme (`Settings | Editor | Color Scheme | Drogon CSP`). Handles `<%inc ... %>`, `<%c++ ... %>`, `<%view ... %>`, `<%layout ... %>`, `{% ... %}`, `[[ ... ]]`, `[[]]`, `$$`, `@@` with zero false-positive errors (including `<%inc #include<json/json.h>%>` and `value="{% configs["KEY"].asString() %}"`).
- **Code Completion / 代码补全**: Context-aware completion for CSP tags, Drogon APIs (`@@`, `$$`, `HttpViewData`, `Json::Value`), C++ keywords/headers, file-local variables, `.csp` view/layout references (with `Ctrl+Click` navigation), and HTML.
- **Code Formatting / 代码格式化**: HTML-aware formatting (`Ctrl+Alt+L` / `Cmd+Alt+L`) and auto-indentation for `.csp` files while keeping embedded C++/CSP blocks intact.
- **Spell Checking / 拼写检查**: Spell checks HTML text, C++ comments, string literals, identifiers, and view-data keys with a bundled Drogon dictionary.
- **One-Click `drogon_ctl` Generation / 一键生成与 CMake 集成**:
  - Configurable `drogon_ctl` path (`Settings | Tools | Drogon CSP Enhancer`) with Auto-Detect and Test buttons.
  - Generates `.h` and `.cc` (optional rename to `.cpp`, optional `-n` / `--path-to-namespace` / extra arguments) in the same directory as the `.csp` file.
  - Automatically formats generated files using the project's active Code Style / `.clang-format`.
  - Prompts you to confirm the target and inserts the generated files directly into `CMakeLists.txt`.

## Embed Widget on Your Website / 在个人网站或文档页嵌入插件卡片

> Note: GitHub strips `<script>` and `<iframe>` tags in `README.md`, so the clickable badges above are used for GitHub. On your own HTML webpage, blog, or docs site, you can embed the official JetBrains Marketplace card or install button:

```html
<!-- Plugin Card -->
<div id="drogon-csp-card"></div>
<script src="https://plugins.jetbrains.com/assets/scripts/mp-widget.js"></script>
<script>
  MarketplaceWidget.setupMarketplaceWidget('card', 37367, '#drogon-csp-card');
</script>

<!-- Install Button -->
<div id="drogon-csp-install"></div>
<script>
  MarketplaceWidget.setupMarketplaceWidget('install', 37367, '#drogon-csp-install');
</script>
```

## Build & Package / 构建与打包

```bash
# Run unit & platform tests
./gradlew test

# Build JetBrains Marketplace distributable zip (build/distributions/drogon-csp-enhancer-1.1.1.zip)
./gradlew buildPlugin
```

> Tip: If you have a local CLion installation, pass `-PlocalIdePath=/path/to/CLion` to build against it directly.

## Publishing Text / 发布文案

Ready-to-use bilingual **Description** and **Getting Started** texts are available in [MARKETPLACE_DESCRIPTION.md](MARKETPLACE_DESCRIPTION.md).

## License

Released under the [MIT License](LICENSE) © 2026 Yangyang Real (`yyyreal`).
