import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';

const root = fileURLToPath(new URL('../src/', import.meta.url));
function walk(dir) {
  return readdirSync(dir, { withFileTypes: true }).flatMap(entry => {
    const file = path.join(dir, entry.name);
    return entry.isDirectory() ? walk(file) : file.endsWith('.js') ? [file] : [];
  });
}

test('frontend imports respect layers, resolve locally and contain no cycles', () => {
  const files = walk(root);
  const graph = new Map();
  const layer = file => path.relative(root, file).split(path.sep)[0];
  const allowed = { app: ['app', 'features', 'shared', 'api'], features: ['features', 'shared'], shared: ['shared'], api: ['api', 'shared'] };
  for (const file of files) {
    const source = readFileSync(file, 'utf8');
    const imports = [...source.matchAll(/\b(?:import|export)\s+(?:[^;'"\n]*?\s+from\s+)?['"]([^'"]+)['"]/g)]
      .map(match => match[1]).filter(specifier => specifier.startsWith('.'))
      .map(specifier => path.resolve(path.dirname(file), specifier));
    for (const dependency of imports) {
      assert.ok(files.includes(dependency), `Unresolved import: ${file} -> ${dependency}`);
      assert.ok(allowed[layer(file)]?.includes(layer(dependency)), `Forbidden dependency: ${file} -> ${dependency}`);
    }
    graph.set(file, imports);
  }
  const visited = new Set();
  function visit(file, ancestors = []) {
    assert.ok(!ancestors.includes(file), `Import cycle: ${[...ancestors, file].join(' -> ')}`);
    if (visited.has(file)) return;
    for (const dependency of graph.get(file)) visit(dependency, [...ancestors, file]);
    visited.add(file);
  }
  files.forEach(file => visit(file));
});
