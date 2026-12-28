# Security audit - chess_system_java

Date: 2026-12-08. This review covers Java gameplay and input, Ant/NetBeans build files, CI, documentation, local metadata, and generated outputs. The per-path inventory is `docs/AUDIT_FILE_COVERAGE.tsv`.

## Result

No CRITICAL or HIGH issue was found in the current application source or build workflow. The earlier fixes documented in `CLAUDE.md` were checked against the current code: king capture is rejected, castling checks attacked squares, en-passant simulation is rolled back, promotion state is recalculated, and invalid input is rejected before a live move is committed.

One HIGH repository-privacy exposure was found: three `nbproject/private/` files were still tracked even though `.gitignore` excludes that directory. The prior Git version of `private.xml` contained a developer home path and an open-file list. I staged removal of the three files from the Git index with `git rm --cached`; their local copies remain intact and are now ignored. The existing `HEAD` history still contains the old metadata. If this history was published, a coordinated history rewrite would be needed to remove it from old commits; no history rewrite or remote change was performed.

## Remaining MEDIUM findings

1. Stalemate, repetition, fifty-move, and insufficient-material draw rules are not implemented.
2. Public getters expose live mutable chess pieces and move counters, so embedding callers can bypass match-state invariants.
3. The existing test suite has four smoke scenarios and does not cover castling, en passant, promotion, or board-boundary regressions.
4. GitHub Actions use mutable major-version tags rather than full commit SHAs.

## Checks

- `javac --release 21 -encoding UTF-8` compiled all 18 Java files.
- `ChessSystemTest` passed with Java assertions enabled (`-ea`); temporary class output was removed.
- XML files parsed successfully. The generated `nbproject/build-impl.xml` contains one `exec` task for the configured `jlink` tool; no shell, script, download, or network task was found.
- `git diff --check` and `git diff --cached --check` passed; Git emitted only line-ending normalization and global-ignore access warnings.
- Ant and hosted CI were not run in this environment. The test target in `build.xml` compiles the source/test trees and enables assertions.
- No runtime third-party libraries are configured; the workflow also runs CodeQL and dependency review.

## Coverage

The local index records 108 current paths, including 73 compiled/build artifacts, the ignored NetBeans private copies, this report, and its self-reference row: 27 complete reads, 4 full-content static scans, 76 metadata-only entries, and 1 self-reference. It stores size and SHA-256 for every non-self path. The global inventory and workspace summary record the current index/report hashes.
