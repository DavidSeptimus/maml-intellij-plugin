<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# MAML IntelliJ Plugin Changelog

## [Unreleased]

## [1.0.1] - 2026-12-11

### Fixed

- The MAML code style settings showed each quote twice in three option names. `After ''#'' in comments` on the Wrapping and Braces tab now reads `After '#' in comments`, and `Before '':''` and `After '':''` on the Spaces tab now read `Before ':'` and `After ':'`.
- The examples in the descriptions of the "Duplicate keys in object" and "JSON schema compliance" inspections used `//` comments, which MAML does not have. They now use `#`.
- The plugin description says "JetBrains IDEs" instead of "JetBrains IDE's".

## [1.0.0] - 2026-12-11

### Added

- Find Usages (Alt+F7) and usage highlighting for keys. They find the keys at the same path in the same file, with any array index, however each name is spelled (`id`, `"id"`, `"i\u{64}"`). Keys in or under a key typed without its colon are left out, as they are from rename.
- In-place rename of keys. Inside quotes, what you type is MAML text, so `\"` means a quote. A key written with escapes opens the rename dialog instead.
- Copy Reference copies a key's path in the JSON plugin's format, such as `server.ports[0].name`, or `$[0].id` in a file whose root is an array. A name that MAML would need to quote is written in brackets as a quoted string, so `{ "a.b": { c: 1 } }` gives `$["a.b"].c`, not `a.b.c`. There is no path in a value that only error recovery placed, or in or under an invalid key, a key without its colon or a key whose name is not known.
- Copy mx Query, in the Edit menu and the editor's context menus, copies the same path as a query for the [mx](https://www.npmjs.com/package/mx) command line tool: `.server.ports[0].name`, or `.[0].id` for a root array. A name that is not a plain identifier (letters, digits and `_`, not starting with a digit), or is `true`, `false` or `null`, is written jq-style: `.["a.b"].c`. Where there is no path, it copies the file name and line, as Copy JSON Pointer does.
- Strings that look like file paths (`"config/app.json"`, `"settings.json"`) link to the file: Ctrl+click opens it, and completion inside the string offers files. URLs in strings open in the browser.
- The duplicate-key inspection offers "Navigate to duplicates".

### Changed

