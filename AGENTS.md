# AGENTS.md

MCProtocolLib reads and writes the Minecraft: Java Edition protocol. The version it targets is `minecraftVersion` in `protocol/src/main/java/org/geysermc/mcprotocollib/protocol/codec/MinecraftCodec.java`.

## Build

```bash
./gradlew build    # build and run the tests
```

## Rules

- **Match the Java code, and link it.** Every claim about how Java encodes something (in a PR, an issue, or a code comment where it helps) gets an mcsrc.dev link from the `mcsrc-links` skill (`.agents/skills/mcsrc-links/SKILL.md`). Never write a line number by hand. For a regression, link both the new version and the previous one.
- **Keep changes minimal.** Fix the one thing; no drive-by refactors, renames or reformatting. Change an API only when keeping it would let callers silently read wrong values, and then make old callers fail to compile.
- **No tests pinned to one version.** Don't add unit tests that hard-code one release's bytes, ids or registry order: they break on the next bump and don't catch the next change. A gametest against a real server is fine.
- **PR descriptions:** follow `.agents/skills/mcpl-pr-description/SKILL.md`.
