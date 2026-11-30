"""3D preview of every Terraformoss block in the browser: build/previews/building/viewer.html.

Open the file directly (double click); no server is needed. Textures are embedded as data URIs, so re-running
generate_textures.py and reloading the page shows the new textures. Rendering uses three.js from a CDN
(browser only; nothing is added to the mod).

The viewer renders the real block models: it embeds the generated blockstates and block models
(src/generated/resources), resolves their parents (vanilla parents such as cube_all / stairs / wall come from
the dev Minecraft resources jar under build/moddev/artifacts) and draws the elements, faces, UVs, face
rotations and blockstate rotations like Minecraft does. Machines, stations, ores and building materials all
work without per-block code; new blocks appear after `gradlew runData`.

Approximates the in-game look: per-face shading (top 1.0, north/south 0.8, east/west 0.6, bottom 0.5),
nearest-neighbour filtering, cutout alpha. Not reproduced: smooth lighting / ambient occlusion, light levels,
fog, tinting, animated textures, block entity renderers (items held by the drying rack / cutting board).
Vanilla files are only read into this local preview (build/, not committed, not in the jar).
"""
import base64
import glob
import json
import os
import zipfile

from . import bricks, concrete_tiles, cork, marble

BUILDING = [
    ('marble', '大理石', [n for n in marble.TEXTURES if n != 'marble_pillar_top']),
    ('bricks', '色付きレンガ', list(bricks.TEXTURES)),
    ('cork', 'コルク', list(cork.TEXTURES)),
    ('concrete', 'コンクリートタイル', list(concrete_tiles.TEXTURES)),
]
SHAPES = ['stairs', 'slab', 'wall', 'sheet']
ENVIRONMENT = ('mossy_clay', 'altered_mossy_clay', 'moss_attached_dirt', 'leaf_mold')


def _stems(base_id):
    # marble_bricks -> marble_brick, cork_tiles -> cork_tile, cork_planks -> cork_plank, cork_block -> cork
    stems = [base_id]
    if base_id.endswith('s'):
        stems.append(base_id[:-1])
    if base_id.endswith('_block'):
        stems.append(base_id[:-len('_block')])
    return stems


def _ns(name):
    return name if ':' in name else 'minecraft:' + name


class _Resources:
    """Reads models / textures by resource location from the project (terraformoss) or the vanilla jar."""

    def __init__(self, root):
        self.generated = os.path.join(root, 'src', 'generated', 'resources', 'assets')
        self.main = os.path.join(root, 'src', 'main', 'resources', 'assets')
        jars = glob.glob(os.path.join(root, 'build', 'moddev', 'artifacts', '*client-extra*.jar'))
        self.jar = zipfile.ZipFile(jars[0]) if jars else None
        self.missing = []

    def read(self, location, kind, ext):
        ns, path = _ns(location).split(':', 1)
        rel = f'{ns}/{kind}/{path}.{ext}'
        for base in (self.generated, self.main):
            p = os.path.join(base, *rel.split('/'))
            if os.path.isfile(p):
                with open(p, 'rb') as f:
                    return f.read()
        if self.jar is not None:
            try:
                return self.jar.read('assets/' + rel)
            except KeyError:
                pass
        self.missing.append(rel)
        return None


