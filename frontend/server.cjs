const http = require('http');
const httpProxy = require('http-proxy');
const fs = require('fs');
const path = require('path');

const PORT = 4173;
const BACKEND = 'http://localhost:8081';
const DIST = path.join(__dirname, 'dist');
const MIME = {
  '.html': 'text/html', '.js': 'application/javascript',
  '.css': 'text/css', '.svg': 'image/svg+xml', '.json': 'application/json'
};

const proxy = httpProxy.createProxyServer({ target: BACKEND });
proxy.on('error', () => {});

const server = http.createServer((req, res) => {
  if (req.url.startsWith('/api/') || req.url.startsWith('/ws/') || req.url.startsWith('/h2-console')) {
    proxy.web(req, res);
    return;
  }
  let filePath = path.join(DIST, req.url === '/' ? 'index.html' : req.url.split('?')[0]);
  const ext = path.extname(filePath);
  if (!ext) filePath = path.join(DIST, 'index.html');
  fs.readFile(filePath, (err, data) => {
    if (err) { res.writeHead(404); res.end('Not found'); return; }
    res.writeHead(200, { 'Content-Type': MIME[path.extname(filePath)] || 'application/octet-stream' });
    res.end(data);
  });
});

server.listen(PORT, '0.0.0.0', () => console.log(`Frontend + proxy: http://localhost:${PORT}`));
