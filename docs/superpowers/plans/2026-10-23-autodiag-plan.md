# Implementation plan
1. Pin upstream V2.7.10 and plugin submodule; preserve original clone/worktree.
2. Run baseline library/Android JVM tests and build; distinguish toolchain failures from code regressions.
3. Set distinct app identity; add garage, local profile, reference catalogue and adapter shortcut. Retain original GPL notices and engine.
4. Run full JVM suites and assemble; inspect signature and package.
5. Deploy to S25 and Deck using existing authorised ADB; verify launch and scanner navigation. No live vehicle writes.
6. Package full corresponding source and research; record all unresolved hardware/model coverage checks.