def _data(root):
    res = _Resources(root)
    assets = os.path.join(root, 'src', 'generated', 'resources', 'assets', 'terraformoss')
    lang = {}
    lang_path = os.path.join(assets, 'lang', 'ja_jp.json')
    if os.path.isfile(lang_path):
        with open(lang_path, encoding='utf-8') as f:
            lang = json.load(f)

    def name(block_id):
        return lang.get(f'block.terraformoss.{block_id}', block_id)

    blockstates = {}
    for p in sorted(glob.glob(os.path.join(assets, 'blockstates', '*.json'))):
        with open(p, encoding='utf-8') as f:
            blockstates[os.path.splitext(os.path.basename(p))[0]] = json.load(f)

    # Models: everything the blockstates use, plus their parents (closure).
    models, todo = {}, []
    for bs in blockstates.values():
        entries = list(bs.get('variants', {}).values()) + [part['apply'] for part in bs.get('multipart', [])]
        for e in entries:
            for v in (e if isinstance(e, list) else [e]):
                todo.append(_ns(v['model']))
    while todo:
        m = todo.pop()
        if m in models:
            continue
        raw = res.read(m, 'models', 'json')
        models[m] = json.loads(raw) if raw else None
        if models[m] and 'parent' in models[m]:
            todo.append(_ns(models[m]['parent']))
    textures = {}
    for m in models.values():
        for ref in (m or {}).get('textures', {}).values():
            if not ref.startswith('#') and _ns(ref) not in textures:
                raw = res.read(ref, 'textures', 'png')
                if raw:
                    textures[_ns(ref)] = 'data:image/png;base64,' + base64.b64encode(raw).decode('ascii')

    groups, used = [], set()
    for key, label, names in BUILDING:
        items = []
        for base in names:
            shapes = {}
            for shape in SHAPES:
                for stem in _stems(base):
                    if f'{stem}_{shape}' in blockstates:
                        shapes[shape] = f'{stem}_{shape}'
                        used.add(shapes[shape])
                        break
            used.add(base)
            items.append({'id': base, 'name': name(base), 'shapes': shapes, 'pillar': base == 'marble_pillar',
                          'building': True})
        groups.append({'id': key, 'name': label, 'items': items})
    others = [b for b in blockstates if b not in used]
    for key, label, test in [
        ('machines', '機械・設備', lambda b: 'ore' not in b and not b.startswith('moss_stone_') and b not in ENVIRONMENT),
        ('environment', '環境ブロック', lambda b: b in ENVIRONMENT),
        ('ores', '鉱石', lambda b: 'ore' in b),
        ('moss_stones', '多重苔石', lambda b: b.startswith('moss_stone_')),
    ]:
        items = [{'id': b, 'name': name(b), 'shapes': {}, 'pillar': False, 'building': False}
                 for b in others if test(b)]
        if key == 'moss_stones':
            items.sort(key=lambda i: int(i['id'].rsplit('_', 1)[1]))
        groups.append({'id': key, 'name': label, 'items': items})
    return {'blockstates': blockstates, 'models': {k: v for k, v in models.items() if v}, 'textures': textures,
            'groups': groups, 'names': {b: name(b) for b in blockstates}, 'missing': sorted(set(res.missing))}


def write(root, out_path):
    """Writes viewer.html; returns the resource paths that could not be found (shown in the page too)."""
    data = _data(root)
    html = TEMPLATE.replace('/*DATA*/null', json.dumps(data, ensure_ascii=False, separators=(',', ':')))
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(html)
    return data['missing']


