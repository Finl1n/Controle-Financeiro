import { readFileSync, writeFileSync } from 'node:fs';

const files = [
  'frontend/src/App.jsx',
  'src/main/resources/static/index.html',
  'src/main/resources/static/app.js'
];

function fixMojibake(text) {
  let current = text;
  for (let i = 0; i < 3; i += 1) {
    const decoded = Buffer.from(current, 'latin1').toString('utf8');
    if (decoded === current) {
      break;
    }
    current = decoded;
  }
  return current;
}

for (const file of files) {
  const text = readFileSync(file, 'utf8');
  writeFileSync(file, fixMojibake(text), 'utf8');
}
