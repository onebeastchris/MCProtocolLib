// Offline self-test: node --test (from this directory).
import test from "node:test";
import assert from "node:assert/strict";
import { paramTypes, methodLink, declarationLines } from "./mcsrc.mjs";

test("primitives, arrays and inner classes", () => {
    assert.deepEqual(paramTypes("(IZ[J[[Ljava/lang/String;Lnet/minecraft/Foo$Bar;)V"),
        ["int", "boolean", "long[]", "java.lang.String[][]", "net.minecraft.Foo$Bar"]);
    assert.deepEqual(paramTypes("()V"), []);
});

test("links: overloads differ, constructors are encoded", () => {
    const owner = "net/minecraft/world/entity/Entity";
    assert.equal(methodLink("26.3", owner, "setPos", "(DDD)V"), "https://mcsrc.dev/2/26.3/net/minecraft/world/entity/Entity#setPos(double,double,double)");
    assert.equal(methodLink("26.3", owner, "setPos", "(Lnet/minecraft/world/phys/Vec3;)V"), "https://mcsrc.dev/2/26.3/net/minecraft/world/entity/Entity#setPos(net.minecraft.world.phys.Vec3)");
    assert.equal(methodLink("26.3", owner + "$1", "<init>", "()V"), "https://mcsrc.dev/2/26.3/net/minecraft/world/entity/Entity$1#%3Cinit%3E()");
});

test("declaration lines include annotations and the closing brace", () => {
    const src = ["class A {", "   @Override", "   public void a() {", "      if (x) {", "      }", "   }", "", "   abstract void b();", "}"];
    assert.deepEqual(declarationLines(src, 3), [2, 6]);
    assert.deepEqual(declarationLines(src, 8), [8, 8]);
});
