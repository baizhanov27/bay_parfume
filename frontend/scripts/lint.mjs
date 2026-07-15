import { readdir, readFile } from 'node:fs/promises';
import path from 'node:path';

const root = path.resolve('src');
const forbidden = ['console.log(', 'debugger;'];
const allowedExtensions = new Set(['.js', '.css']);
const errors = [];

async function walk(dir) {
  const entries = await readdir(dir, { withFileTypes: true });
  for (const entry of entries) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      await walk(fullPath);
      continue;
    }
    if (!allowedExtensions.has(path.extname(entry.name))) continue;
    const content = await readFile(fullPath, 'utf8');
    forbidden.forEach((pattern) => {
      if (content.includes(pattern)) {
        errors.push(`${path.relative(process.cwd(), fullPath)} contains forbidden pattern: ${pattern}`);
      }
    });
  }
}

await walk(root);

if (errors.length > 0) {
  console.error(errors.join('\n'));
  process.exit(1);
}

console.log('Frontend lint passed');
