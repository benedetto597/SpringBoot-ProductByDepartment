// Fails if any behavior-bearing attribute, binding, script tag or inline script from the original page is missing.
const fs = require('node:fs');
const path = require('node:path');
const contract = JSON.parse(fs.readFileSync(path.join(__dirname, 'ui-contract.json'), 'utf8'));
const norm = (s) => s.replace(/\s+/g, ' ').trim();
let missing = 0;
for (const [file, { tokens, inline_scripts }] of Object.entries(contract)) {
  const html = fs.readFileSync(path.join(__dirname, '..', file), 'utf8');
  const flat = norm(html);
  for (const t of tokens) if (!flat.includes(norm(t))) { console.log(`MISSING ${file}: ${t}`); missing++; }
  for (const s of inline_scripts) if (!flat.includes(norm(s))) { console.log(`CHANGED inline <script> in ${file}: ${norm(s).slice(0, 80)}...`); missing++; }
}
console.log(missing ? `${missing} contract item(s) missing` : 'UI contract intact');
process.exit(missing ? 1 : 0);
