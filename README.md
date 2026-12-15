# Drogon CSP Enhancer

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Version](https://img.shields.io/badge/version-1.1.1-brightgreen.svg)](CHANGELOG.md)

An IntelliJ Platform plugin (primarily targeting **CLion**, compatible with both **CLion Nova** and **CLion Classic** engines) that enhances editing and code generation for [Drogon C++ Server Pages (`.csp`)](https://drogonframework.github.io/drogon-docs/#/ENG/ENG-06-View?id=view) files.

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
