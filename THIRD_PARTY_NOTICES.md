# Third-party components

| Component | Scope | Terms |
|---|---|---|
| YEONFEEL Keyboard by YEONFEEL96 and contributors | Three composition files and one host test, unchanged | Apache-2.0 |
| Kotlin standard library and JetBrains annotations | Android build dependencies | Apache-2.0 |
| Gradle Wrapper | Build tooling | Apache-2.0 |
| JUnit 4.13.2 and Hamcrest Core 1.3 | Host tests | EPL-1.0 and BSD-3-Clause, respectively |

The pinned upstream files are `HangulComposer.kt`, `HangulTables.kt`, `KoreanComposer.kt` and `HangulComposerTest.kt`. The module declares its own input service, key geometry, drawing and touch handling. The single-vowel row order follows the upstream layout. The app includes the upstream license, attribution and original third-party notice. The latter also describes assets used by the upstream project, including a translator and icons, which are outside this distribution.

The Gradle distribution and test libraries are obtained by the build tools. The checkout includes the Gradle Wrapper JAR and wrapper scripts. The original source headers are retained.

[Upstream revision](https://github.com/YEONFEEL96/yeonfeel-keyboard/tree/0ca6320df29d5bada2a3c29b7271046e66fe6710) · [Original notices](app/src/main/assets/licenses/yeonfeel/THIRD_PARTY_NOTICES.md) · [Apache License 2.0](LICENSE)
