// Local stand-in for the website, to exercise the Android shell (debug build) end to end:
//
//   node test/serve.mjs                       # http://127.0.0.1:3400 (the emulator reaches it at 10.0.2.2:3400)
//   adb shell am start -n uz.fazo.task.debug/uz.fazo.task.MainActivity --es dev_url http://10.0.2.2:3400/
//
// Every request is logged with its User-Agent and cookies; the pages report results to /beacon.
import { createServer } from "node:http";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const port = Number(process.env.PORT || 3400);
const html = (name) => readFileSync(join(here, name));
const pages = new Set(["index.html", "second.html", "list.html"]);

const server = createServer((req, res) => {
  const url = new URL(req.url, `http://${req.headers.host}`);
  const ua = req.headers["user-agent"] || "";
  if (url.pathname === "/beacon") {
    let body = "";
    req.on("data", (c) => (body += c));
    req.on("end", () => {
      console.log(`[beacon] ${body}`);
      res.writeHead(204).end();
    });
    return;
  }
  console.log(`[req] ${req.method} ${url.pathname}${url.search} cookie=${JSON.stringify(req.headers.cookie || "")} ua=${JSON.stringify(ua)}`);
  const name = url.pathname === "/" ? "index.html" : url.pathname.slice(1);
  if (pages.has(name)) {
    res.writeHead(200, { "content-type": "text/html; charset=utf-8", "set-cookie": "fazo_test=session-ok; Path=/; HttpOnly; SameSite=Lax" }).end(html(name));
  } else if (url.pathname === "/download") {
    // Like the site's lib/files.ts: an ASCII fallback plus the real UTF-8 name.
    const file = url.searchParams.get("name") || "Hisobot o‘quv yili.txt";
    const ascii = file.replace(/[^\x20-\x7e]|["\\]/g, "_");
    res
      .writeHead(200, {
        "content-type": "text/plain; charset=utf-8",
        "content-disposition": `attachment; filename="${ascii}"; filename*=UTF-8''${encodeURIComponent(file)}`,
      })
      .end(`Fazo Android download test\ncookie: ${req.headers.cookie || "(none)"}\n${new Date().toISOString()}\n`);
  } else if (url.pathname === "/slow") {
    // A slow API answer (cold serverless function), for window.open after await.
    setTimeout(() => res.writeHead(200, { "content-type": "application/json" }).end('{"ok":true}'), Number(url.searchParams.get("ms") || 1500));
  } else {
    res.writeHead(404).end("not found");
  }
});
server.listen(port, "127.0.0.1", () => console.log(`test site on http://127.0.0.1:${port}`));
