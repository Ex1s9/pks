import assert from 'node:assert/strict'
import { existsSync, readdirSync, readFileSync } from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { test } from 'node:test'

const root = fileURLToPath(new URL('../src/', import.meta.url))
const layers = { shared: 0, entities: 1, features: 2, widgets: 3, pages: 4, app: 5 }

function sourceFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
    const filename = path.join(directory, entry.name)
    if (entry.isDirectory()) return sourceFiles(filename)
    return filename.endsWith('.js') || filename.endsWith('.jsx') ? [filename] : []
  })
}

function dependencies(filename) {
  const imports = []
  for (const line of readFileSync(filename, 'utf8').split('\n')) {
    const marker = line.indexOf(" from '")
    const start = marker >= 0 ? marker + 7 : line.startsWith("import '") ? 8 : -1
    if (start < 0) continue
    const name = line.slice(start, line.indexOf("'", start))
    if (name.startsWith('.')) imports.push(path.resolve(path.dirname(filename), name))
  }
  return imports
}

test('all relative imports resolve after moving files', () => {
  for (const filename of sourceFiles(root)) {
    for (const target of dependencies(filename)) {
      const candidates = [target, `${target}.js`, `${target}.jsx`, path.join(target, 'index.js')]
      assert.ok(candidates.some(existsSync), `Unresolved import in ${filename}: ${target}`)
    }
  }
})

test('FSD slices only depend on lower layers through their public API', () => {
  for (const filename of sourceFiles(root)) {
    const [layer, slice] = path.relative(root, filename).split(path.sep)
    if (!(layer in layers)) continue
    for (const target of dependencies(filename)) {
      const [targetLayer, targetSlice, ...segments] = path.relative(root, target).split(path.sep)
      assert.ok(targetLayer in layers, `Import outside FSD layers: ${filename} -> ${target}`)
      assert.ok(layers[targetLayer] <= layers[layer], `Upward dependency: ${filename} -> ${target}`)
      if (layer === targetLayer) {
        if (layer !== 'app' && layer !== 'shared') {
          assert.equal(slice, targetSlice, `Cross-slice dependency: ${filename} -> ${target}`)
        }
      } else if (targetLayer !== 'shared' && targetLayer !== 'app') {
        assert.equal(segments.length, 0, `Import bypasses public API: ${filename} -> ${target}`)
      }
    }
  }
})
