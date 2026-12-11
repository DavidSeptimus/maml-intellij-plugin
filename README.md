## MAML IntelliJ Plugin

![Build](https://github.com/DavidSeptimus/maml-intellij-plugin/workflows/Build/badge.svg)
[![codecov](https://codecov.io/gh/DavidSeptimus/maml-intellij-plugin/branch/main/graph/badge.svg)](https://codecov.io/gh/DavidSeptimus/maml-intellij-plugin)
[![Version](https://img.shields.io/jetbrains/plugin/v/28634-maml.svg)](https://plugins.jetbrains.com/plugin/28634-maml)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/28634-maml.svg)](https://plugins.jetbrains.com/plugin/28634-maml)

## Description

<!-- Plugin description -->
A plugin for JetBrains IDEs providing comprehensive language support for MAML (Minimal Abstract Markup Language) files.

### Core Features
- Syntax Highlighting
- Code Formatting
- Code Intelligence with JSON Schema support
- Code Inspections for schema compliance and common issues
- Refactoring support including smart key renaming and string conversions
- Structure View for easy navigation
- Editor enhancements like smart quotes, brace matching, and block commenting
- Customizable settings for folding, inspections, and color schemes

<!-- Plugin description end -->

<img alt="Syntax highlighting, folding and the structure view" src="docs/marketplace/out/01-overview.png" width="800"/>

<img alt="An invalid value with its error message and quick fix" src="docs/marketplace/out/02-errors.png" width="800"/>

<img alt="JSON Schema completion and a schema warning" src="docs/marketplace/out/03-json-schema.png" width="800"/>

<img alt="Renaming a key in each array item" src="docs/marketplace/out/04-rename.png" width="800"/>

<img alt="Copy Reference and Copy mx Query in the editor menu" src="docs/marketplace/out/05-copy-paths.png" width="800"/>

<img alt="MAML code style settings" src="docs/marketplace/out/06-formatting.png" width="800"/>

## Features

### Syntax Highlighting

- Full syntax highlighting for MAML syntax
- Smart error recovery to help pipoint syntax mistakes and provide improved error messages

### Code Formatting

- Configurable code style settings based on IntellIJ's JSON code style settings
- Options for tabs vs spaces, indentation size, spaces around colons and commas
- Wrapping options for arrays and objects
- Preservation of blank lines and trailing commas
- Comment formatting options
- Smart comma removal
- Additional common formatting options

### Code Intelligence

- **JSON Schema Support**: Automatic schema-based completions and validation
- **Documentation**: Inline documentation from JSON schemas
- **Code Folding**: Collapse and expand objects, arrays, multiline strings, and unicode escape sequences
- **URL and File Path Recognition**: Clickable links for URLs and file paths
- **Code Completion**: Context-aware suggestions for keys and keyword values (`true`, `false`, `null`)

### Inspections

- Schema compliance validation
- Duplicate key detection with quick fixes
- Invalid escape sequence detection
- Invalid identifier key validation

### Refactoring

- **Smart Key Renaming**: Rename keys  with automatic detection of duplicate key conflicts
- **String Conversions**: Convert between single-line and multiline strings

### Structure View

- Hierarchical view of MAML document structure
- Visual icons for objects, arrays, and properties
- Quick navigation to elements

### Editor Features

- Smart quote handling for strings
- Brace matching and auto-completion
- Block commenting with `#`
- Reference support for file paths and URLs
- Color picker gutter icon for hex, rgb, and rgba color values

### Settings

- Code folding preferences, including preview lengths (Editor > General > Code Folding)
- Toggle inspections on/off
- Customizable color scheme for syntax elements

## MAML Language Overview

MAML is a JSON-like configuration format with a cleaner syntax:

```maml
{
  project: "MAML"
  tags: [
    "minimal"
    "readable"
  ]

  # A simple nested object
  spec: {
    version: 1
    author: "Anton Medvedev"
  }

  # Array of objects
  examples: [
    { name: "JSON", born: 2001 }
    { name: "MAML", born: 2025 }    
  ]

  notes: """
This is a multiline strings.
Keeps formatting as-is.
"""
}
```

## Known limitations

- A character that MAML does not allow, glued onto a number, keyword or quoted string with no space between them
  (`{ a: 1😂 }`, `{ "k"😂: 1 }`), is reported as a missing separator or colon at that character, not as an invalid
  value or key across the whole word.
- Very deep nesting, past about 120 nested objects or about 75 levels of objects holding arrays, reaches the
  parser's recursion limit: the parser stops there and reports the rest of the file as unexpected.

## Installation

1. Download the plugin from the JetBrains Marketplace
2. Install via: **Settings** → **Plugins** → **Marketplace** → Search for "MAML"

## Development

### Building the Plugin

```bash
# Build the plugin
./gradlew buildPlugin

# Run the plugin in a sandbox IDE
./gradlew runIde

# Run tests
./gradlew test

# Verify plugin compatibility
./gradlew verifyPlugin
```

CI does not run the IntelliJ Plugin Verifier on pull requests or pushes. Run `./gradlew verifyPlugin` locally
before a release. To create a release draft, run the Build workflow by hand on `main` from the Actions tab
(**Run workflow**): that run also verifies the plugin, and the draft is created only if verification passes.
The draft's tag points at the commit that run verified. Pushes to `main` do not update the draft, so to release
newer commits, run the workflow again before you publish.

### Project Structure

```
src/main/
├── kotlin/com/davidseptimus/maml/
│   ├── lang/               # Language core (parser, lexer, PSI)
│   ├── highlighting/       # Syntax highlighting
│   ├── editor/            # Editor features (folding, commenting)
│   ├── annotators/        # Error highlighting
│   ├── inspections/       # Code inspections
│   ├── intentions/        # Quick fixes and intentions
│   ├── refactoring/       # Rename and refactoring support
│   ├── structure/         # Structure view
│   ├── json/              # JSON Schema integration
│   └── settings/          # Plugin settings
└── resources/
    └── META-INF/plugin.xml
```

### Grammar Files

- **Parser**: `src/main/kotlin/com/davidseptimus/maml/lang/MamlParser.bnf`
- **Lexer**: `src/main/kotlin/com/davidseptimus/maml/lang/MamlLexer.flex`

After modifying the grammar, regenerate the parser using IntelliJ's **Generate Parser Code** action.
