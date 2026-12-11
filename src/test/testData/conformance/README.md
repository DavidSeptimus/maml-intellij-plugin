# MAML conformance corpus

`parse.test.txt` and `error.test.txt` are the conformance cases shared by the MAML parsers. maml.js, go-maml, maml-rs, maml-ast and maml-php carry byte-identical copies, and each runs every case in its own test suite.

- Source: [maml-dev/maml.js](https://github.com/maml-dev/maml.js), `test/parse.test.txt` and `test/error.test.txt`
- Commit: `9c9142d0f75ae6dffded6c0352e4862723575191`
- Spec and ABNF: [maml-dev/maml.dev](https://github.com/maml-dev/maml.dev), `spec/v0.1`

`MamlConformanceTest` runs every case as its own test, with the plugin's own inspections on and JSON Schema compliance off.

- A parse case passes when the file has no parser error and highlighting reports no error. The value that the JSON Schema value adapters read must also equal the expected JSON. Object key order does not count. Numbers compare as doubles, so `1e6` equals `1000000`, but `-0` and `0` differ, as they do in every upstream test suite.
- An error case passes when highlighting reports an error and the first one starts on upstream's line, in the token at upstream's column or a token next to it. Whitespace does not count as a token.

Cases the plugin does not pass yet are listed in the test's `KNOWN_BROKEN` map, each with a cause and a reason. A listed case that passes fails the test. After the run, the test prints a summary: counts by cause, and which layer reported the first error of each error case (parser, annotator or inspection).

## Approved differences

Some error cases report their first error somewhere other than upstream does, or report none, on purpose. The test's `APPROVED_DIFFERENCES` map lists each one with the position the plugin reports instead, or no position when the plugin reports no error, and the reason. Such a case passes when the first error is at that position, or when there is no error, so it does not count as broken. If the plugin moves the error, to upstream's position or anywhere else, or reports one where it should report none, the case fails.

| Case | Upstream | Plugin | Reason |
|---|---|---|---|
| `raw string without closing` | The end of input, on line 2 | The opening `"""`, on line 1 | The raw string runs to the end of the file. The opening quotes show where the unclosed string starts, which the end of the file does not. |
| `whitespace only` | The end of input, on line 1 | No error | The plugin's owner ruled that an empty or whitespace-only file shows no error, so a new or emptied file is not marked. A file of only comments still reports "Value expected". |

## Check divergences against every implementation

Before you record a case as known-broken, or decide that upstream is wrong, check how all five parsers behave. The spec does not settle every question. For example, the ABNF's `HEXDIG` uses quoted literals, which ABNF treats as case-insensitive, yet all five parsers reject lowercase hex. The parsers and their test suites:

| Implementation | Parser | Corpus copy |
|---|---|---|
| [maml.js](https://github.com/maml-dev/maml.js) | `src/parse.ts` | `test/` |
| [maml-ast](https://github.com/maml-dev/maml-ast) | `src/parse.ts` | `test/` |
| [go-maml](https://github.com/maml-dev/go-maml) | `ast/parse.go` | `testdata/` |
| [maml-rs](https://github.com/maml-dev/maml-rs) | `src/parse.rs` | `tests/fixtures/` |
| [maml-php](https://github.com/maml-dev/maml-php) | `src/Parser.php` | `tests/fixtures/` |

[maml-grammar](https://github.com/maml-dev/maml-grammar) is a TextMate highlighting grammar, not a parser. It is looser than the parsers: it accepts lowercase hex and `\/`, which all five parsers reject.

## File format

Each case starts with `=== <name>`, then the input, then `---`. In `parse.test.txt` the expected value follows as JSON. In `error.test.txt` upstream's error message follows. The message gives the line (`on line N.`) and draws a caret under the column. `ConformanceCorpus.split` splits the files the way maml.js `test/utils.js` does.

## Refresh the files

To take the files from another upstream commit, run:

```sh
src/test/testData/conformance/refresh.sh <commit>
```

The script needs the GitHub CLI (`gh`), signed in. Afterwards, set the commit above and run `./gradlew test --tests '*MamlConformanceTest*'`. A case that now passes fails the test until you remove it from `KNOWN_BROKEN`. A new case that fails needs an entry there, or a fix.

## Licence

The two corpus files are from maml.js and are under its MIT licence:

```
MIT License

Copyright (c) 2025 Anton Medvedev

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