- Requires IntelliJ-based IDEs 2025.3 (build 253) or later. On 2025.1 and 2025.2, 0.7.4 stays installed and gets no further updates.
- **Breaking:** raw strings (`"""..."""`) have no escapes, as the MAML spec says. `\"""` inside a raw string used to stand for three quotes. It now ends the raw string, and the rest of that value reports errors. To put three quotes in a value, use a quoted string: `"say \"\"\"hi\"\"\""`.
- JSON Schema problems are now warnings instead of errors. To see them as errors again, change the severity of Settings > Editor > Inspections > MAML > JSON schema compliance.
- Renaming a key renames only the keys at the same path in the same file, with any array index. Renaming `id` in one item of `[{ id: 1 }, { id: 2 }]` renames both; a `name` key under a different parent keeps its name. Before, every key with that name in the file was renamed.
- Only strings that look like paths link to files: ones that start with `./`, `../`, `/` or, on Windows, a drive, ones that end in a file extension, and `file://` URLs. A slash-separated word such as `"text/html"` links only when its first part (`text`) exists next to the MAML file. A bare name such as `"Dockerfile"` no longer links. A relative path is looked up only next to the MAML file, no longer also in its parent folder. File names match ignoring case where the file system does (macOS, Windows), and on Windows a path that starts with `/` starts at the MAML file's drive.
- The duplicate-key "Rename key" fix renames only the duplicate it was invoked on. It gives the key a free name (`name2`) and lets you edit it. Before, it renamed the first occurrence too and never cleared the error.
- Keys made only of digits (`200: "OK"`) and the keys `true`, `false` and `null` now parse, as the MAML spec allows. Before, everything after such a key dropped out of the structure view, folding and schema validation. "Remove quotes" in the key quoting style now unquotes them, and rename leaves them unquoted.
- The "Unquoted key that is not an identifier" inspection (formerly "Invalid identifier key names", which could never fire) reports number keys with `.` or `+`, such as `1.5` or `1e+5`, and offers to quote them.
- Unquoted keys are now highlighted as keys. The colour settings page has two entries, "Key" for unquoted keys and "Key (quoted)" for quoted keys; quoted keys keep their colour.
- Braces, brackets, commas and colons now use the platform's own colours for those tokens instead of the operator colour. The "Punctuation" parent entry is gone, so a colour set on it no longer applies.
- The structure view shows arrays nested in arrays, labels array items "object" or "array", keeps array items in order when sorted, and shows multiline values on one row.
- Two entries on the same line with no comma between them (`{ a: 1 b: 2 }`) are now a syntax error from the parser, so every feature sees it, not only the editor's highlighting. The "Insert comma" and "Break items onto separate lines" fixes are offered on that error.
- Each syntax error is reported once, with a message that names the expected token (`':' expected, got '}'`). Before, most appeared twice, once in reworded form.
- JSON Schema completion is the platform's own: nested properties, deprecated-property strikeout and default values on insert now work as in JSON and YAML. Keyword and known-key suggestions still appear next to schema suggestions; a known key the schema already offers, or does not allow, is left out.
- JSON Schema quick fixes are the platform's: "Add missing properties" adds every missing property at once, and "Adjust spelling", "Replace with allowed value" and "Remove duplicated items" are now offered. The MAML-specific "Add required property" and "Remove disallowed property" fixes are gone. Like the platform's fix in JSON and YAML, "Add missing properties" reformats the whole file before it adds them.
- Quick documentation from a JSON Schema works on values as well as keys.
- Escape sequences in strings are coloured by the syntax highlighter, so they are coloured in diffs, VCS history and the colour settings preview too, and no longer appear a moment after the rest of the file. Invalid escapes keep their error messages. Escapes in a string that has no closing quote yet are coloured and checked too.
- The folding preview lengths for comments and raw strings moved to Settings > Editor > General > Code Folding, next to the other MAML folding options. The MAML page under Languages & Frameworks is gone. Values you set before are kept.
- Reformat Code on a selection, and reformatting changed lines on save, change nothing outside the selection. Before, key quoting, comma removal, trailing-comma removal and comment spacing rewrote the whole object or array around it.
- "Keep blank lines" now applies between entries written without commas; before, blank lines between them were always kept. Its default is now 2 instead of 0, so blank lines between entries survive a reformat whether or not the entries have commas.
- New inspections "Unnecessarily quoted key" and "Unnecessary commas" report what the formatter's "Remove quotes when safe" and "Remove commas" options would change, with fixes that make the change in one place. Both are on by default at "No highlighting, only fix": the editor marks nothing, Show Context Actions (Alt+Enter) on the key or comma offers the fix, and Code > Inspect Code lists them. Code Cleanup does not apply them.
- The "Unquoted key that is not an identifier" fix shows a preview.
- "Remove quotes when safe" leaves a key without its colon quoted.
- Every tab of the MAML code style has a preview that shows its options. In `.editorconfig`, `ij_maml_space_after_comment_hash` is now written as `any`, `at_least_one` or `exactly_one` instead of a number; a number from an older file is still read.
- **Breaking:** a file without a value is now an error ("Value expected"), as the MAML spec and the other MAML parsers require, unless the file is empty or holds only spaces, tabs and line breaks. Such a file shows no error in the editor or in Code > Inspect Code, so a new or emptied file is not marked while you start writing it. The spec and the other parsers reject an empty document, so this is a deliberate difference from them. A file of only comments has no value and shows the error, as a small mark at the end of the last comment. The error goes away when you type a value.
- **Breaking:** hex digits in a `\u{...}` escape must be uppercase: `\u{263A}` is valid and `\u{263a}` is now an error, as in the other MAML parsers. The "Use uppercase hex digits" fix rewrites the escape. JSON Schema validation reads it as written instead of decoding it, and "Convert to multiline string" is not offered on a string that has one.
- Folding of `\u{...}` escapes stops at an invalid escape, which stays visible. Before, a fold over `\u{1F600}\u{GG}` showed only the valid character and hid the invalid escape.
- A quoted key with an invalid escape sequence has no name. Renaming it is refused, and renaming another key leaves it and the keys under it alone. Find Usages, duplicate-key checks and known-key completion skip it. Before, rename turned the escape into a literal backslash, and `"\u{GG}"` counted as the same key as `"\\u{GG}"`.
- In-place rename of a quoted key refuses a new name with an invalid escape sequence, such as `\u{263a}`. Before, the escape became a literal backslash.
- **Breaking:** a DEL character (U+007F) written as itself inside a quoted string is now an error, as in the other MAML parsers. Like a control character such as a tab, which was already an error, it is reported once, over the character, and the string around it stays a string. "Replace with escape sequence" writes it as `\u{7F}` (or `\t` for a tab). Completion and quick fixes write such characters as escapes.

