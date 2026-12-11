// Servidor simples para abrir o frontend no navegador, sem instalar nada além do Node.
// Uso (dentro da pasta frontend):  node servidor.js
// Abre em http://localhost:5500 (troque a porta com a variável PORT).

const http = require("http");
const fs = require("fs");
const path = require("path");

const PORTA = Number(process.env.PORT) || 5500;
const RAIZ = __dirname;

const TIPOS = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".ico": "image/x-icon",
};

http
  .createServer((req, res) => {
    const caminhoUrl = decodeURIComponent(new URL(req.url, "http://localhost").pathname);
    const arquivo = path.join(RAIZ, caminhoUrl === "/" ? "index.html" : caminhoUrl);

    // Não deixa sair da pasta do frontend (ex.: /../backend)
    if (!arquivo.startsWith(RAIZ + path.sep) || path.basename(arquivo) === "servidor.js") {
      res.writeHead(403).end("Acesso negado");
      return;
    }

    fs.readFile(arquivo, (erro, conteudo) => {
      if (erro) {
        res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" }).end("Página não encontrada");
        return;
      }
      const tipo = TIPOS[path.extname(arquivo).toLowerCase()] || "application/octet-stream";
      res.writeHead(200, { "Content-Type": tipo, "Cache-Control": "no-cache" }).end(conteudo);
    });
  })
  .listen(PORTA, () => {
    console.log(`Frontend rodando em http://localhost:${PORTA}`);
  });
