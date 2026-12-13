// node tools/harness.js : serves shared/app.html on http://127.0.0.1:8799 with a pretend phone and pretend AI
const fs = require("fs"), http = require("http");
const mock = `<script>
const DB = { bookmarks: [], categories: [] }; let KEY = "", FILE = "", N = 0; window.SENT = [];
const row = it => ({ id: ++N, url: it.url, title: it.title || it.url, comment: (it.comment||"").trim(), folders: it.folders||"", browsers: it.browsers||"", date_added: it.date_added||"", category: "", tags: "", summary: "", ai_msg: "", hidden: false });
window.Android = {
  load: () => JSON.stringify(DB),
  add: s => { const it = JSON.parse(s); if (DB.bookmarks.some(b => b.url === it.url)) return "-1"; DB.bookmarks.push(row(it)); return String(N); },
  addMany: s => JSON.parse(s).filter(it => +window.Android.add(JSON.stringify(it)) > 0).length,
  update: s => JSON.parse(s).forEach(p => Object.assign(DB.bookmarks.find(b => b.id === p.id), p)),
  setCategories: s => { DB.categories = JSON.parse(s); }, takeShared: () => "", openUrl: () => {}, version: () => "test",
  importFile: () => { FILE = '<!DOCTYPE NETSCAPE-Bookmark-file-1><DL><p><DT><H3>Bookmarks bar</H3><DL><p><DT><H3>Food</H3><DL><p><DT><A HREF="https://example.com/dal?x=secret" ADD_DATE="1700000000">Dal recipe</A></DL><p><DT><A HREF="https://example.org/news">Daily news</A></DL><p></DL>'; onFilePicked(); },
  takeFile: () => FILE, exportFile: (n, t) => { window.EXPORTED = t; }, getKey: () => KEY, setKey: k => { KEY = k; }
};
window.fetch = async (u, o) => {
  const body = JSON.parse(o.body), text = body.contents[0].parts[0].text; window.SENT.push(text);
  const schema = body.generationConfig.responseSchema;
  let out = "OK";
  if (schema && schema.type === "OBJECT") out = JSON.stringify({ categories: ["Cooking", "News"] });
  if (schema && schema.type === "ARRAY") out = JSON.stringify(JSON.parse(text.split("\\nBookmarks: ")[1]).map(b => ({ id: b.id, category: /recipe/i.test(b.title) ? "Cooking" : "News", tags: ["test"], summary: "stand-in summary", instruction_done: true })));
  return { ok: true, status: 200, json: async () => ({ candidates: [{ content: { parts: [{ text: out }] } }] }) };
};
<\/script>`.replace("<\\/script>", "</script>");
http.createServer((q, s) => {
  const page = fs.readFileSync(__dirname + "/../shared/app.html", "utf8")
    .replace(/<meta http-equiv="Content-Security-Policy"[^>]*>/, "").replace("<body>", () => "<body>" + mock);
  s.writeHead(200, { "Content-Type": "text/html; charset=utf-8" }); s.end(page);
}).listen(8799, "127.0.0.1", () => console.log("harness on http://127.0.0.1:8799"));