TEMPLATE = r'''<!doctype html>
<html lang="ja">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Terraformoss 3D プレビュー</title>
<style>
  html, body { margin: 0; height: 100%; overflow: hidden; background: #1e2024; color: #e6e6e6;
    font: 13px/1.5 system-ui, "Segoe UI", "Yu Gothic UI", "Meiryo", sans-serif; }
  #view { position: fixed; inset: 0; }
  #panel { position: fixed; top: 10px; left: 10px; width: 300px; padding: 12px 14px; border-radius: 8px;
    background: rgba(24, 26, 30, 0.88); box-shadow: 0 2px 12px rgba(0,0,0,0.4); }
  #panel h1 { margin: 0 0 8px; font-size: 14px; }
  label { display: block; margin: 8px 0 2px; color: #aab; font-size: 12px; }
  select, button { width: 100%; box-sizing: border-box; padding: 4px 6px; background: #2c2f35; color: #eee;
    border: 1px solid #454a52; border-radius: 4px; font: inherit; }
  .row { display: flex; gap: 6px; margin-top: 8px; }
  .row button { flex: 1; }
  #info { margin-top: 10px; color: #aab; font-size: 12px; white-space: pre-line; max-height: 220px; overflow: auto; }
  #warn { margin-top: 8px; color: #f0b070; font-size: 12px; white-space: pre-line; }
  #hint { position: fixed; right: 10px; bottom: 8px; color: #889; font-size: 12px; }
</style>
<script type="importmap">
{ "imports": {
  "three": "https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js",
  "three/addons/": "https://cdn.jsdelivr.net/npm/three@0.160.0/examples/jsm/"
} }
</script>
</head>
<body>
<div id="view"></div>
<div id="panel">
  <h1>Terraformoss 3D プレビュー</h1>
  <label for="scene">場面</label>
  <select id="scene">
    <option value="shapes">形状・状態の一覧</option>
    <option value="block">1 ブロック</option>
    <option value="floor">床 16×16</option>
    <option value="wall">壁 16×8</option>
    <option value="room">部屋（床材 + 壁材）</option>
    <option value="compare">同じグループを並べて比較</option>
    <option value="machines">機械・設備の配置例</option>
  </select>
  <label for="material">ブロック（床材）</label>
  <select id="material"></select>
  <div class="row"><button id="prev">◀ 前</button><button id="next">次 ▶</button></div>
  <label for="wallMaterial">壁材（部屋の場面）</label>
  <select id="wallMaterial"></select>
  <div class="row"><button id="resetCam">視点を戻す</button><button id="topCam">真上から</button></div>
  <div id="info"></div>
  <div id="warn"></div>
</div>
<div id="hint">左ドラッグ: 回転 / 右ドラッグ: 移動 / ホイール: ズーム / 左右の矢印キー: ブロックの切り替え</div>
<script type="module">
import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

const DATA = /*DATA*/null;
const $ = (id) => document.getElementById(id);
const items = DATA.groups.flatMap((g) => g.items.map((i) => ({ ...i, group: g.id })));
const byId = Object.fromEntries(items.map((i) => [i.id, i]));

// ---- three.js setup -------------------------------------------------------------------------------------
const renderer = new THREE.WebGLRenderer({ antialias: true });
renderer.setPixelRatio(window.devicePixelRatio);
renderer.setSize(window.innerWidth, window.innerHeight);
$('view').appendChild(renderer.domElement);
const scene = new THREE.Scene();
scene.background = new THREE.Color(0x87a8d8);
const camera = new THREE.PerspectiveCamera(45, window.innerWidth / window.innerHeight, 0.05, 500);
// Shift the projection centre right by half the panel width so the scene is not hidden behind the panel.
function fitView() {
  const w = window.innerWidth, h = window.innerHeight;
  camera.aspect = w / h;
  if (w > 700) camera.setViewOffset(w, h, -160, 0, w, h); else camera.clearViewOffset();
  camera.updateProjectionMatrix();
  renderer.setSize(w, h);
}
fitView();
const controls = new OrbitControls(camera, renderer.domElement);
controls.addEventListener('change', render);

const loader = new THREE.TextureLoader();
const texCache = {}, matCache = {};
function texture(name) {
  if (!texCache[name]) {
    const src = DATA.textures[name];
    const t = src ? loader.load(src, render) : missingTexture();
    t.magFilter = THREE.NearestFilter;
    t.minFilter = src ? THREE.NearestMipmapLinearFilter : THREE.NearestFilter;
    t.colorSpace = THREE.SRGBColorSpace;
    t.anisotropy = renderer.capabilities.getMaxAnisotropy();
    texCache[name] = t;
  }
  return texCache[name];
}
function missingTexture() {     // magenta / black like Minecraft
  const data = new Uint8Array([255, 0, 255, 255, 0, 0, 0, 255, 0, 0, 0, 255, 255, 0, 255, 255]);
  const t = new THREE.DataTexture(data, 2, 2);
  t.needsUpdate = true;
  return t;
}
// layer = element index: coplanar overlay elements (ores) are pulled forward instead of z-fighting
function material(tex, layer) {
  const key = tex + '|' + layer;
  if (!matCache[key]) {
    matCache[key] = new THREE.MeshBasicMaterial({ map: texture(tex), vertexColors: true, side: THREE.DoubleSide,
      alphaTest: 0.1, polygonOffset: layer > 0, polygonOffsetFactor: -layer, polygonOffsetUnits: -layer * 4 });
  }
  return matCache[key];
}

// ---- Models (Minecraft block model format) ---------------------------------------------------------------
const ns = (n) => (n.includes(':') ? n : 'minecraft:' + n);
const modelCache = {};
function resolveModel(name) {
  name = ns(name);
  if (name in modelCache) return modelCache[name];
  const json = DATA.models[name];
  let out = null;
  if (json) {
    const parent = json.parent ? resolveModel(json.parent) : null;
    out = { textures: { ...(parent ? parent.textures : {}), ...(json.textures || {}) },
      elements: json.elements || (parent ? parent.elements : null) || [] };
  }
  return (modelCache[name] = out);
}
function resolveTexture(textures, ref) {
  for (let i = 0; ref && ref.startsWith('#') && i < 10; i++) ref = textures[ref.slice(1)];
  return ref && !ref.startsWith('#') ? ns(ref) : null;
}
const parseKey = (k) => (k ? Object.fromEntries(k.split(',').map((p) => p.split('='))) : {});
function matchWhen(when, props) {
  if (when.OR) return when.OR.some((w) => matchWhen(w, props));
  if (when.AND) return when.AND.every((w) => matchWhen(w, props));
  return Object.entries(when).every(([k, v]) => String(v).split('|').includes(String(props[k])));
}
// Models of a block in a state. Unspecified properties take the first matching variant.
function stateModels(id, props) {
  const bs = DATA.blockstates[id];
  if (!bs) return [];
  if (bs.variants) {
    const keys = Object.keys(bs.variants);
    const fits = (k, strict) => Object.entries(parseKey(k))
      .every(([p, v]) => (props[p] === undefined ? !strict : String(props[p]) === v));
    const key = keys.find((k) => fits(k, true)) ?? keys.find((k) => fits(k, false)) ?? keys[0];
    const v = bs.variants[key];
    return [Array.isArray(v) ? v[0] : v];
  }
  return (bs.multipart || []).filter((p) => !p.when || matchWhen(p.when, props))
    .map((p) => (Array.isArray(p.apply) ? p.apply[0] : p.apply));
}
function isFullCube(id, props) {
  return stateModels(id, props).some((v) => {
    const m = resolveModel(v.model);
    return m && m.elements.some((e) => !e.rotation && e.from.every((c) => c === 0) && e.to.every((c) => c === 16));
  });
}

// ---- Geometry ---------------------------------------------------------------------------------------------
const SHADE = { up: 1.0, down: 0.5, north: 0.8, south: 0.8, west: 0.6, east: 0.6 };
const DIRS = { up: [0, 1, 0], down: [0, -1, 0], north: [0, 0, -1], south: [0, 0, 1], west: [-1, 0, 0], east: [1, 0, 0] };
// Face corners TL, TR, BR, BL (texture upright, seen from outside) and Minecraft's automatic UV [u1, v1, u2, v2].
const FACE = {
  north: (f, t) => ({ c: [[t[0], t[1], f[2]], [f[0], t[1], f[2]], [f[0], f[1], f[2]], [t[0], f[1], f[2]]], uv: [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]] }),
  south: (f, t) => ({ c: [[f[0], t[1], t[2]], [t[0], t[1], t[2]], [t[0], f[1], t[2]], [f[0], f[1], t[2]]], uv: [f[0], 16 - t[1], t[0], 16 - f[1]] }),
  west:  (f, t) => ({ c: [[f[0], t[1], f[2]], [f[0], t[1], t[2]], [f[0], f[1], t[2]], [f[0], f[1], f[2]]], uv: [f[2], 16 - t[1], t[2], 16 - f[1]] }),
  east:  (f, t) => ({ c: [[t[0], t[1], t[2]], [t[0], t[1], f[2]], [t[0], f[1], f[2]], [t[0], f[1], t[2]]], uv: [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]] }),
  up:    (f, t) => ({ c: [[f[0], t[1], f[2]], [t[0], t[1], f[2]], [t[0], t[1], t[2]], [f[0], t[1], t[2]]], uv: [f[0], f[2], t[0], t[2]] }),
  down:  (f, t) => ({ c: [[f[0], f[1], t[2]], [t[0], f[1], t[2]], [t[0], f[1], f[2]], [f[0], f[1], f[2]]], uv: [f[0], 16 - t[2], t[0], 16 - f[2]] }),
};
// uvlock: UV from the final (world) position, Minecraft's automatic rule for the final face direction
const LOCK_UV = { up: (p) => [p[0], p[2]], down: (p) => [p[0], 16 - p[2]], north: (p) => [16 - p[0], 16 - p[1]],
  south: (p) => [p[0], 16 - p[1]], west: (p) => [p[2], 16 - p[1]], east: (p) => [16 - p[2], 16 - p[1]] };

function rotate(p, axis, deg, origin) {
  const r = (deg * Math.PI) / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = [p[0] - origin[0], p[1] - origin[1], p[2] - origin[2]];
  let q;
  if (axis === 'x') q = [x, y * c - z * s, y * s + z * c];
  else if (axis === 'y') q = [x * c + z * s, y, -x * s + z * c];
  else q = [x * c - y * s, x * s + y * c, z];
  return [q[0] + origin[0], q[1] + origin[1], q[2] + origin[2]];
}
// Blockstate rotation: x first, then y; Minecraft's positive angles are clockwise (negative right-handed).
function variantRotate(p, v, origin = [8, 8, 8]) {
  if (v.x) p = rotate(p, 'x', -v.x, origin);
  if (v.y) p = rotate(p, 'y', -v.y, origin);
  return p;
}
function dirOf(n) {
  const a = n.map(Math.abs);
  if (a[1] >= a[0] && a[1] >= a[2]) return n[1] > 0 ? 'up' : 'down';
  if (a[2] >= a[0]) return n[2] > 0 ? 'south' : 'north';
  return n[0] > 0 ? 'east' : 'west';
}

class Builder {
  constructor() { this.groups = {}; }
  group(tex, layer) {
    const k = tex + '|' + layer;
    return this.groups[k] || (this.groups[k] = { tex, layer, pos: [], uv: [], col: [], idx: [] });
  }
  model(bx, by, bz, variant, culled) {
    const m = resolveModel(variant.model);
    if (!m) return;
    m.elements.forEach((el, layer) => {
      for (const [face, spec] of Object.entries(el.faces || {})) {
        if (spec.cullface && culled(dirOf(variantRotate(DIRS[spec.cullface], variant, [0, 0, 0])))) continue;
        const tex = resolveTexture(m.textures, spec.texture) || 'missing';
        const geo = FACE[face](el.from, el.to);
        let pts = geo.c, normal = DIRS[face];
        if (el.rotation) {
          pts = pts.map((p) => rotate(p, el.rotation.axis, el.rotation.angle, el.rotation.origin));
          normal = rotate(normal, el.rotation.axis, el.rotation.angle, [0, 0, 0]);
        }
        pts = pts.map((p) => variantRotate(p, variant));
        const finalDir = dirOf(variantRotate(normal, variant, [0, 0, 0]));
        const shade = Math.pow(el.shade === false ? 1 : SHADE[finalDir], 2.2);
        const [u1, v1, u2, v2] = spec.uv || geo.uv;
        let uvs = [[u1, v1], [u2, v1], [u2, v2], [u1, v2]];
        const turns = ((spec.rotation || 0) / 90) % 4;
        if (turns) uvs = uvs.map((_, i) => uvs[(i - turns + 4) % 4]);
        if (variant.uvlock && (variant.x || variant.y)) uvs = pts.map((p) => LOCK_UV[finalDir](p));
        const g = this.group(tex, layer);
        const base = g.pos.length / 3;
        pts.forEach((p, i) => {
          g.pos.push(bx + p[0] / 16, by + p[1] / 16, bz + p[2] / 16);
          g.uv.push(uvs[i][0] / 16, 1 - uvs[i][1] / 16);
          g.col.push(shade, shade, shade);
        });
        g.idx.push(base, base + 2, base + 1, base, base + 3, base + 2);
      }
    });
  }
  meshes() {
    return Object.values(this.groups).map((g) => {
      const geo = new THREE.BufferGeometry();
      geo.setAttribute('position', new THREE.Float32BufferAttribute(g.pos, 3));
      geo.setAttribute('uv', new THREE.Float32BufferAttribute(g.uv, 2));
      geo.setAttribute('color', new THREE.Float32BufferAttribute(g.col, 3));
      geo.setIndex(g.idx);
      return new THREE.Mesh(geo, material(g.tex, Math.min(g.layer, 3)));
    });
  }
}

// blocks: [{x, y, z, id, props, wall?}]. Walls get their side properties from the neighbours.
function buildWorld(blocks) {
  const at = new Map(blocks.map((b) => [`${b.x},${b.y},${b.z}`, b]));
  const get = (x, y, z) => at.get(`${x},${y},${z}`);
  const fullCache = new Map();
  const isFull = (b) => {
    if (!b) return false;
    const k = b.id + JSON.stringify(b.props || {});
    if (!fullCache.has(k)) fullCache.set(k, isFullCube(b.id, b.props || {}));
    return fullCache.get(k);
  };
  for (const b of blocks.filter((b) => b.wall)) {
    const above = get(b.x, b.y + 1, b.z);
    const props = { up: 'true', waterlogged: 'false' };
    for (const dir of ['north', 'south', 'west', 'east']) {
      const [dx, , dz] = DIRS[dir];
      const n = get(b.x + dx, b.y, b.z + dz);
      const connect = n && (n.wall || isFull(n));
      props[dir] = !connect ? 'none' : above && (above.wall || isFull(above)) ? 'tall' : 'low';
    }
    b.props = props;
  }
  const builder = new Builder();
  for (const b of blocks) {
    const culled = (dir) => {
      const [dx, dy, dz] = DIRS[dir];
      return (dir === 'down' && b.y === 0) || isFull(get(b.x + dx, b.y + dy, b.z + dz));
    };
    for (const v of stateModels(b.id, b.props || {})) builder.model(b.x, b.y, b.z, v, culled);
  }
  return builder.meshes();
}

// ---- Scenes -----------------------------------------------------------------------------------------------
const blk = (x, y, z, id, props = {}) => ({ x, y, z, id, props });
const baseBlock = (m, x, y, z) => (m.pillar ? blk(x, y, z, m.id, { axis: 'y' }) : blk(x, y, z, m.id));
const stairs = (x, y, z, id, facing) => blk(x, y, z, id, { facing, half: 'bottom', shape: 'straight', waterlogged: 'false' });
const slab = (x, y, z, id, type) => blk(x, y, z, id, { type, waterlogged: 'false' });
const wall = (x, y, z, id) => ({ x, y, z, id, props: {}, wall: true });
function variantKeys(id) {
  const bs = DATA.blockstates[id];
  return bs && bs.variants ? Object.keys(bs.variants) : [''];
}

const SCENES = {
  block(m) { return { blocks: [baseBlock(m, 0, 0, 0)], cam: [2.6, 2.1, 3.1], target: [0.5, 0.5, 0.5] }; },
  floor(m) {
    const blocks = [];
    for (let x = 0; x < 16; x++) for (let z = 0; z < 16; z++) blocks.push(baseBlock(m, x, 0, z));
    return { blocks, cam: [8, 11, 27], target: [8, 0, 8] };
  },
  wall(m) {
    const blocks = [];
    for (let x = 0; x < 16; x++) for (let y = 0; y < 8; y++) blocks.push(baseBlock(m, x, y, 0));
    return { blocks, cam: [8, 4, 21], target: [8, 4, 0] };
  },
  shapes(m) {
    const t = m.id, s = m.shapes, blocks = [];
    if (m.pillar) {
      for (let y = 0; y < 3; y++) blocks.push(blk(0, y, 0, t, { axis: 'y' }));
      for (let i = 0; i < 3; i++) blocks.push(blk(2 + i, 0, 0, t, { axis: 'x' }));
      for (let i = 0; i < 3; i++) blocks.push(blk(6, 0, i, t, { axis: 'z' }));
      return { blocks, cam: [3.5, 5, 10], target: [3.5, 0.8, 1] };
    }
    if (!m.building) {
      // every blockstate variant (e.g. hand crank: 6 directions x 4 angles), listed in the panel
      const keys = variantKeys(t).slice(0, 48);
      const cols = Math.min(8, keys.length);
      keys.forEach((k, i) => blocks.push(blk((i % cols) * 2, 0, Math.floor(i / cols) * 2, t, parseKey(k))));
      const w = (cols - 1) * 2, d = Math.floor((keys.length - 1) / cols) * 2;
      return { blocks, cam: [w / 2, 3 + d * 0.6 + w * 0.2, d + 5 + w * 0.5], target: [w / 2, 0.5, d / 2],
        info: keys.length > 1 ? '状態（左上から順に）:\n' + keys.join('\n') : '' };
    }
    for (let x = 0; x < 2; x++) for (let y = 0; y < 2; y++) for (let z = 0; z < 2; z++) blocks.push(blk(x, y, z, t));
    if (s.stairs) {
      for (let x = 3; x < 6; x++) blocks.push(stairs(x, 0, 1, s.stairs, 'north'), blk(x, 0, 0, t), stairs(x, 1, 0, s.stairs, 'north'));
      blocks.push(stairs(6, 0, 1, s.stairs, 'west'));
    }
    if (s.slab) {
      blocks.push(slab(8, 0, 1, s.slab, 'bottom'), slab(9, 0, 1, s.slab, 'top'), slab(10, 0, 1, s.slab, 'double'),
        slab(8, 0, 0, s.slab, 'bottom'), slab(9, 0, 0, s.slab, 'bottom'));
    }
    if (s.wall) {
      for (let x = 12; x < 16; x++) blocks.push(wall(x, 0, 1, s.wall));
      blocks.push(wall(15, 0, 0, s.wall), wall(15, 1, 0, s.wall));
    }
    if (s.sheet) for (let x = 12; x < 15; x++) for (let z = 3; z < 6; z++) blocks.push(blk(x, 0, z, s.sheet));
    return { blocks, cam: [8, 8, 16], target: [8, 0.5, 2] };
  },
  room(m, w) {
    const blocks = [], size = 12, height = 5;
    for (let x = 0; x < size; x++) for (let z = 0; z < size; z++) blocks.push(baseBlock(m, x, 0, z));
    const pillarId = byId.marble_pillar ? 'marble_pillar' : null;
    for (let y = 1; y <= height; y++) {
      for (let i = -1; i < size; i++) {
        const pillar = pillarId && (i === -1 || i === size - 1 || i % 4 === 0);
        const make = (x, z) => (pillar ? blk(x, y, z, pillarId, { axis: 'y' }) : blk(x, y, z, w.id));
        blocks.push(make(i, -1));
        if (i >= 0) blocks.push(make(-1, i));
      }
    }
    if (m.shapes.stairs) for (let x = 3; x < 6; x++) blocks.push(stairs(x, 1, 1, m.shapes.stairs, 'north'));
    if (m.shapes.slab) for (let x = 7; x < 10; x++) blocks.push(slab(x, 1, 1, m.shapes.slab, 'bottom'));
    if (w.shapes.wall) for (let x = 2; x < 10; x++) blocks.push(wall(x, 1, 7, w.shapes.wall));
    if (m.shapes.sheet) for (let x = 3; x < 8; x++) for (let z = 3; z < 6; z++) blocks.push(blk(x, 1, z, m.shapes.sheet));
    return { blocks, cam: [18, 11, 18], target: [4.5, 1, 4.5] };
  },
  compare(m) {
    const peers = DATA.groups.find((g) => g.id === m.group).items.filter((p) => !p.pillar);
    const blocks = [], n = m.building ? 4 : 1, gap = n + 1;
    const cols = Math.ceil(Math.sqrt(peers.length));
    peers.forEach((p, i) => {
      const ox = (i % cols) * gap, oz = Math.floor(i / cols) * gap;
      for (let x = 0; x < n; x++) for (let z = 0; z < n; z++) blocks.push(blk(ox + x, 0, oz + z, p.id));
    });
    const w = cols * gap, d = Math.ceil(peers.length / cols) * gap, big = Math.max(w, d, 4);
    return { blocks, cam: [w / 2, big * 0.9, d + big * 0.45], target: [w / 2, 0, d / 2] };
  },
  machines() {
    const blocks = [];
    const has = (id) => !!DATA.blockstates[id];
    const machines = ['moss_press', 'moss_grinder', 'moss_forming_table'];
    machines.forEach((id, i) => { if (has(id)) blocks.push(blk(i * 3, 0, 0, id)); });
    if (has('hand_crank')) {
      // cranks on top / east side / south side, at different angles (FACING = towards the machine)
      blocks.push(blk(0, 1, 0, 'hand_crank', { facing: 'down', angle: '0' }),
        blk(4, 0, 0, 'hand_crank', { facing: 'west', angle: '1' }),
        blk(6, 0, 1, 'hand_crank', { facing: 'north', angle: '2' }));
    }
    if (has('drying_rack')) blocks.push(blk(9, 0, 0, 'drying_rack'));
    if (has('cutting_board')) blocks.push(blk(11, 0, 0, 'cutting_board', { facing: 'north' }), blk(12, 0, 1, 'cutting_board', { facing: 'east' }));
    return { blocks, cam: [5, 4.5, 10], target: [5, 0.5, 0.5],
      info: '保持アイテム（乾燥棚・切断台の上のアイテム）は BlockEntityRenderer のため表示されません' };
  },
};

// ---- UI -----------------------------------------------------------------------------------------------------
function fillSelect(select, filter) {
  for (const g of DATA.groups) {
    const group = document.createElement('optgroup');
    group.label = g.name;
    for (const i of g.items.filter((i) => !filter || filter(i))) {
      const opt = document.createElement('option');
      opt.value = i.id;
      opt.textContent = i.name;
      group.appendChild(opt);
    }
    if (group.children.length) select.appendChild(group);
  }
}
fillSelect($('material'));
fillSelect($('wallMaterial'), (i) => !i.pillar && isFullCube(i.id, {}));
if (byId.marble_bricks) $('wallMaterial').value = 'marble_bricks';
if (DATA.missing.length) {
  $('warn').textContent = '見つからないファイル（gradlew runData / build を実行してから再生成）:\n'
    + DATA.missing.slice(0, 8).join('\n');
}
const saved = (() => { try { return JSON.parse(localStorage.getItem('tfm-viewer') || '{}'); } catch { return {}; } })();
// viewer.html#scene=room&material=cork_planks&wall=marble_bricks opens a view directly (bookmarkable)
const hash = new URLSearchParams(location.hash.slice(1));
const pick = (k) => hash.get(k) || saved[k];
if (byId[pick('material')]) $('material').value = pick('material');
if (byId[pick('wall')]) $('wallMaterial').value = pick('wall');
if ([...$('scene').options].some((o) => o.value === pick('scene'))) $('scene').value = pick('scene');

// ---- Scene management -------------------------------------------------------------------------------------
let current = [], view = null, lastScene = null;
const ground = new THREE.Mesh(new THREE.PlaneGeometry(400, 400), new THREE.MeshBasicMaterial({ color: 0x4e5a3c }));
ground.rotation.x = -Math.PI / 2;
ground.position.y = -0.002;
scene.add(ground);
function show(keepCamera) {
  const m = byId[$('material').value];
  const w = byId[$('wallMaterial').value];
  const key = $('scene').value;
  for (const mesh of current) { scene.remove(mesh); mesh.geometry.dispose(); }
  const s = SCENES[key](m, w);
  current = buildWorld(s.blocks);
  current.forEach((mesh) => scene.add(mesh));
  const viewKey = key + (key === 'compare' ? m.group : '') + (key === 'shapes' && !m.building ? m.id : '');
  if (!keepCamera || view !== viewKey) { view = viewKey; setCamera(s); }
  lastScene = s;
  const shapes = Object.values(m.shapes).map((id) => DATA.names[id] || id);
  $('info').textContent = [`${m.name}（${m.id}）`, ...shapes, s.info || ''].filter(Boolean).join('\n');
  try { localStorage.setItem('tfm-viewer', JSON.stringify({ material: m.id, wall: w.id, scene: key })); } catch {}
  render();
}
function setCamera(s, top) {
  controls.target.set(...s.target);
  if (top) camera.position.set(s.target[0], s.target[1] + Math.max(10, s.cam[1] * 1.6), s.target[2] + 0.01);
  else camera.position.set(...s.cam);
  controls.update();
}
function render() { renderer.render(scene, camera); }
function step(delta) {
  const sel = $('material');
  sel.selectedIndex = Math.min(sel.options.length - 1, Math.max(0, sel.selectedIndex + delta));
  show(true);
}

$('scene').addEventListener('change', () => show(false));
$('material').addEventListener('change', () => show(true));
$('wallMaterial').addEventListener('change', () => show(true));
$('prev').addEventListener('click', () => step(-1));
$('next').addEventListener('click', () => step(1));
$('resetCam').addEventListener('click', () => { setCamera(lastScene); render(); });
$('topCam').addEventListener('click', () => { setCamera(lastScene, true); render(); });
window.addEventListener('keydown', (e) => {
  if (e.target.tagName === 'SELECT') return;
  if (e.key === 'ArrowLeft') step(-1);
  if (e.key === 'ArrowRight') step(1);
});
window.addEventListener('resize', () => { fitView(); render(); });
show(false);
</script>
</body>
</html>
'''
