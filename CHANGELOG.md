# Changelog

All notable changes to **Drogon CSP Enhancer** follow [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## [1.1.1] - 2026-12-15

### Changed
- Embedded bilingual (English & Chinese) Description and Getting Started directly into `pluginConfiguration.description` (patched into `META-INF/plugin.xml`) so both JetBrains Marketplace and CLion Plugin Manager display English and Chinese documentation.

## [1.1.0] - 2026-12-15

### Added
- HTML-aware code formatting (`Ctrl+Alt+L` / `Cmd+Alt+L`) and auto-indentation for `.csp` files using `TemplateLanguageFormattingModelBuilder`, preserving embedded C++ blocks, compact `#include<...>` directives, and quoted attribute expressions.

## [1.0.0] - 2026-12-15

### Added
- Full Drogon CSP template language support (`.csp`) compatible with CLion Nova, CLion Classic (`243+`), and other JetBrains IDEs.
- Layered HTML + C++ + Drogon CSP syntax highlighting and customizable Color Settings page.
- Accurate lexer & fault-tolerant parser covering `<%inc ... %>`, `<%c++ ... %>`, `<%view ... %>`, `<%layout ... %>`, `{% ... %}`, `[[ ... ]]`, `[[]]`, `$$`, and `@@` with zero false-positive errors on compact includes (`<%inc #include<json/json.h>%>`) and quoted expressions inside HTML attributes (`value="{% configs["KEY"].asString() %}"`).
- Context-aware code completion, brace matching, commenting, and `Ctrl+Click` navigation for `<%view>` / `<%layout>` targets.
- Integrated spell checking with bundled Drogon dictionary.
- Settings page (`Settings | Tools | Drogon CSP Enhancer`) for `drogon_ctl` path (with auto-detect and version test), optional `.cc` -> `.cpp` rename, namespace (`-n` / `--path-to-namespace`), and extra arguments.
- One-click **Generate Drogon View (C++/H)** action (`Ctrl+Alt+Shift+D`) with automatic project code formatting and interactive `CMakeLists.txt` target confirmation & update dialog.
