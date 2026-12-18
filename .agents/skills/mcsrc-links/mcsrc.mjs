#!/usr/bin/env node
// mcsrc.mjs <version> <Class> [method] [--lines]: mcsrc.dev links to Java Edition code.
// Decompiles the way mcsrc.dev does (src/workers/decompile/worker.ts in FabricMC/mcsrc): the same
// Vineflower 1.12.0 JS build (permalink prefix /2/), default options, Mojang's client.jar as the only class source.
// The JS runtime: the WASM one needs exnref, which Node 22 lacks; both are TeaVM builds of the same Vineflower.
import { decompile } from "@run-slicer/vf/vf.runtime.js";
import AdmZip from "adm-zip";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const CACHE = path.join(os.homedir(), ".cache", "mcsrc-links");
const MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
const PRIMITIVES = { Z: "boolean", B: "byte", C: "char", S: "short", I: "int", J: "long", F: "float", D: "double", V: "void" };

// Parameter types as mcsrc writes them (src/utils/JavaDescriptors.ts): dotted, `$` kept for inner classes, `[]` per dimension.
export function paramTypes(descriptor) {
    const types = [];
    for (let i = 1; descriptor[i] !== ")";) {
        let dims = 0;
        while (descriptor[i] === "[") { dims++; i++; }
        let type;
        if (descriptor[i] === "L") {
            const end = descriptor.indexOf(";", i);
            type = descriptor.slice(i + 1, end).replaceAll("/", ".");
            i = end + 1;
        } else {
            type = PRIMITIVES[descriptor[i++]];
        }
        types.push(type + "[]".repeat(dims));
    }
    return types;
}

export function methodLink(version, owner, name, descriptor) {
    return `https://mcsrc.dev/2/${encodeURIComponent(version)}/${owner}#${encodeURIComponent(name)}(${paramTypes(descriptor).join(",")})`;
}

// Lines of a declaration in Vineflower output: back over annotations at the same indent,
// forward to the closing brace at the same indent (or the `;` of an abstract method).
export function declarationLines(lines, line) {
    const indent = lines[line - 1].match(/^ */)[0];
    let start = line;
    while (start > 1 && lines[start - 2].startsWith(indent + "@")) start--;
    let end = line;
    if (!/;\s*$/.test(lines[line - 1])) {
        while (end < lines.length && lines[end - 1] !== indent + "}") end++;
    }
    return [start, end];
}

async function clientJar(version) {
    const file = path.join(CACHE, version, "client.jar");
    if (fs.existsSync(file)) return file;
    const entry = (await (await fetch(MANIFEST)).json()).versions.find(v => v.id === version);
    if (!entry) throw new Error(`unknown Minecraft version ${version}`);
    // shortcut: obfuscated versions (before 26.1) need mcsrc's remapping step; add it if those links are ever needed.
    if (new Date(entry.releaseTime) < new Date("2025-12-16")) throw new Error(`${version} is obfuscated; only 26.1+ is supported`);
    const { downloads } = await (await fetch(entry.url)).json();
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, Buffer.from(await (await fetch(downloads.client.url)).arrayBuffer()));
    return file;
}

// { source, methods: [{ owner, name, descriptor, line }] } for an outer class, cached per version.
async function decompiled(version, outer) {
    const file = path.join(CACHE, version, "decompiled-vf1.12.0", outer + ".json");
    if (fs.existsSync(file)) return JSON.parse(fs.readFileSync(file, "utf8"));
    const zip = new AdmZip(await clientJar(version));
    const classes = zip.getEntries().map(e => e.entryName).filter(n => n.endsWith(".class")).map(n => n.slice(0, -6)).sort();
    if (!classes.includes(outer)) throw new Error(`${outer} is not in the ${version} client jar`);
    let content, methods = [], kept;
    const result = await decompile([outer], {
        source: async name => zip.getEntry(name + ".class")?.getData() ?? null,
        resources: classes,
        options: {},
        logger: { writeMessage: (level, msg) => level === "error" && console.error(msg) },
        tokenCollector: {
            start: c => { content = c; methods = []; },
            visitMethod: (start, length, declaration, owner, name, descriptor) => {
                if (declaration) methods.push({ owner, name, descriptor, offset: start });
            },
            visitClass() {}, visitField() {}, visitParameter() {}, visitLocal() {},
            end: () => { if (content !== undefined) kept = { content, methods }; },
        },
    });
    const source = result[outer];
    if (kept?.content !== source) throw new Error(`no token data for ${outer}`);
    const lineOf = offset => source.slice(0, offset).split("\n").length;
    const out = { source, methods: kept.methods.map(({ offset, ...m }) => ({ ...m, line: lineOf(offset) })) };
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(out));
    return out;
}

async function main(argv) {
    const lines = argv.includes("--lines");
    const [version, cls, method] = argv.filter(a => a !== "--lines");
    if (!cls) {
        console.error("usage: mcsrc.mjs <version> <net.minecraft.Class[$Inner]> [method|<init>] [--lines]");
        process.exit(2);
    }
    const owner = cls.replace(/\.class$/, "").replaceAll(".", "/");
    const outer = owner.split("$")[0];
    if (!method) {
        console.log(`https://mcsrc.dev/2/${version}/${owner}`);
        return;
    }
    const { source, methods } = await decompiled(version, outer);
    const matches = methods.filter(m => m.owner === owner && m.name === method);
    if (!matches.length) {
        console.error(`no method ${method} declared in ${owner} (as decompiled by mcsrc)`);
        process.exit(1);
    }
    const sourceLines = source.split("\n");
    for (const m of matches) {
        console.log(methodLink(version, owner, m.name, m.descriptor));
        if (lines) {
            const [start, end] = declarationLines(sourceLines, m.line);
            console.log(`https://mcsrc.dev/2/${version}/${outer}#L${start}-${end}`);
        }
    }
}

if (process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1])) {
    main(process.argv.slice(2)).catch(e => { console.error(e.message); process.exit(1); });
}