### Removed

- The `\"""` escape in raw strings (see Changed).
- The MAML page under Settings > Languages & Frameworks. Its options moved to Editor > General > Code Folding.
- The "Punctuation" colour entry.
- The MAML-specific "Add required property" and "Remove disallowed property" schema fixes, replaced by the platform's fixes.

### Fixed

- Completing a known key in a quoted key with no closing quote yet (`"na`) closes the quote and keeps the rest of the line. Before, it deleted everything after the caret on that line, closing braces included.
- A folded raw string that starts with a line break shows its first words, as other raw strings do, instead of `"""..."""`.
- A URL that contains an escape sequence opens its decoded address: `"https://example.org/a\u{20}b"` opens `https://example.org/a%20b`. A string with a space or line break in its text is not a link, even when it starts with a URL.
- A character that MAML does not allow outside quotes, such as an emoji, `§` or the `+` in `+1`, is now marked across the whole word it is part of: "Invalid value '😂'" or "Invalid key 'a😂'". A value that starts with a number or keyword (`1.2.3`) still reports the missing separator at the stray character. Before, the error sat on the space before it, or for an emoji on nothing visible, with only the mark in the scrollbar. The member around an invalid key still parses, and the key gets no name: rename, Find Usages, duplicate-key checks, schema validation and the structure view skip it. "Wrap in quotes" and "Quote key" fix them.
- "Expand contents" with "Remove commas" on, and the "Remove commas" intention, keep a comma next to an incomplete entry; without it, a value could join the entry before it. With "Remove commas" on, "Expand contents" also keeps trailing commas when "Keep trailing commas" is on, as Reformat Code does. "Remove commas" is not offered when no comma can go.
- "Keep blank lines" applies at the top level of the file, between comments and the root value.
- A syntax error no longer hides the rest of the file. After a double comma, a stray character or a bracket that does not belong, the following keys and items still appear in the structure view, folding, schema validation and completion.
- A raw string value with no closing `"""` is reported as an error at its opening quotes, not only at the end of the file.
- Keys with escape sequences (`"a\"b"`) are compared by their decoded name in duplicate-key checks, JSON Schema validation and completion.
- The JSON Schema "remove property" fix now appears for `Property 'x' is not allowed` and no longer leaves a stray comma.
- JSON Schema completion works with the caret on the key of a complete pair.
- Added properties and completed known keys are quoted when the name cannot be written unquoted (`"my key"`, `"$schema"`).
- Unquoted keys now match a JSON Schema `propertyNames` enum.
- The colour settings preview is valid MAML and colours every key and escape sequence.
- Renaming a file that a MAML string refers to updates the string. Before, the rename failed with an error.
- Completion inside a quoted or raw string value (`color: "r"`) offers the JSON Schema's values. Before, it offered nothing.
- Renaming a key keeps the spacing around the other keys it renames.
- Plugin text, including colour settings names, completion type labels, the array item count hint and rename conflicts, can now be translated.
- Changing a MAML option on the Code Folding page no longer unfolds every region you folded by hand in open MAML files.
- The preview of the array item count hint in Settings shows hints instead of marker text.

## [0.7.4] - 2026-06-30

### Removed

- maximum IDE version cap.

## [0.7.3] - 2026-04-11

- Changed default wrapping from "wrap always" to "chop down if long" to preserve short inline objects and arrays
- Updated file type icons and plugin icons to the official MAML mascot from maml.dev

### Fixed

- Fixed formatter wrapping to apply at the item level within objects and arrays, enabling correct behavior for all four
  wrapping modes (do not wrap, wrap if long, chop down if long, wrap always)

## [0.7.2] - 2026-01-25

### Changed

- Added compatibility for platform version `261.*`

## [0.7.1] - 2025-11-11

### Added

