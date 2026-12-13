// node tools/test_core.js : checks the note-instruction, privacy and AI-answer rules in shared/app.html
const assert = require("assert");
const fs = require("fs");
const html = fs.readFileSync(__dirname + "/../shared/app.html", "utf8");
const core = html.slice(html.indexOf("/* ---- core"), html.indexOf("/* ---- end core"));
const C = new Function(core + "; return { instructions, stripInstructions, cleanUrl, aiItem, applyAnswer };")();

assert.deepStrictEqual(C.instructions('useful for thesis "@AI add tag thesis"'), ["add tag thesis"]);
assert.strictEqual(C.stripInstructions('useful for thesis "@AI add tag thesis"'), "useful for thesis");
assert.deepStrictEqual(C.instructions("  @AI put this under Recipes"), ["@AI put this under Recipes"]);
assert.strictEqual(C.stripInstructions("  @AI put this under Recipes"), "");
assert.deepStrictEqual(C.instructions("ask Ravi about @AI tools"), []);
assert.strictEqual(C.stripInstructions("ask Ravi about @AI tools"), "ask Ravi about @AI tools");
assert.deepStrictEqual(C.instructions("“@AI rename to Atlas” “@AI hide” later"), ["rename to Atlas", "hide"]);

assert.strictEqual(C.cleanUrl("https://user:pw@example.com/a/b?token=secret#otp"), "https://example.com/a/b");

const item = C.aiItem({ id: 1, title: "https://x.in/?t=secret", url: "https://x.in/p?t=secret", folders: "", comment: "private words" });
assert(!JSON.stringify(item).includes("secret") && !JSON.stringify(item).includes("private"));
assert(!("User_Instruction_For_This_Specific_Link_for_sorting" in item));
assert.strictEqual(C.aiItem({ id: 2, title: "t", url: "https://a.b", comment: 'mine "@AI hide it"' })
  .User_Instruction_For_This_Specific_Link_for_sorting, "hide it");

// without an instruction the AI cannot rename, hide or invent a category
let r = C.applyAnswer([{ id: 1, comment: "" }], [{ id: 1, category: "New", tags: [], summary: "s", title: "X", hide: true }], ["Food"]);
assert.deepStrictEqual(r.categories, ["Food"]);
assert(!("category" in r.patches[0]) && !("title" in r.patches[0]) && !("hidden" in r.patches[0]));
// with one, it can, and only the instruction is removed from the note
r = C.applyAnswer([{ id: 1, comment: 'mine "@AI move to New"' }], [{ id: 1, category: "New", instruction_done: true }], ["Food"]);
assert.deepStrictEqual(r.categories, ["Food", "New"]);
assert.strictEqual(r.patches[0].comment, "mine");
r = C.applyAnswer([{ id: 1, comment: "@AI ???" }], [{ id: 1, category: "Food", instruction_done: false }], ["Food"]);
assert(!("comment" in r.patches[0]) && r.patches[0].ai_msg);
// an id that was not sent is ignored
assert.strictEqual(C.applyAnswer([{ id: 1, comment: "" }], [{ id: 99, category: "Food" }], ["Food"]).patches.length, 0);
console.log("core rules: all passed");
