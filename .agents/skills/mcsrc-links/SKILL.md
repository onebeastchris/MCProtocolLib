---
name: mcsrc-links
description: Exact, verified mcsrc.dev links to Java Edition code (method links and line links). Use for "mcsrc link", "line link to Java code", or any Java reference in a PR description or code comment.
---

# mcsrc links

Never write an mcsrc line number this script didn't print.

```bash
cd .agents/skills/mcsrc-links && npm ci    # once
node .agents/skills/mcsrc-links/mcsrc.mjs 26.3 net.minecraft.world.entity.Leashable tickLeash --lines
# https://mcsrc.dev/2/26.3/net/minecraft/world/entity/Leashable#tickLeash(net.minecraft.server.level.ServerLevel,net.minecraft.world.entity.Entity)
# https://mcsrc.dev/2/26.3/net/minecraft/world/entity/Leashable#L141-174
```

- Inner and anonymous classes: `'net.minecraft.core.dispenser.DispenseItemBehavior$5' execute`. Constructors: `'<init>'`.
- Overloads: one link (pair) per overload. Pick the one you mean.
- No method: prints the class link.
- Use the version MCPL targets (`minecraftVersion` in `MinecraftCodec`), and the previous version for what changed. 26.1+ only.

Which link:
- **Method link** by default. It survives decompiler changes on mcsrc.
- **Line link** (`--lines`) to point at a few lines inside a long method. The range covers annotations through the closing brace; narrow it only to lines you read in the cached source.

The first call per version downloads Mojang's client.jar, and each class is decompiled once, to `~/.cache/mcsrc-links/<version>/`. The script decompiles like mcsrc.dev (Vineflower 1.12.0 JS build, default options, client.jar only), so its output matches mcsrc byte for byte. A Loom decompile can be dozens of lines off. If mcsrc moves to a new Vineflower (the link prefix changes from `/2/`), update `@run-slicer/vf` in `package.json` to match mcsrc's.

Self-test: `cd .agents/skills/mcsrc-links && node --test`.