- Added option to wrap raw strings in formatter settings
  When `Wrap raw strings` is enabled, raw string key values starting on the same line as the key will be moved to a new
  line with 0 absolute indent.

### Changed

- Changed references to "multiline strings" to "raw strings" throughout the plugin to align with MAML specification
  terminology

### Fixed

- Fixed raw strings being incorrectly indented by the formatter

## [0.7.0] - 2025-11-06

### Added

- Added error annotation and quick-fix for empty raw strings (`""""""`)

### Changed

- Migrated array item count to declarative inlay hints API and disabled it by default

### Fixed

- Fixed incorrect handling of leading newline in raw strings when converting string formats

## [0.6.1] - 2025-10-26

### Changed

- Key completions will no longer suggest the key under caret position if it is the only occurrence in the file
- Migrated code completion settings to common code completion settings page
- Made the parser more resilient to unterminated quoted string keys to enable more precise error reporting and code
  completion
- Key completions will now append a colon if the key is not followed by one already
- Updated plugin icon to match the new MAML logo

### Fixed

- Fixed formatter handling of closing brackets/braces when wrapping is enabled
- Fixed formatter wrapping behavior causing inline comments to be moved to new lines
- Fixed inappropriate completion suggestions for values that have json schema type constraints
- Fixed html entities not being unescaped in completion descriptions
- Fixed extra quotes being added when completing string values

## [0.6.0] - 2025-10-23

### Added

- Added folding for escaped unicode glyphs that can be rendered with the current font
- Added highlighting for escaped triple quotes in raw strings

### Changed

- Marked various classes as `DumbAware` to enable most plugin capabilities during indexing

### Fixed

- Fixed incorrect handling of unicode escape sequences in strings
- Fixed typo in message bundle

### Removed

- Removed unnecessary setting for disabling inlay hints

## [0.5.2] - 2025-10-11

### Fixed

- Fixed error when opening projects due to missing inspection and intention descriptions

## [0.5.1] - 2025-10-10

### Added

- Added `text/maml` MIME type to MAML language registration

### Fixed

- Fixed `.maml` default file extension
- Fixed scratch file creation with MAML language causing errors

## [0.5.0] - 2025-10-05

- Added intentions to condense or expand arrays and objects
- Added quick-fixes to add missing comma or wrap siblings to eliminate the need for a comma

### Fixed

- Fixed handling of missing commas on siblings sharing the same line

## [0.4.0] - 2025-10-05

### Added

- Added formatting option to quote or unquote keys where possible
- Added enter delegate handler to insert and indented new line in empty `{}` and `[]` blocks

### Fixed

- Fixed indentation bug when inserting a new line after a closing `}` or `]`

## [0.3.0] - 2025-10-03

### Added

- Added quick-fix to add missing properties based on JSON Schema
- Added quick-fix to remove disallowed properties based on JSON Schema
- Added placeholder file and plugin icons

### Fixed

- Fixed documentation from JSON Schema not showing in documentation popup

## [0.2.0] - 2025-10-03

### Added

- Comprehensive syntax highlighting for MAML files
- JSON Schema integration for code intelligence and completions
- Schema compliance inspections with detailed error reporting
- Advanced code inspections including:
  - Duplicate key detection
  - Invalid key validation
  - Syntax error highlighting
- Smart refactoring capabilities:
  - Key renaming with conflict detection
  - Reference handling across files
- Structure view for easy navigation of MAML documents
- Editor enhancements:
  - Code folding support
  - Escape sequence validation and highlighting
  - Brace matching and block commenting
- File and web reference support with navigation
- Color annotator with localized tooltips and color picker functionality
- Gutter icons for hex color values with integrated color picker
- Reference support for URLs and file paths in string values
- Inlay hints showing array item counts
- Support for escaped triple quotes in multiline strings

[Unreleased]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.7.4...v1.0.0
[0.7.4]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.7.3...v0.7.4
[0.7.3]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.7.2...v0.7.3
[0.7.2]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.7.1...v0.7.2
[0.7.1]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.7.0...v0.7.1
[0.7.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.6.1...v0.7.0
[0.6.1]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.6.0...v0.6.1
[0.6.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.5.2...v0.6.0
[0.5.2]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.5.1...v0.5.2
[0.5.1]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.5.0...v0.5.1
[0.5.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/DavidSeptimus/maml-intellij-plugin/commits/v0.2.0
