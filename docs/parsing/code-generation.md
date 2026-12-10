# Lexer and parser code generation

The lexer and parser are generated from two grammars and the output is committed:

| Grammar | Generated output under `src/main/java` |
|---|---|
| `src/main/kotlin/com/davidseptimus/maml/lang/MamlLexer.flex` | `com/davidseptimus/maml/lang/MamlLexer.java` |
| `src/main/kotlin/com/davidseptimus/maml/lang/MamlParser.bnf` | `com/davidseptimus/maml/lang/parser/MamlParser.java`, everything in `com/davidseptimus/maml/lang/psi/` and `psi/impl/` |

`parser/MamlParserUtil.java` is the only hand-written file under `src/main/java`.

Never edit generated files by hand, not even to reformat them or optimize imports. CI regenerates
both files and fails when the result differs from what is committed (see [CI check](#ci-check)).
Change the grammar and regenerate instead.

## Tool versions

| Tool | Version | Where it comes from |
|---|---|---|
| Grammar-Kit | 2023.3.4 | IDE plugin for local generation; `grammarKit` in `gradle/libs.versions.toml` for CI |
| JFlex | 1.10.17 (JetBrains build) | `~/Library/Application Support/JetBrains/jflex/jflex-1.10.17.jar` locally, downloaded from `https://cache-redirector.jetbrains.com/intellij-dependencies/org/jetbrains/intellij/deps/jflex/jflex/1.10.17/jflex-1.10.17.jar`; `jflex` in `gradle/libs.versions.toml` for CI. This is the version Grammar-Kit 2023.3.4 downloads for **Run JFlex Generator**. |
| Skeleton | `idea-flex.skeleton` | `~/Library/Application Support/JetBrains/jflex/idea-flex.skeleton` locally. The CI JFlex jar bundles the same file (identical to `intellij-community/tools/lexer/idea-flex.skeleton`). |

When you upgrade one side, upgrade the other in the same change and regenerate.

## Regenerating

### With the IDE MCP tools

The `plugin-dev-utils` IDE plugin exposes `generate_lexer` and `generate_parser`. Open the checkout
you are working in as a project in IntelliJ IDEA first (`open_project` with the checkout root).
Grammar-Kit resolves `mixin` classes through that project; see
[troubleshooting](#mixin-constructors-lose-notnull).

```
mcp__idea__generate_parser(
  bnfFilePath="<checkout>/src/main/kotlin/com/davidseptimus/maml/lang/MamlParser.bnf",
  outputRootDirectory="<checkout>/src/main/java",
  projectPath="<checkout>"
)

mcp__idea__generate_lexer(
  flexFilePath="<checkout>/src/main/kotlin/com/davidseptimus/maml/lang/MamlLexer.flex",
  outputRootDirectory="<checkout>/src/main/java",
  jflexJarPath="~/Library/Application Support/JetBrains/jflex/jflex-1.10.17.jar",
  skeletonPath="~/Library/Application Support/JetBrains/jflex/idea-flex.skeleton",
  projectPath="<checkout>"
)
```

Use absolute paths; expand `~` yourself. `outputRootDirectory` is the source root, not a package
directory. The tools create `com/davidseptimus/...` beneath it from the grammars' own package
declarations. In a git worktree, point every path at the worktree, never at another checkout.

### By hand in the IDE

With the Grammar-Kit plugin installed:

1. Right-click `MamlParser.bnf` and choose **Generate Parser Code**.
2. Right-click `MamlLexer.flex` and choose **Run JFlex Generator**. Pick `src/main/java/com/davidseptimus/maml/lang` as the output directory, with JFlex 1.10.17 and `idea-flex.skeleton` from the table above. Grammar-Kit uses the first JFlex jar it finds in a global library, so if an older jar is registered (for example in the "JFlex & idea-flex.skeleton" library), point that library at 1.10.17 first.

### After generating

1. Delete JFlex's backup file `MamlLexer.java~`. It is ignored by git, but should not pile up.
2. `git add -A src/main/java`. Grammar-Kit clears and rewrites the `psi` directory, so the IDE can show every PSI file as deleted and re-added.
   It does not clear `psi/impl`: when a rule is removed, delete its `Maml<Rule>Impl.java` by hand. `verifyGeneratedSources` lists such leftovers as stale.
3. Run `./gradlew verifyGeneratedSources`. It must pass before you push.
4. Commit the grammar and the generated code together.

## CI check

`./gradlew verifyGeneratedSources` regenerates both grammars headlessly into `build/generated/sources/`
with the IntelliJ Platform Gradle Plugin's Grammar-Kit tasks (`generateLexer`, `generateParser`),
then compares the `.java` files file by file with `src/main/java`, ignoring line-ending differences.
It reports files that differ, files the grammars no longer produce, and files missing from the
checkout. The `Build` job in `.github/workflows/build.yml` runs it on pushes to `main` and on every
pull request.

Three settings keep the headless output identical to the IDE's. Do not remove them:

- `generate=[names="short"]` in `MamlParser.bnf`. Headless Grammar-Kit defaults to long local
  names (`builder_`, `level_`); the IDE defaults to short ones (`b`, `l`).
- `generateParser` puts the compiled main classes on its classpath. Grammar-Kit copies the
  constructor annotations of `mixin` classes (`MamlKeyMixin`, `MamlValueMixin`) into the
  generated `Impl` classes only when it can resolve them.
- `generateLexer` runs JFlex from the grammar's directory. JFlex writes the grammar path,
  relative to its working directory, into the `// source:` header line, and the IDE writes the bare
  file name.

## Troubleshooting

### `verifyGeneratedSources` fails after a grammar change

You changed the grammar and did not regenerate, or regenerated with a different tool version.
Regenerate as above and commit the result. To see what CI expects, diff `src/main/java` against
`build/generated/sources/grammarkit-lexer/java/main` and `build/generated/sources/grammarkit-parser/java/main`.

### `verifyGeneratedSources` stops with a compile error

The parser task compiles the main sources first, so that Grammar-Kit can resolve the mixin classes.
If Kotlin code already uses a token or PSI class that the committed generated code lacks, that
compile fails before the comparison runs. The cause is the same: regenerate.

### Mixin constructors lose `@NotNull`

**Symptom:** after `generate_parser`, `MamlKeyImpl` or `MamlValueImpl` have
`public MamlKeyImpl(ASTNode node)` without `@NotNull`, and `verifyGeneratedSources` fails on them.

**Cause:** Grammar-Kit resolves `mixin` classes through the IDE project the call is routed to.
When that project is not this checkout, the mixins do not resolve.

**Fix:** discard the output, open the checkout as a project, wait for indexing, and regenerate
with `projectPath` set to the checkout root.

### Output written to the wrong checkout

If the IDE has not finished opening the worktree, the tools can fall back to another open
project. The result message then names the other checkout's path, and `git status` there shows
the generated directories as changed. Copy the new files into your worktree, then restore the
other checkout's generated directories with `git restore` and `git clean -fd` on those
directories only. Check its diff first so you do not discard someone else's work.
