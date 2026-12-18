---
name: mcpl-pr-description
description: Write an MCProtocolLib pull request description in the house style, with every claim about the Java protocol linked to mcsrc.dev. Use for "write the PR description", "draft a PR body", or "update the description" on an MCProtocolLib PR.
---

# MCProtocolLib PR description

Draft only. Write the description to a file in the scratchpad and give the user its full path. Never post or edit the PR yourself.

Reference: https://github.com/GeyserMC/MCProtocolLib/pull/948

## Shape

1. **What changed in the protocol,** one or two sentences: the version, the packet or type, and the old and new encoding ("In 26.3, the game modes in the spawn info changed from two bytes to VarInts.").
2. **The Java source,** with an mcsrc.dev link after each claim: the codec that writes the field, what it encodes, and for a change between versions, the same code in the previous version. Use bullets when one codec writes several fields.
3. **What MCPL did wrong,** and what it broke, in concrete terms: which values were read wrong, which servers or proxies trigger it, and what users saw. Link the downstream issue (e.g. GeyserMC/Geyser#7017).
4. **The fix,** one short paragraph. Mention API changes (renamed or removed methods) and why: e.g. renamed so old callers fail to compile instead of reading wrong values.
5. **Other branches** that need the same fix (`feature/<version>`), one line.
6. **Footer:** the attribution line for the client in use.

No headings, no "Changes" bullet list that repeats the diff, no testing checklist.

## Rules

- **Every Java claim gets an mcsrc.dev link,** not only for regressions. Get each link from the `mcsrc-links` skill. Never write a line number by hand. Link the version MCPL targets (`minecraftVersion` in `MinecraftCodec`), and the previous version when describing what changed.
- **Use Mojang's names** (`CommonPlayerSpawnInfo.STREAM_CODEC`, `ByteBufCodecs.OPTIONAL_VAR_INT`) so readers can map the code across.
- **Only claim what you checked.** Behaviour of the vanilla client, a server or a proxy comes from its code (linked) or a run. Otherwise say "unverified", or leave it out.
- **Keep the change minimal,** and the description with it: one fix per PR, no drive-by refactors to explain.
- **Tests:** don't add or describe unit tests pinned to one protocol version (hard-coded bytes or ids of one release). They break on the next bump and prove nothing about the next version. A gametest that runs against a real server is fine.
- Plain, short sentences. Link text is `Class#method` or `Class.FIELD`, never a raw URL.
