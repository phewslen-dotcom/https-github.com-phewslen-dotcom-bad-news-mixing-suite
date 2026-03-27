/**
 * B.N.A. PRODUCTION TIER: MASTER EXPORT v1.0
 * Run: node scripts/master_export.js
 * Requires: npm install adm-zip
 */
const fs     = require('fs');
const path   = require('path');
const AdmZip = require('adm-zip');

const VAULT_PATH  = './vault/alpha_waves';
const LEDGER_PATH = './vault/ledger.json';
const EXPORT_PATH = './production/MONTH_05_PRODUCTION_PACK.zip';

const generateMasterPack = () => {
  console.log('[B.N.A. HARVEST] Initializing Master Export...');
  if (!fs.existsSync(LEDGER_PATH)) { console.log('!! ABORT: No ledger found.'); return; }

  const zip    = new AdmZip();
  const ledger = fs.readFileSync(LEDGER_PATH, 'utf-8').split('\n').filter(Boolean).map(JSON.parse);
  const tagged = ledger.filter(e => e.status === 'TAGGED_FOR_MASTER');

  if (!tagged.length) { console.log('!! ABORT: No waves tagged for Master.'); return; }

  tagged.forEach(entry => {
    const filePath = path.join(VAULT_PATH, entry.founder, entry.filename);
    if (fs.existsSync(filePath)) {
      zip.addLocalFile(filePath);
      console.log('+ ARCHIVED: ' + entry.filename + ' (' + entry.founder + ')');
    }
  });

  zip.addFile('PRODUCTION_METADATA.json', Buffer.from(JSON.stringify(tagged, null, 2), 'utf8'));
  if (!fs.existsSync('./production')) fs.mkdirSync('./production');
  zip.writeZip(EXPORT_PATH);
  console.log('\n[SUCCESS] PRODUCTION PACK -> ' + EXPORT_PATH);
  console.log('TOTAL STEMS: ' + tagged.length);
};

generateMasterPack();