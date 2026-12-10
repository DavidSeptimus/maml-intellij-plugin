# MAML conformance corpus

`parse.test.txt` and `error.test.txt` are the conformance cases shared by the MAML parsers. maml.js, go-maml, maml-rs and maml-ast carry byte-identical copies.

- Source: [maml-dev/maml.js](https://github.com/maml-dev/maml.js), `test/parse.test.txt` and `test/error.test.txt`
- Commit: `9c9142d0f75ae6dffded6c0352e4862723575191`
- Spec and ABNF: [maml-dev/maml.dev](https://github.com/maml-dev/maml.dev), `spec/v0.1`

`MamlConformanceTest` runs every case as its own test, with the plugin's own inspections on and JSON Schema compliance off.

- A parse case passes when the file has no parser error and highlighting reports no error. The value that the JSON Schema value adapters read must also equal the expected JSON. Object key order does not count, and numbers compare by value, as JavaScript's `==` does.
- An error case passes when highlighting reports an error and the first one starts on upstream's line, in the token at upstream's column or a token next to it. Whitespace does not count as a token.

Cases the plugin does not pass yet are listed in the test's `KNOWN_BROKEN` map, each with a cause and a reason. A listed case that passes fails the test. After the run, the test prints a summary: counts by cause, and which layer reported the first error of each error case (parser, annotator or inspection).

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
