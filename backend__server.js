/**
 * B.N.A. REVIEW ROOM BACKEND
 * Protocol: Alpha Wave Ingest v1.0
 * Run: node backend/server.js
 */
const express = require('express');
const multer  = require('multer');
const fs      = require('fs');
const path    = require('path');
const app     = express();
const PORT    = 8080;

const storage = multer.diskStorage({
  destination: (req, file, cb) => {
    const founderId = req.headers['x-founder-id'] || 'anonymous';
    const dir = path.join('./vault/alpha_waves', founderId);
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
    cb(null, dir);
  },
  filename: (req, file, cb) => cb(null, 'ALPHA_WAVE_' + Date.now() + '.wav')
});

const upload = multer({ storage });

app.use(express.json());
app.use(express.static('.'));

app.post('/api/review-room/upload', upload.single('audio'), (req, res) => {
  const metadata = {
    founder:       req.headers['x-founder-id'],
    thermal_level: req.body.thermal_level || 0,
    filename:      req.file.filename,
    timestamp:     new Date().toISOString(),
    status:        'FORGED'
  };
  const ledgerPath = './vault/ledger.json';
  fs.appendFileSync(ledgerPath, JSON.stringify(metadata) + '\n');
  console.log('[B.N.A. VAULT] Alpha Wave from ' + metadata.founder);
  res.status(200).json({ status: 'SUCCESS', message: 'Alpha Wave archived.', vault_path: req.file.path });
});

app.get('/api/review-room/ledger', (req, res) => {
  const ledgerPath = './vault/ledger.json';
  if (!fs.existsSync(ledgerPath)) return res.json([]);
  const entries = fs.readFileSync(ledgerPath, 'utf-8').split('\n').filter(Boolean).map(JSON.parse);
  res.json(entries);
});

app.listen(PORT, () => console.log('B.N.A. Backend online: http://localhost:' + PORT));