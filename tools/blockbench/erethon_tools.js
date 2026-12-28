/*
 * Erethon Tools for Blockbench 5: people decide how a creature looks and moves, and this does the technical work.
 * It paints cubes with materials, builds skeletons, makes cloth and hair swing, and repairs what Daedalus cannot read.
 */
(function () {
'use strict';

/* materials:begin - written by materials.py */
const MATERIALS = {
    steel: {"label": "Steel", "group": "Metal", "colours": ["#1c2029", "#323a46", "#525d6b", "#7a8794", "#a4b0ba", "#cfd8dd", "#f6fafa"], "base": 0.58, "scratch": 0.14, "ao": 0.3, "grain": 0.05, "blotch": 0.1},
    worn_steel: {"label": "Worn steel", "group": "Metal", "colours": ["#1a1d24", "#2c323b", "#454d58", "#66707c", "#8d98a3", "#b9c3ca", "#e6ecee"], "base": 0.52, "scratch": 0.16, "ao": 0.3, "grain": 0.06, "blotch": 0.12},
    iron: {"label": "Dark iron", "group": "Metal", "colours": ["#0b0c10", "#15171d", "#21252d", "#303641", "#444c59", "#626c79", "#8b95a0"], "base": 0.46, "scratch": 0.16, "grain": 0.06, "blotch": 0.1, "sheen": 0.26},
    silver: {"label": "Silver", "group": "Metal", "colours": ["#14161c", "#2a2f39", "#4a525f", "#75808d", "#a3aeb8", "#d0d8de", "#f7fbfc"], "base": 0.58, "scratch": 0.12, "grain": 0.06, "blotch": 0.1},
    gold: {"label": "Gold", "group": "Metal", "colours": ["#1d0f06", "#3d210b", "#6d3f10", "#9c6618", "#c8932b", "#ecc65a", "#fff0b0"], "base": 0.56, "scratch": 0.14, "grain": 0.07, "blotch": 0.1},
    brass: {"label": "Brass", "group": "Metal", "colours": ["#160c07", "#2a190c", "#472c13", "#66431d", "#856030", "#a98650"], "base": 0.5, "grain": 0.07, "blotch": 0.12},
    mail: {"label": "Chainmail", "group": "Metal", "colours": ["#0a0b0e", "#14161b", "#22262d", "#343a43", "#4e5661"], "base": 0.42, "pattern": "mail"},
    cloth: {"label": "Cloth", "group": "Fabric", "colours": ["#150b0d", "#241215", "#371a1c", "#4d2523", "#66342b", "#824838"], "base": 0.44, "fold": 0.16, "grain": 0.1},
    shroud: {"label": "Pale cloth", "group": "Fabric", "colours": ["#23232c", "#3a3a45", "#565662", "#777783", "#9b9ba4", "#bfbfc3", "#dddcd9"], "base": 0.5, "fold": 0.17, "grain": 0.08, "ao": 0.55},
    veil: {"label": "Veil", "group": "Fabric", "colours": ["#3c3c48", "#5b5b68", "#80808c", "#a7a7b0", "#cbcbcf", "#ebeae7"], "base": 0.55, "fold": 0.14, "grain": 0.06, "ao": 0.4},
    lining: {"label": "Lining", "group": "Fabric", "colours": ["#1b1410", "#2d2119", "#443324", "#5f4932"], "base": 0.4, "fold": 0.12},
    corset: {"label": "Dark silk", "group": "Fabric", "colours": ["#07070c", "#101019", "#1a1b28", "#28293a", "#3b3d53", "#565a74"], "base": 0.46},
    leather: {"label": "Leather", "group": "Fabric", "colours": ["#140b07", "#23130b", "#361e11", "#4d2d18", "#694022"], "base": 0.45},
    grip: {"label": "Wrapped grip", "group": "Fabric", "colours": ["#1a0d08", "#2c170d", "#432515", "#5f3820", "#7d4e2e"], "base": 0.55, "pattern": "wrap"},
    red: {"label": "Red thread", "group": "Fabric", "colours": ["#3a0410", "#74081a", "#b01024", "#e22a34", "#ff6a5c"], "base": 0.62, "ao": 0.2, "blotch": 0.05},
    skin: {"label": "Skin", "group": "Body", "colours": ["#5a3022", "#8a5038", "#b87a58", "#d8a07a", "#eec4a0"], "base": 0.53, "grain": 0.05, "blotch": 0.04, "ao": 0.45},
    porcelain: {"label": "Porcelain", "group": "Body", "colours": ["#514a57", "#7e7682", "#aaa4ab", "#cfcacb", "#e9e6e1", "#fbf9f3"], "base": 0.72, "grain": 0.05, "blotch": 0.07, "ao": 0.75},
    fur: {"label": "Fur", "group": "Body", "colours": ["#17130f", "#2c241c", "#463828", "#665139", "#8a7150"], "base": 0.45, "grain": 0.24, "blotch": 0.2, "fold": 0.1},
    belly: {"label": "Light fur", "group": "Body", "colours": ["#4a3c2c", "#77624a", "#a08a6a", "#c4b08c"], "base": 0.5, "grain": 0.2},
    hair: {"label": "Hair", "group": "Body", "colours": ["#060609", "#0c0c13", "#161722", "#242636", "#373a50"], "base": 0.44, "fold": 0.3, "grain": 0.06},
    bone: {"label": "Bone", "group": "Body", "colours": ["#4b4238", "#776a58", "#a5967d", "#cfc2a5", "#eee5cc"], "base": 0.6},
    scales: {"label": "Scales", "group": "Body", "colours": ["#0f1a14", "#1d3226", "#2f4d38", "#486c4c", "#6b8f62"], "base": 0.48, "grain": 0.08, "blotch": 0.16, "pattern": "mail", "ao": 0.5},
    wood: {"label": "Wood", "group": "Nature", "colours": ["#22150c", "#3b2616", "#573a22", "#755233", "#947049"], "base": 0.5, "grain": 0.1, "blotch": 0.12, "streak": 0.2},
    stone: {"label": "Stone", "group": "Nature", "colours": ["#1c1d20", "#33353a", "#4e5157", "#6c6f75", "#8c8f93", "#adafb0"], "base": 0.5, "grain": 0.18, "blotch": 0.2, "scratch": 0.08},
    wax: {"label": "Wax", "group": "Nature", "colours": ["#5d4630", "#8c6f4c", "#bfa179", "#e3cda3", "#f8ecc9"], "base": 0.62, "ao": 0.4},
    ink: {"label": "Black", "group": "Nature", "colours": ["#050509", "#0a0a11", "#12121c", "#1c1d2a", "#2a2c3d", "#3e4157"], "base": 0.42, "grain": 0.1},
    void: {"label": "Void", "group": "Nature", "colours": ["#030204", "#08060a"], "base": 0.3},
    flame: {"label": "Flame", "group": "Light", "colours": ["#d8560f", "#ff8a1e", "#ffc04a", "#fff0b4"], "base": 0.75, "ao": 0, "edge": 0, "glow": 15},
    ember: {"label": "Embers", "group": "Light", "colours": ["#b8380c", "#f0701a", "#ffb347", "#ffe9a8"], "base": 0.7, "ao": 0, "edge": 0, "blotch": 0.3, "glow": 15},
    bronze: {"label": "Bronze", "group": "Metal", "colours": ["#1a0e08", "#38200f", "#5e3819", "#875426", "#ad7638", "#d3a05a", "#f3d49a"], "base": 0.54, "scratch": 0.14, "grain": 0.06, "blotch": 0.12},
    copper: {"label": "Copper", "group": "Metal", "colours": ["#220d08", "#4a1d10", "#7a3319", "#a94e28", "#d1723f", "#f0a06c", "#ffd9b4"], "base": 0.55, "scratch": 0.12, "grain": 0.06, "blotch": 0.1},
    verdigris: {"label": "Aged copper", "group": "Metal", "colours": ["#12231f", "#1f3f38", "#2f6156", "#458575", "#63a893", "#93cbb4", "#cdeedd"], "base": 0.5, "scratch": 0.1, "grain": 0.1, "blotch": 0.2},
    rust: {"label": "Rusty iron", "group": "Metal", "colours": ["#150d0a", "#2c1912", "#4a2918", "#6e3d1f", "#8f562c", "#a8764a", "#a09a94"], "base": 0.46, "scratch": 0.18, "grain": 0.16, "blotch": 0.24},
    linen: {"label": "Linen", "group": "Fabric", "colours": ["#4a4032", "#74674f", "#a09070", "#c4b692", "#ddd2b4", "#f1ead4"], "base": 0.6, "fold": 0.1, "grain": 0.1},
    wool: {"label": "Wool", "group": "Fabric", "colours": ["#2a2420", "#4a4038", "#6e6052", "#93836f", "#b5a68e", "#d3c8b2"], "base": 0.5, "fold": 0.06, "grain": 0.22, "blotch": 0.1},
    velvet: {"label": "Velvet", "group": "Fabric", "colours": ["#0c0716", "#190e2c", "#2a1748", "#3f2468", "#583690", "#7a55b8"], "base": 0.42, "fold": 0.2, "grain": 0.04, "sheen": 0.16},
    rope: {"label": "Rope", "group": "Fabric", "colours": ["#2e2114", "#4f3b23", "#775b38", "#9c7d51", "#bfa273"], "base": 0.55, "pattern": "wrap", "grain": 0.12},
    straw: {"label": "Straw", "group": "Fabric", "colours": ["#4a3612", "#7a5c20", "#ab8634", "#d0ad52", "#ecd382"], "base": 0.55, "grain": 0.12, "streak": 0.24},
    green_skin: {"label": "Green skin", "group": "Body", "colours": ["#18240f", "#2c421a", "#476528", "#668a3a", "#8bae55", "#b5d07e"], "base": 0.52, "grain": 0.07, "blotch": 0.1, "ao": 0.5},
    dead_skin: {"label": "Dead skin", "group": "Body", "colours": ["#23261f", "#3c4236", "#5a6350", "#7c876e", "#9faa8e", "#c2cab0"], "base": 0.5, "grain": 0.08, "blotch": 0.2, "ao": 0.6},
    demon_skin: {"label": "Demon skin", "group": "Body", "colours": ["#160507", "#330a0d", "#571214", "#80201c", "#a93a2a", "#d0644a"], "base": 0.48, "grain": 0.08, "blotch": 0.14, "ao": 0.55},
    feathers: {"label": "Feathers", "group": "Body", "colours": ["#5b5d6c", "#8a8d9c", "#b6b9c4", "#d9dbe0", "#eff0f0", "#ffffff"], "base": 0.66, "grain": 0.06, "streak": 0.22, "ao": 0.45},
    horn: {"label": "Horn", "group": "Body", "colours": ["#17110c", "#2e231a", "#4b3b2b", "#6d583f", "#937a58", "#bba37b"], "base": 0.48, "grain": 0.08, "streak": 0.16, "sheen": 0.12},
    dark_wood: {"label": "Dark wood", "group": "Nature", "colours": ["#100a07", "#1f140d", "#332216", "#4a3322", "#634833", "#7e6148"], "base": 0.48, "grain": 0.1, "blotch": 0.12, "streak": 0.2},
    leaves: {"label": "Leaves", "group": "Nature", "colours": ["#0f1d0c", "#1c3516", "#2f5321", "#46752e", "#649a40", "#8fbf5e"], "base": 0.52, "grain": 0.26, "blotch": 0.24},
    moss: {"label": "Moss", "group": "Nature", "colours": ["#161b0c", "#283214", "#3f4e1e", "#5a6d2b", "#7a8d3e"], "base": 0.5, "grain": 0.26, "blotch": 0.2},
    ice: {"label": "Ice", "group": "Nature", "colours": ["#1d4668", "#2f6e9a", "#55a0c8", "#8ccbe4", "#c2e8f4", "#f4fdff"], "base": 0.6, "grain": 0.04, "blotch": 0.16, "scratch": 0.18, "ao": 0.25},
    obsidian: {"label": "Obsidian", "group": "Nature", "colours": ["#060509", "#0f0c17", "#1c1629", "#2f2542", "#4b3b66", "#8671a8"], "base": 0.4, "grain": 0.06, "blotch": 0.16, "scratch": 0.2},
    crystal: {"label": "Crystal", "group": "Light", "colours": ["#3a1f8c", "#6238c8", "#9465f0", "#c8a4ff", "#f3e6ff"], "base": 0.62, "ao": 0.1, "edge": 0.24, "blotch": 0.26, "glow": 15},
    spirit: {"label": "Spirit flame", "group": "Light", "colours": ["#0f6f7a", "#1fb0b0", "#62e6d2", "#d2fff2"], "base": 0.68, "ao": 0, "edge": 0, "blotch": 0.24, "glow": 15},
    poison: {"label": "Poison", "group": "Light", "colours": ["#2f6a0c", "#5fae14", "#9be62e", "#e4ff9a"], "base": 0.62, "ao": 0, "edge": 0, "blotch": 0.3, "glow": 15},
    holy: {"label": "Holy light", "group": "Light", "colours": ["#e0a83a", "#f8d468", "#fff0ae", "#fffdf0"], "base": 0.72, "ao": 0, "edge": 0.1, "blotch": 0.1, "glow": 15},
    oren_dark: {"label": "", "group": "", "colours": ["#08080b", "#0f1014", "#181a20", "#23262e", "#30343e"], "base": 0.42},
    oren_void: {"label": "", "group": "", "colours": ["#020203", "#060608"], "base": 0.3}
};
/* materials:end */

const V = (x, y, z) => new THREE.Vector3(x, y, z);
const RAD = Math.PI / 180;
const clamp = (x, a, b) => Math.min(b, Math.max(a, x));
const round = (x, n = 4) => Math.round(x * 10 ** n) / 10 ** n + 0;
const isHitbox = node => { for (; node && node !== 'root'; node = node.parent) if (node.name.toLowerCase() === 'hitbox') return true; return false; };
const cubesOf = () => Cube.all.filter(c => !isHitbox(c));
const created = [];
const say = (text, time = 2500) => Blockbench.showQuickMessage(text, time);

// -- Painting

const FACES = { // the axis of the normal and its direction, and the axes u and v run along
    north: [2, -1, 0, -1, 1, -1], south: [2, 1, 0, 1, 1, -1], west: [0, -1, 2, 1, 1, -1], east: [0, 1, 2, -1, 1, -1], up: [1, 1, 0, 1, 2, 1], down: [1, -1, 0, 1, 2, -1]};
const REACH = 9;
const RAYS = (() => {
    let seed = 7;
    const random = () => { seed = Math.imul(seed ^ seed >>> 15, 1 | seed); seed ^= seed + Math.imul(seed ^ seed >>> 7, 61 | seed); return ((seed ^ seed >>> 14) >>> 0) / 4294967296; };
    return Array.from({length: 22}, () => { const y = random() * 2 - 1, a = random() * Math.PI * 2, r = Math.sqrt(1 - y * y); return V(r * Math.cos(a), y, r * Math.sin(a)); });
})();

const settingsOf = cube => { try { return cube.erethon_paint ? JSON.parse(cube.erethon_paint) : null; } catch (e) { return null; } };
const glowOf = cube => { const s = settingsOf(cube); return s ? lookup(s.material).glow || 0 : cube.light_emission || 0; };
/** Generic models have no place for the glow, but Daedalus needs it in the file. */
function writeGlow({model}) { for (const e of model.elements || []) { const cube = Cube.all.find(c => c.uuid === e.uuid), glow = cube && glowOf(cube); if (glow) e.light_emission = glow; else if (cube) delete e.light_emission; } }
const paintTexture = () => Texture.all.find(t => t.erethon_painted);
const detail = () => Number(Project.erethon_detail) || 2;
const rgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));

function hash(text) { let h = 5381; for (const c of text) h = Math.imul(h, 33) ^ c.charCodeAt(0); return Math.abs(h) % 9999; }

/** Blocky noise from the place in the model, so that it goes on across cubes. */
function noise(x, y, z, scale, seed) {
    let h = Math.imul(Math.floor(x / scale + 1e-4), 73856093) ^ Math.imul(Math.floor(y / scale + 1e-4), 19349663) ^ Math.imul(Math.floor(z / scale + 1e-4), 83492791) ^ Math.imul(seed, 1640531535);
    h = Math.imul(h ^ h >>> 13, 1274126177) & 0x7fffffff;
    return ((h ^ h >>> 16) % 1000) / 999;
}

/** Shades of one colour. The dark ones lean to blue and the bright ones to yellow, like the hand-made ramps. */
function rampOf(colour, steps) {
    const base = new THREE.Color(colour), hsl = base.getHSL({h: 0, s: 0, l: 0});
    return Array.from({length: steps}, (_, i) => {
        const t = i / (steps - 1) * 2 - 1, l = t < 0 ? hsl.l * (1 + t * .8) : hsl.l + (Math.min(.96, hsl.l + .34) - hsl.l) * t;
        const to = t < 0 ? .66 : .13, far = ((to - hsl.h + 1.5) % 1) - .5;
        const c = new THREE.Color().setHSL((hsl.h + far * Math.abs(t) * (hsl.s > .05 ? .12 : 0) + 1) % 1, clamp(hsl.s * (t < 0 ? 1.1 : 1 - .3 * t), 0, 1), l);
        return [c.r * 255, c.g * 255, c.b * 255];
    });
}

const PLAIN = {grain: .16, blotch: .14, edge: .16, fold: 0, scratch: 0, ao: .5, sheen: 0, streak: 0};
/** The own materials that a model carries with it. */
const copies = (project = Project) => { try { return JSON.parse(project && project.erethon_materials || '{}'); } catch (e) { return {}; } };
const lookup = id => MATERIALS[id] || copies()[id] || fromLibrary(id) || MATERIALS.stone;

function materialOf(settings) {
    const m = {...PLAIN, ...settings.look || lookup(settings.material)};
    m.ramp = settings.color ? rampOf(settings.color, m.colours.length) : m.colours.map(rgb);
    return m;
}

const boundsOf = cube => { const i = cube.inflate || 0; return [[0, 1, 2].map(a => Math.min(cube.from[a], cube.to[a]) - i), [0, 1, 2].map(a => Math.max(cube.from[a], cube.to[a]) + i)]; };
function sizeOf(cube, face, k) {
    const [lo, hi] = boundsOf(cube), [, , u, , v] = FACES[face];
    return [Math.max(1, Math.round((hi[u] - lo[u]) * k)), Math.max(1, Math.round((hi[v] - lo[v]) * k))];
}

/** All cubes as boxes that can stand in the light. */
function boxes() {
    return cubesOf().filter(c => c.visibility !== false && c.mesh).map(cube => {
        const [lo, hi] = boundsOf(cube), matrix = cube.mesh.matrixWorld;
        const from = lo.map((x, i) => x - cube.origin[i]), to = hi.map((x, i) => x - cube.origin[i]);
        return {cube, from, to, centre: V(...from.map((x, i) => (x + to[i]) / 2)).applyMatrix4(matrix), radius: V(...to).sub(V(...from)).length() / 2, back: matrix.clone().invert()};
    });
}

/** How much light reaches a point, from 0 to 1. */
function lightAt(point, normal, near) {
    if (!near.length) return 1;
    let lost = 0; const s = V(), d = V(), way = V();
    for (const ray of RAYS) {
        way.copy(normal).addScaledVector(ray, .97).normalize(); let hit = REACH;
        for (const box of near) {
            s.copy(point).applyMatrix4(box.back); d.copy(way).transformDirection(box.back);
            let a = -Infinity, b = Infinity;
            for (let i = 0; i < 3; i++) {
                const p = i === 0 ? s.x : i === 1 ? s.y : s.z; let q = i === 0 ? d.x : i === 1 ? d.y : d.z; if (Math.abs(q) < 1e-6) q = 1e-6;
                const t1 = (box.from[i] - p) / q, t2 = (box.to[i] - p) / q;
                a = Math.max(a, Math.min(t1, t2)); b = Math.min(b, Math.max(t1, t2));
            }
            if (a <= b && b > .05) hit = Math.min(hit, Math.max(a, 0));
        }
        lost += 1 - hit / REACH;
    }
    return 1 - lost / RAYS.length;
}

// Light that is painted into the materials, the same for the whole model.
const LIGHTS = {above: ['Above', [0, 1, -.25]], front: ['Front', [0, .75, -1]], left: ['Front left', [.8, 1, -.6]], right: ['Front right', [-.8, 1, -.6]]};
const NO_LIGHT = {corners: 100, light: 0, from: 'left', ground: 0};
const lightOf = () => { try { return {...NO_LIGHT, ...JSON.parse(Project && Project.erethon_light || '{}')}; } catch (e) { return NO_LIGHT; } };
const SOFT = [[0, 0], [.09, .04], [-.05, .09], [-.08, -.05], [.05, -.08]];

/** How much of the light from one side reaches a point. Its edge is soft. */
function sunAt(point, sun, side, up, casters) {
    if (!casters.length) return 1;
    let free = 0; const s = V(), d = V(), way = V();
    for (const [a, b] of SOFT) {
        way.copy(sun).addScaledVector(side, a).addScaledVector(up, b).normalize();
        if (!casters.some(box => {
            s.copy(point).applyMatrix4(box.back); d.copy(way).transformDirection(box.back); let near = .05, far = Infinity;
            for (const [i, axis] of [[0, 'x'], [1, 'y'], [2, 'z']]) { const q = Math.abs(d[axis]) < 1e-6 ? 1e-6 : d[axis], t1 = (box.from[i] - s[axis]) / q, t2 = (box.to[i] - s[axis]) / q; near = Math.max(near, Math.min(t1, t2)); far = Math.min(far, Math.max(t1, t2)); }
            return near < far;
        })) free++;
    }
    return free / SOFT.length;
}

// Generated textures. They lie over a material and take its colours. Every one gives how bright a pixel is, from -1 to 1,
// and whether it belongs to the second material, such as the joints between bricks.

const mod = (a, n) => (a % n + n) % n;
const dice = (a, b, seed) => noise(a, b, 0, 1, seed);
const eased = x => x * x * (3 - 2 * x);
function clouds(x, y, seed) {
    const a = Math.floor(x), b = Math.floor(y), s = eased(x - a), t = eased(y - b), at = (i, j) => dice(a + i, b + j, seed);
    return (at(0, 0) * (1 - s) + at(1, 0) * s) * (1 - t) + (at(0, 1) * (1 - s) + at(1, 1) * s) * t;
}
/** The two closest of the scattered points. */
function cells(U, V, S, seed) {
    const a = Math.floor(U / S), b = Math.floor(V / S); let best = null, next = Infinity;
    for (let i = a - 1; i <= a + 1; i++) for (let j = b - 1; j <= b + 1; j++) {
        const x = U + .5 - (i + .15 + .7 * dice(i, j, seed)) * S, y = V + .5 - (j + .15 + .7 * dice(i, j, seed + 1)) * S, far = Math.hypot(x, y);
        if (!best || far < best.far) { next = best ? best.far : Infinity; best = {far, x, y, tone: dice(i, j, seed + 2)}; } else next = Math.min(next, far);
    }
    return {...best, gap: next - best.far};
}
/** Rows that lie over each other from top to bottom. round is how round their lower ends are. */
function rows(U, V, S, H, round, seed) {
    const first = Math.floor(V / H);
    for (const r of [first - 1, first]) {
        const x = mod(U + mod(r, 2) * Math.floor(S / 2), S), y = V - r * H, dx = Math.abs(x - (S - 1) / 2) / (S / 2), long = 2 * H - dx * dx * H * round, c = Math.floor((U + mod(r, 2) * Math.floor(S / 2)) / S);
        if (y < long || r === first) return {x, y, low: y + 1 >= long, way: y / (2 * H), middle: Math.abs(x - (S - 1) / 2) < .8, tone: dice(c, r, seed) - .5};
    }
}
const RUNES = ['110101110100100', '101101010101101', '111100110100100', '010111010010010', '100110101110100', '111001010100111', '101111101101101', '010101101010010'];

const GENERATORS = {
    planks: ['Planks', (U, V, S, n) => { const r = Math.floor(V / S), y = mod(V, S), L = S * 5, at = U + Math.floor(dice(r, 0, n) * L), x = mod(at, L); if (y === S - 1 || x === 0) return [-1, 1]; return [(dice(r, Math.floor(at / L), n + 1) - .5) * .9 + (y === 0 ? .35 : 0) - (S > 4 && (x === 2 || x === L - 2) && y === S >> 1 ? 1 : 0), 0]; }],
    bricks: ['Bricks', (U, V, S, n) => { const r = Math.floor(V / S), y = mod(V, S), at = U + mod(r, 2) * S, x = mod(at, 2 * S); if (y === S - 1 || x === 2 * S - 1) return [-.9, 1]; return [(dice(r, Math.floor(at / S / 2), n) - .5) * .9 + (y === 0 ? .35 : 0) + (x === 0 ? .2 : 0), 0]; }],
    tiles: ['Tiles', (U, V, S, n) => { const x = mod(U, S), y = mod(V, S); if (x === S - 1 || y === S - 1) return [-.9, 1]; return [(dice(Math.floor(U / S), Math.floor(V / S), n) - .5) * .6 + (x === 0 || y === 0 ? .4 : 0) - (x === S - 2 || y === S - 2 ? .25 : 0), 0]; }],
    stones: ['Loose stones', (U, V, S, n) => { const c = cells(U, V, S, n); return c.gap < 1.2 ? [-1, 1] : [(c.tone - .5) * .7 - (c.x * .3 + c.y) / S * .9, 0]; }],
    cracks: ['Cracks', (U, V, S, n) => { const c = cells(U + Math.round(clouds(U / 3, V / 3, n + 5) * 3), V + Math.round(clouds(U / 3, V / 3, n + 6) * 3), S, n); return c.gap < 1 ? [-1, 1] : c.gap < 2 ? [.25, 0] : [0, 0]; }],
    facets: ['Facets', (U, V, S, n) => { const c = cells(U, V, S, n); return c.gap < 1 ? [.9, 0] : [(c.tone - .5) * 1.8, 0]; }],
    shingles: ['Shingles', (U, V, S, n) => { const c = rows(U, V, S, Math.max(2, Math.round(S * .8)), 0, n); return c.x === 0 || c.low ? [-.9, 0] : [c.way - .5 + c.tone * .8, 0]; }],
    scales: ['Scales', (U, V, S, n) => { const c = rows(U, V, S, Math.max(2, Math.round(S * .55)), 1, n); return [c.low ? -.8 : c.way * 1.5 - .7 + c.tone * .3, 0]; }],
    feathers: ['Feathers', (U, V, S, n) => { const c = rows(U, V, S, Math.max(3, Math.round(S * 1.1)), .8, n); return [c.low ? -.8 : c.middle ? .6 : c.way * 1.1 - .5 + c.tone * .4 + (mod(c.y + Math.abs(c.x - (S >> 1)), 3) ? 0 : -.3), 0]; }],
    plates: ['Small plates', (U, V, S, n) => { const H = Math.max(3, Math.round(S * 1.6)), r = Math.floor(V / H), y = mod(V, H), at = U + mod(r, 2) * (S >> 1), x = mod(at, S); if (x === 0 || y === H - 1) return [-1, 0]; if (S > 3 && x === S >> 1 && (y === 1 || y === H - 3)) return [1, 1]; return [.45 - .8 * y / H + (dice(Math.floor(at / S), r, n) - .5) * .5, 0]; }],
    rings: ['Rings', (U, V, S) => { const H = Math.max(2, Math.round(S * .75)), r = Math.floor(V / H), x = mod(U + mod(r, 2) * (S >> 1), S) - (S - 1) / 2, y = mod(V, H) - (H - 1) / 2, far = Math.hypot(x / S, y / H); return [far > .28 && far < .62 ? .55 - y / H * .7 : -.9, 0]; }],
    studs: ['Studs', (U, V, S) => { const r = Math.floor(V / S), x = mod(U + mod(r, 2) * (S >> 1), S), y = mod(V, S), q = Math.max(1, Math.round(S * .28)); return x < q && y < q ? [.8 - (x + y) / q * .5, 1] : x < q && y === q ? [-.9, 0] : [0, 0]; }],
    quilt: ['Quilted', (U, V, S) => { const a = mod(U + V, S), b = mod(U - V, S); return a === 0 || b === 0 ? [-.9, 1] : [Math.sin(Math.PI * a / S) * Math.sin(Math.PI * b / S) * 1.1 - .45, 0]; }],
    weave: ['Woven', (U, V, S, n) => { const a = Math.floor(U / S), b = Math.floor(V / S), over = mod(a + b, 2), across = over ? mod(V, S) : mod(U, S), along = over ? mod(U, S) : mod(V, S), half = (S - 1) / 2 || 1; return [(S > 2 && (along === 0 || along === S - 1) ? -.6 : 0) + .5 - Math.abs(across - half) / half * .7 + (dice(a, b, n) - .5) * .3, 0]; }],
    knit: ['Knitted', (U, V, S) => { const x = mod(U, S), H = Math.max(2, Math.round(S * .6)), y = mod(V - Math.round(Math.abs(x - (S - 1) / 2)), H); return [x === 0 ? -.6 : y === 0 ? -.8 : .35, 0]; }],
    fur: ['Tufts', (U, V, S, n) => { const c = Math.floor(U / 2), L = Math.max(3, Math.round(S * 1.4)), at = V + Math.floor(dice(c, 0, n) * L) - mod(U, 2), y = mod(at, L); return [.65 - 1.5 * y / L + (dice(c, Math.floor(at / L), n + 1) - .5) * .5, 0]; }],
    bark: ['Bark', (U, V, S, n) => { const X = U + Math.round(Math.sin(V * .9 / S + n) * S * .4 + (clouds(U / S, V / S, n) - .5) * S * .8), a = mod(X, S), c = Math.floor(X / S); if (a === 0 || mod(V + Math.floor(dice(c, 1, n) * S * 3), S * 3) === 0) return [-1, 1]; return [(a === 1 ? .5 : 0) + (dice(X, Math.floor(V / 4), n + 2) - .5) * .7, 0]; }],
    veins: ['Veins', (U, V, S, n) => { const x = clouds(U / S, V / S, n), y = clouds(U / S * 1.7 + 9, V / S * 1.7, n + 1), z = Math.abs(x - y); return z < .045 ? [-.8, 1] : Math.abs(clouds(U / S * 1.3, V / S * 1.3 + 5, n + 2) - .5) < .025 ? [-.6, 0] : [z * .5, 0]; }],
    patches: ['Patches', (U, V, S, n) => { const x = clouds(U / S, V / S, n) * .65 + clouds(U / S * 2.7, V / S * 2.7, n + 1) * .35; return x > .54 ? [.1, 1] : x > .49 ? [-.4, 0] : [0, 0]; }],
    spots: ['Spots', (U, V, S, n) => { const c = cells(U, V, S, n), r = S * (.2 + .22 * c.tone); return c.far < r ? [c.far > r - 1.1 ? -.2 : .2, 1] : [0, 0]; }],
    stripes: ['Stripes', (U, V, S) => [0, mod(Math.floor(U / S), 2)]],
    checks: ['Checks', (U, V, S) => [0, mod(Math.floor(U / S) + Math.floor(V / S), 2)]],
    diamonds: ['Diamonds', (U, V, S) => { const x = Math.abs(mod(U, 2 * S) - S + .5), y = Math.abs(mod(V, 3 * S) - 1.5 * S + .5) / 1.5; return [0, x + y < S ? 1 : 0]; }],
    tiger: ['Tiger stripes', (U, V, S, n) => { const bend = Math.round((clouds(U / S / 1.5, V / S / 3, n) - .5) * S * 2), y = mod(V + bend, Math.round(S * 1.5)), r = Math.floor((V + bend) / Math.round(S * 1.5)), wide = (clouds(U / S / 1.4, r * 3.7, n + 1) - .3) * S * 1.3; return y < wide ? [0, 1] : y < wide + 1 ? [-.3, 0] : [0, 0]; }],
    runes: ['Runes', (U, V, S, n) => { const s = Math.max(1, Math.round(S / 5)), w = 5 * s, h = 7 * s, x = Math.floor(mod(U, w) / s) - 1, y = Math.floor(mod(V, h) / s) - 1; return x >= 0 && x < 3 && y >= 0 && y < 5 && RUNES[Math.floor(dice(Math.floor(U / w), Math.floor(V / h), n) * 7.99)][y * 3 + x] === '1' ? [.7, 1] : [0, 0]; }]
};

// What comes with the plugin: name, tag, generator, size, depth, material it was made for, second material, turned
const TEXTURES = [
    ['Planks', 'building wood', 'planks', 4, 80, 'wood', ''], ['Dark planks, upright', 'building wood', 'planks', 4, 80, 'dark_wood', '', 1], ['Bark', 'nature wood', 'bark', 3, 90, 'dark_wood', ''], ['Shingles', 'building roof', 'shingles', 4, 90, 'wood', ''],
    ['Bricks', 'building stone', 'bricks', 3, 80, 'copper', 'stone'], ['Stone blocks', 'building stone', 'bricks', 5, 80, 'stone', ''], ['Loose stones', 'building stone nature', 'stones', 4.5, 90, 'stone', ''], ['Floor tiles', 'building stone', 'tiles', 5, 80, 'porcelain', ''],
    ['Cracked stone', 'stone old', 'cracks', 8, 90, 'stone', ''], ['Glowing cracks', 'stone magic golem', 'cracks', 7, 60, 'obsidian', 'ember'], ['Mossy', 'stone nature old', 'patches', 6, 60, 'stone', 'moss'], ['Marble', 'stone', 'veins', 9, 60, 'porcelain', 'silver'], ['Facets', 'crystal ice', 'facets', 4, 90, 'ice', ''],
    ['Rings', 'armour metal', 'rings', 2, 90, 'mail', ''], ['Lamellar', 'armour metal', 'plates', 3, 90, 'steel', 'gold'], ['Scale armour', 'armour metal', 'scales', 4, 130, 'bronze', ''], ['Studded', 'armour leather', 'studs', 4, 90, 'leather', 'steel'], ['Quilted', 'armour fabric', 'quilt', 4, 80, 'linen', ''], ['Rusty', 'metal old', 'patches', 4.5, 60, 'worn_steel', 'rust'],
    ['Dragon scales', 'skin beast', 'scales', 6, 130, 'scales', ''], ['Feathers', 'skin beast wing', 'feathers', 4.5, 120, 'feathers', ''], ['Thick fur', 'skin beast', 'fur', 4, 90, 'fur', ''], ['Spotted', 'skin beast', 'spots', 4, 60, 'green_skin', 'demon_skin'], ['Tiger stripes', 'skin beast', 'tiger', 4, 80, 'belly', 'ink'],
    ['Basket', 'fabric straw', 'weave', 2, 90, 'straw', ''], ['Knitted', 'fabric wool', 'knit', 3, 110, 'wool', ''], ['Stripes', 'fabric banner', 'stripes', 3, 60, 'shroud', 'red'], ['Checks', 'fabric banner', 'checks', 3, 60, 'linen', 'ink'], ['Diamonds', 'fabric banner', 'diamonds', 2.5, 60, 'velvet', 'gold'], ['Runes', 'magic', 'runes', 2.5, 60, 'stone', 'crystal']
];
const TEXTURE_SIZE = [1, 24];
const drawTexture = (canvas, data) => { const image = paintFace(sampleCube(), {material: data.on || 'stone', texture: data, plain: true}, 'north', 2, []); canvas.width = image.width; canvas.height = image.height; canvas.getContext('2d').putImageData(image, 0, 0); return canvas; };
/** Only what a texture can have, for those that come from a file. */
function cleanTexture(d) {
    if (!d || !Object.hasOwn(GENERATORS, d.type)) return null; const id = x => typeof x === 'string' ? x.slice(0, 80) : '', number = (x, or) => Number.isFinite(x) ? x : or;
    return {type: d.type, size: clamp(number(d.size, 4), ...TEXTURE_SIZE), depth: clamp(number(d.depth, 80), 0, 200), seed: Math.round(clamp(number(d.seed, 1), 0, 9999)), turn: d.turn ? 1 : 0, second: id(d.second), on: id(d.on)};
}

function paintFace(cube, settings, face, k, all) {
    const [axis, way, ua, ud, va, vd] = FACES[face], [lo, hi] = boundsOf(cube), [w, h] = sizeOf(cube, face, k), m = materialOf(settings);
    const image = new ImageData(w, h), matrix = cube.mesh.matrixWorld, n = V(...[0, 1, 2].map(i => i === axis ? way : 0)).transformDirection(matrix);
    const seed = hash(settings.material), side = face !== 'up' && face !== 'down', own = hash(cube.uuid), steps = m.ramp.length - 1, u = 1 / k;
    const point = (x, y) => { const p = [0, 0, 0], s = (x + .5) / w, t = (y + .5) / h; p[axis] = way > 0 ? hi[axis] : lo[axis]; p[ua] = lo[ua] + (ud < 0 ? 1 - s : s) * (hi[ua] - lo[ua]); p[va] = lo[va] + (vd < 0 ? 1 - t : t) * (hi[va] - lo[va]); return p; };
    const world = p => V(p[0] - cube.origin[0], p[1] - cube.origin[1], p[2] - cube.origin[2]).applyMatrix4(matrix);
    const middle = world(point((w - 1) / 2, (h - 1) / 2)), radius = world(point(0, 0)).distanceTo(middle) + REACH;
    const lit = settings.look || settings.plain || m.glow ? NO_LIGHT : lightOf(), ao = m.ao * lit.corners / 100, power = lit.light / 100, sun = V(...(LIGHTS[lit.from] || LIGHTS.left)[1]).normalize(), facing = Math.max(0, n.dot(sun));
    const across = V().crossVectors(sun, Math.abs(sun.y) > .9 ? V(1, 0, 0) : V(0, 1, 0)).normalize(), high = V().crossVectors(across, sun), reach = radius - REACH;
    // Whatever is held in a hand moves too much to throw a shadow that stays.
    const casters = power && facing > .01 ? all.filter(b => { if (b.cube === cube || /^weapon/i.test(b.cube.parent.name || '')) return false; const way = b.centre.clone().sub(middle), along = way.dot(sun); return along > -b.radius - reach && way.addScaledVector(sun, -along).length() < (b.radius + reach) * 1.05 + Math.max(0, along) * .15; }) : [];
    const height = lit.ground ? Math.max(1, ...all.map(b => b.centre.y + b.radius * .5)) : 1;
    const near = ao ? all.filter(b => b.cube !== cube && b.centre.distanceTo(middle) < b.radius + radius && b.centre.clone().sub(middle).dot(n) > -b.radius) : [];
    const trim = settings.trim && settings.edges ? materialOf({material: settings.trim}) : null, torn = (settings.torn || 0) * k / 2, seam = settings.seam || '';
    const over = settings.texture && GENERATORS[settings.texture.type] ? settings.texture : null, generate = over && GENERATORS[over.type][1], big = over && Math.max(2, Math.round(over.size * k)), other = over && over.second ? materialOf({material: over.second}) : null;
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
        const p = point(x, y), W = world(p), at = (y * w + x) * 4;
        let shade = m.base + (settings.bright || 0) / 100 + (n.y > 0 ? .10 : .16) * n.y - .05 * n.z;
        shade += (over ? .5 : 1) * (m.grain * (noise(...p, u, seed) - .5) + m.blotch * (noise(...p, 3 * u, seed + 1) + noise(...p, 7 * u, seed + 2) - 1));
        if (side && h > 5) shade += m.sheen * (.5 - y / h);
        if (h > 3 && w > 2) {
            if (y === 0 && !(side && seam.includes('t'))) shade += m.edge; if (y === h - 1 && !(side && seam.includes('b'))) shade -= m.edge * (side ? .8 : -.4);
            if (x === 0) shade += m.edge * .45; if (x === w - 1) shade += m.edge * .2;
        }
        if (m.fold) shade += m.fold * Math.sin((W.x + W.z * .9) * 2.1 + Math.sin(W.y * .22) * 1.4) * (.6 + .4 * noise(...p, 2.5, seed + 5));
        if (m.scratch) { const s = noise(W.x + W.y * .5, W.y * .18, W.z + W.y * .5, .5, seed + 9); shade += s > .95 ? m.scratch : s < .04 ? -m.scratch : 0; }
        if (m.streak) shade += m.streak * (noise(p[0], p[1] * .12, p[2], u, seed + 11) - .5);
        if (m.pattern === 'mail') shade += ((x + y) % 2 ? -.12 : .16) - (y % 3 === 2 ? .14 : 0);
        if (m.pattern === 'wrap' && (x + y) % 4 < 1) shade -= .22;
        let second = 0;
        if (over) {
            const from = Math.floor(p[ua] * k + 1e-4), a = ud < 0 ? -1 - from : from, b = Math.floor(p[va] * k + 1e-4) * (side ? -1 : 1) - (side ? 1 : 0), made = over.turn ? generate(b, a, big, over.seed || 1) : generate(a, b, big, over.seed || 1);
            second = made[1]; shade += (second && !other && !made[0] ? -.6 : made[0]) * (second && other ? .16 : .36) * (over.depth ?? 80) / 100;
        }
        if (near.length) shade -= ao * (1 - lightAt(W.clone().addScaledVector(n, .12), n, near));
        if (power) shade += power * (.78 * facing * (facing > .01 ? sunAt(W.clone().addScaledVector(n, .12), sun, across, high, casters) : 0) - .36);
        if (lit.ground) shade -= lit.ground / 100 * .32 * (1 - clamp(W.y / height, 0, 1)) ** 1.4;
        let colour = second && other ? other.ramp[clamp(Math.round((shade - m.base + other.base) * (other.ramp.length - 1)), 0, other.ramp.length - 1)] : m.ramp[clamp(Math.round(shade * steps), 0, steps)], dark = 1;
        if (trim && h > 3 && w > 3) {
            const e = settings.edges, thick = Math.max(1, Math.round(k)), top = e.includes('t'), low = e.includes('b'), sides = e.includes('s');
            if (side ? top && y < thick || low && y >= h - thick || sides && (x === 0 || x === w - 1) : y === 0 || y === h - 1 || x === 0 || x === w - 1) {
                const s = trim.ramp.length - 1; colour = trim.ramp[clamp(Math.round((shade - m.base + trim.base + (y % 2 ? 0 : .06)) * s), 0, s)];
            } else if (side && h > 6 && (top && y === thick || low && y === h - thick - 1)) dark = .55;
        }
        let alpha = 255;
        if (torn) {
            const up = (p[1] - lo[1]) * k, cut = torn * (.55 * noise(W.x, 0, W.z, 1, own) + .3 * noise(W.x, 0, W.z, 2.5, own + 3) + .15 * noise(W.x, 0, W.z, .5, 4));
            if (!side ? face === 'down' : up < cut || noise(...p, 1, own + 8) > .94 && up < torn * 2.2) alpha = 0;
        }
        for (let i = 0; i < 3; i++) image.data[at + i] = colour[i] * dark;
        image.data[at + 3] = alpha;
    }
    return image;
}

/** Where a face lies in the texture, in pixels. */
function placeOf(cube, face, texture) {
    const f = cube.faces[face]; if (f.texture !== texture.uuid) return null;
    const s = texture.width / texture.getUVWidth(), [a, b, c, d] = f.uv.map(x => x * s);
    return {x: Math.round(Math.min(a, c)), y: Math.round(Math.min(b, d)), w: Math.round(Math.abs(c - a)), h: Math.round(Math.abs(d - b)), flipX: c < a, flipY: d < b};
}

/** Details stay where they are on the side of a cube that did not move. */
function shiftOf(cube, face, last, size, old) {
    const [, , ua, ud, va, vd] = FACES[face], [lo, hi] = boundsOf(cube);
    const one = (axis, dir, now, before) => {
        if (now === before || !last) return 0;
        const low = Math.abs(lo[axis] - last[0][axis]) < 1e-3, high = Math.abs(hi[axis] - last[1][axis]) < 1e-3, all = now - before;
        return low === high ? Math.floor(all / 2) : low === dir > 0 ? 0 : all;
    };
    return [one(ua, ud, size[0], old[0]), one(va, vd, size[1], old[1])];
}

let painting = false, waiting = 0;

/**
 * Paints these cubes. All others keep their pixels, and so does everything that was painted by hand on other layers,
 * even where the layout of the texture changes. own has pictures for faces without a material, and details what goes on the layer Details.
 */
async function paint(cubes, title, change, own, details) {
    if (painting) return say('Still painting');
    painting = true;
    try {
        if (!Modes.edit && !Modes.paint) Modes.options.edit.select();
        const before = new Map(cubes.map(c => [c, c.erethon_paint]));
        if (change) cubes.forEach(change);
        carry(usedMaterials(cubes));
        scene.updateMatrixWorld(true);
        const k = detail(), all = boxes(), jobs = [], done = new Map();
        for (const cube of cubes) { const s = settingsOf(cube); if (s && !isHitbox(cube)) for (const face in FACES) if (cube.faces[face].texture !== null) jobs.push([cube, s, face]); }
        let rest = performance.now();
        for (let i = 0; i < jobs.length; i++) {
            const [cube, s, face] = jobs[i];
            if (!done.has(cube)) done.set(cube, {});
            done.get(cube)[face] = paintFace(cube, s, face, k, all);
            if (performance.now() - rest > 40) { Blockbench.setProgress(i / jobs.length); await new Promise(r => setTimeout(r, 0)); rest = performance.now(); }
        }
        if (own) own.forEach((faces, cube) => done.set(cube, faces));
        const after = new Map(cubes.map(c => [c, c.erethon_paint]));
        before.forEach((value, cube) => cube.erethon_paint = value);
        apply(done, after, title, details);
    } finally { painting = false; Blockbench.setProgress(0); }
}

function apply(done, settings, title, details) {
    let texture = paintTexture(); const k = detail(), fresh = !texture;
    const tenants = [];
    for (const cube of Cube.all) {
        const images = done.get(cube);
        for (const face in FACES) {
            const old = texture && placeOf(cube, face, texture), image = images && images[face];
            if (!old && !image) continue;
            tenants.push({cube, face, old, image, size: image ? [image.width, image.height] : [old.w, old.h]});
        }
    }
    const elements = [...new Set([...settings.keys(), ...tenants.map(t => t.cube)])];
    // After opening a file no layer is selected, and Blockbench cannot undo to that.
    if (texture && texture.layers_enabled && !texture.selected_layer) texture.selected_layer = texture.layers.find(l => l.name === 'Details') || texture.layers.at(-1);
    Undo.initEdit({elements, textures: fresh ? [] : [texture], bitmap: true, selected_texture: true});
    settings.forEach((value, cube) => cube.erethon_paint = value);
    if (!tenants.length) { Undo.finishEdit(title, {elements, textures: fresh ? [] : [texture], bitmap: true}); return; }

    // Copies of a cube share its pixels at first, and then each needs its own.
    const taken = new Set(); let move = fresh;
    for (const t of tenants) {
        const key = t.old && `${t.old.x},${t.old.y}`, right = t.old && t.old.w === t.size[0] && t.old.h === t.size[1] && !t.old.flipX && !t.old.flipY && t.old.w > 0 && t.old.h > 0;
        if (!right || taken.has(key)) move = true;
        if (key) taken.add(key);
    }
    let size = texture ? texture.width : 64;
    if (move) {
        const order = [...tenants].sort((a, b) => b.size[1] - a.size[1] || b.size[0] - a.size[0]);
        for (size = 64; !pack(order, size); size *= 2) if (size >= 4096) { Undo.cancelEdit(); throw new Error('The texture is full'); }
    } else for (const t of tenants) t.at = [t.old.x, t.old.y];

    if (fresh) {
        texture = new Texture({name: (Project.name || 'model') + '.png', erethon_painted: true, internal: true});
        texture.width = texture.height = size; texture.canvas.width = texture.canvas.height = size; texture.add(false);
        texture.layers_enabled = true;
        for (const name of ['Materials', 'Details']) { const layer = new TextureLayer({name}, texture); layer.setSize(size, size); texture.layers.push(layer); }
    } else if (!texture.layers_enabled) {
        texture.activateLayers(false); texture.layers[0].name = 'Materials';
        const layer = new TextureLayer({name: 'Details'}, texture); layer.setSize(texture.width, texture.height); texture.layers.push(layer);
    }
    const base = texture.layers.find(l => l.name === 'Materials') || texture.layers[0];
    for (const layer of texture.layers) {
        if (move) {
            const source = document.createElement('canvas'); source.width = source.height = Math.max(1, texture.width);
            source.getContext('2d').drawImage(layer.canvas, layer.offset[0], layer.offset[1]);
            layer.setSize(size, size); layer.offset = [0, 0]; layer.ctx.imageSmoothingEnabled = false;
            for (const t of tenants) {
                if (!t.old || !t.old.w || !t.old.h || layer === base && t.image) continue;
                const was = settingsOf(t.cube), scale = was && was.detail ? k / was.detail : 1, fill = stretching && t.image, w = fill ? t.size[0] : Math.round(t.old.w * scale), h = fill ? t.size[1] : Math.round(t.old.h * scale);
                const [dx, dy] = t.image ? shiftOf(t.cube, t.face, was && was.box, t.size, [w, h]) : [0, 0], c = layer.ctx;
                c.save(); c.beginPath(); c.rect(...t.at, ...t.size); c.clip(); c.translate(t.at[0] + dx + (t.old.flipX ? w : 0), t.at[1] + dy + (t.old.flipY ? h : 0)); c.scale(t.old.flipX ? -1 : 1, t.old.flipY ? -1 : 1);
                c.drawImage(source, t.old.x, t.old.y, t.old.w, t.old.h, 0, 0, w, h); c.restore();
            }
        }
        if (layer === base) for (const t of tenants) if (t.image) layer.ctx.putImageData(t.image, ...t.at);
    }
    if (details) {
        const { ctx } = texture.layers.find(l => l.name === 'Details') || texture.layers.at(-1); ctx.imageSmoothingEnabled = false;
        for (const t of tenants) { const image = details.get(t.cube) && details.get(t.cube)[t.face]; if (image) { ctx.clearRect(...t.at, ...t.size); ctx.drawImage(image, ...t.at, ...t.size); } }
    }
    texture.width = texture.height = size; texture.uv_width = texture.uv_height = size;
    const unit = Format.per_texture_uv_size ? 1 : Project.texture_width / size;
    for (const cube of new Set(tenants.map(t => t.cube))) {
        if (cube.box_uv) cube.setUVMode(false);
        cube.autouv = 0;
        const s = settingsOf(cube);
        if (s && done.has(cube)) {
            cube.erethon_paint = JSON.stringify({...s, detail: k, box: boundsOf(cube)});
            if (cube.light_emission !== undefined) cube.light_emission = glowOf(cube);
        }
    }
    for (const t of tenants) {
        const f = t.cube.faces[t.face];
        f.extend({texture: texture.uuid, rotation: 0, uv: [t.at[0], t.at[1], t.at[0] + t.size[0], t.at[1] + t.size[1]].map(x => x * unit)});
    }
    texture.selected_layer = texture.layers.find(l => l.name === 'Details') || texture.layers.at(-1);
    texture.updateLayerChanges(true); texture.saved = false;
    Undo.finishEdit(title, {elements, textures: [texture], bitmap: true, selected_texture: true});
    if (fresh) texture.select();
    Canvas.updateView({elements, element_aspects: {geometry: true, faces: true, uv: true}});
    UVEditor.loadData();
}

function pack(order, size) {
    let x = 0, y = 0, shelf = 0;
    for (const t of order) {
        const [w, h] = t.size; if (w > size) return false;
        if (x + w > size) { x = 0; y += shelf; shelf = 0; }
        if (y + h > size) return false;
        t.at = [x, y]; x += w; shelf = Math.max(shelf, h);
    }
    return true;
}

const repaint = () => { const cubes = cubesOf().filter(settingsOf); if (!cubes.length) return say('Choose materials for some cubes first'); return paint(cubes, 'Paint all materials'); };
const give = (cube, settings) => { cube.erethon_paint = JSON.stringify({...settingsOf(cube), ...settings}); };

// -- Bones

const ROLES = {'': 'Nothing special', foot: 'Foot, stays on the ground', cloth: 'Cloth, hangs and swings', hair: 'Hair or strap, keeps its shape', tail: 'Tail, wags'};
const swings = bone => bone.erethon_role === 'cloth' || bone.erethon_role === 'hair' || bone.erethon_role === 'tail';
const isBone = node => node instanceof Group;
const named = name => Group.all.find(g => g.name.toLowerCase() === name) || Group.all.find(g => g.name.toLowerCase() === 'h_' + name);
function freeName(name, but) { const has = n => Group.all.some(g => g !== but && g.name.toLowerCase() === n.toLowerCase()); if (!has(name)) return name; let i = 2; while (has(name + '_' + i)) i++; return name + '_' + i; }
function restPose() { Animator.showDefaultPose(); scene.updateMatrixWorld(true); }
const pivotOf = bone => new THREE.Vector3().setFromMatrixPosition(bone.mesh.matrixWorld);
const turnOf = node => new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().extractRotation(node.matrixWorld));

const HUMAN = {
    // name: [parent, pivot, role]
    body: [null, [0, 0, 0]], hips: ['body', [0, 24, 0]], chest: ['hips', [0, 28, 0]], h_head: ['chest', [0, 38.5, 0]],
    arm_r: ['chest', [5.4, 36.6, 0]], forearm_r: ['arm_r', [5.4, 30.8, .15]], hand_r: ['forearm_r', [5.4, 25, 0]], arm_l: ['chest', [-5.4, 36.6, 0]], forearm_l: ['arm_l', [-5.4, 30.8, .15]], hand_l: ['forearm_l', [-5.4, 25, 0]],
    leg_r: ['hips', [2.2, 24, 0]], shin_r: ['leg_r', [2.2, 13.4, -.4]], foot_r: ['shin_r', [2.2, 3, 0], 'foot'], leg_l: ['hips', [-2.2, 24, 0]], shin_l: ['leg_l', [-2.2, 13.4, -.4]], foot_l: ['shin_l', [-2.2, 3, 0], 'foot']};
const HUMAN_CUBES = [
    // bone, from, to, material, more settings. r becomes l on the other side.
    ['hips', [-3.7, 21.5, -2.3], [3.7, 25.6, 2.3], 'leather'], ['chest', [-3.6, 25.4, -2.1], [3.6, 30, 2.1], 'cloth'], ['chest', [-4.3, 29.6, -2.6], [4.3, 38, 2.6], 'cloth'], ['chest', [-1.7, 37.6, -1.6], [1.7, 39.4, 1.6], 'skin'],
    ['h_head', [-3.6, 38.8, -3.8], [3.6, 46, 3.4], 'skin'], ['h_head', [-3.9, 43.4, -3.2], [3.9, 46.6, 3.9], 'hair'], ['h_head', [-3.8, 39.6, 1.2], [3.8, 43.5, 3.8], 'hair'],
    ['arm_r', [4, 30.6, -1.7], [7, 38, 1.7], 'cloth'], ['forearm_r', [4.2, 24.9, -1.5], [6.8, 31, 1.5], 'leather'], ['hand_r', [4.3, 22.4, -1.4], [6.7, 25.2, 1.4], 'skin'],
    ['leg_r', [.4, 13.2, -1.9], [4, 24, 1.9], 'cloth', {bright: -10}], ['shin_r', [.6, 3, -1.7], [3.8, 13.6, 1.7], 'leather'], ['foot_r', [.5, 0, -3.8], [3.9, 3.4, 1.9], 'leather', {bright: -8}]];
const BEAST = {
    body: [null, [0, 0, 0]], hips: ['body', [0, 13, 5]], chest: ['hips', [0, 13.5, -1]], neck: ['chest', [0, 15.5, -9]], h_head: ['neck', [0, 18.5, -12.5]], jaw: ['h_head', [0, 17.4, -14]],
    leg_front_r: ['chest', [3, 12, -7]], shin_front_r: ['leg_front_r', [3, 6.6, -6.4]], foot_front_r: ['shin_front_r', [3, 1.4, -7], 'foot'], leg_back_r: ['hips', [3, 12, 8]], shin_back_r: ['leg_back_r', [3, 6.8, 6.8]], foot_back_r: ['shin_back_r', [3, 1.4, 8], 'foot'],
    leg_front_l: ['chest', [-3, 12, -7]], shin_front_l: ['leg_front_l', [-3, 6.6, -6.4]], foot_front_l: ['shin_front_l', [-3, 1.4, -7], 'foot'], leg_back_l: ['hips', [-3, 12, 8]], shin_back_l: ['leg_back_l', [-3, 6.8, 6.8]], foot_back_l: ['shin_back_l', [-3, 1.4, 8], 'foot'],
    tail_1: ['hips', [0, 15.5, 10.6], 'tail'], tail_2: ['tail_1', [0, 14.9, 14.2], 'tail'], tail_3: ['tail_2', [0, 14.3, 17.8], 'tail']};
const BEAST_CUBES = [
    ['hips', [-3.6, 9.6, -1.5], [3.6, 16.4, 11], 'fur'], ['hips', [-3, 8.8, -1], [3, 10.2, 8.5], 'belly'], ['chest', [-4.4, 8.6, -10.5], [4.4, 17.4, .5], 'fur'], ['chest', [-3.4, 7.8, -9.5], [3.4, 9.2, 0], 'belly'],
    ['neck', [-3, 13.6, -13.6], [3, 20, -8.4], 'fur'], ['h_head', [-3.4, 16.4, -17], [3.4, 22.4, -11.6], 'fur'], ['h_head', [-1.9, 17.4, -22], [1.9, 20.4, -16.8], 'fur', {bright: 6}], ['jaw', [-1.6, 15.8, -21], [1.6, 17.3, -13.6], 'fur', {bright: -8}], ['h_head', [1.6, 22, -14], [3.5, 25.6, -12.6], 'fur', {bright: -10}, true],
    ['leg_front_r', [1.3, 6, -8.9], [4.7, 13.4, -5.4], 'fur'], ['shin_front_r', [1.8, 1, -8.3], [4.2, 7.2, -5.9], 'fur', {bright: -6}], ['foot_front_r', [1.5, 0, -9.6], [4.5, 1.8, -5.8], 'fur', {bright: -12}],
    ['leg_back_r', [1.2, 6, 5.7], [4.7, 13.4, 10], 'fur'], ['shin_back_r', [1.8, 1, 6.5], [4.2, 7.2, 9], 'fur', {bright: -6}], ['foot_back_r', [1.5, 0, 5.4], [4.5, 1.8, 9.2], 'fur', {bright: -12}],
    ['tail_1', [-1.2, 14.2, 10.6], [1.2, 16.6, 14.6], 'fur'], ['tail_2', [-1, 13.6, 14.2], [1, 16, 18.2], 'fur', {bright: -5}], ['tail_3', [-.8, 13, 17.8], [.8, 15.4, 21.8], 'fur', {bright: -10, torn: 1}]];
const WEAPONS = {
    sword: [[[4.7, 21.6, 2.6], [6.1, 23, -2.8], 'grip'], [[3.4, 21.2, -3.6], [7.4, 23.4, -2.8], 'gold'], [[5.1, 21.2, -24], [5.7, 23.4, -3.6], 'steel']],
    greatsword: [[[4.7, 21.6, 5.6], [6.1, 23, -3], 'grip'], [[2.4, 21, -4], [8.4, 23.6, -3], 'gold'], [[5, 20.6, -34], [5.8, 24, -4], 'steel'], [[4.4, 21.3, 5.6], [6.4, 23.3, 7], 'gold']],
    axe: [[[4.8, 21.7, 6], [6, 22.9, -16], 'wood'], [[5, 17.4, -16.4], [5.8, 23.6, -10.4], 'steel'], [[4.6, 21.4, -16.6], [6.2, 23.2, -10.2], 'iron']],
    spear: [[[4.9, 21.8, 14], [5.9, 22.8, -24], 'wood'], [[4.6, 21.5, -26], [6.2, 23.1, -24], 'gold'], [[5.1, 21.2, -33], [5.7, 23.4, -26], 'steel']],
    staff: [[[4.8, 21.7, 12], [6, 22.9, -20], 'wood'], [[4, 20.9, -24], [6.8, 23.7, -20], 'gold'], [[4.5, 21.4, -27], [6.3, 23.2, -24], 'flame']]};

const flip = (p, on) => on ? [-p[0], p[1], p[2]] : p;
const lowHigh = (a, b) => [a.map((x, i) => round(Math.min(x, b[i]))), a.map((x, i) => round(Math.max(x, b[i])))];

async function newCreature(o) {
    if (!Project || Outliner.elements.length || Group.all.length) { newProject(Formats.free); Project.name = 'creature'; }
    const human = o.body === 'human', bones = {}, parts = [], scale = o.height * 16 / (human ? 46.6 : 22.4), broad = {slim: .86, normal: 1, broad: 1.24}[o.build];
    // The bodies above are tall and slim. Those of Minecraft have short legs, big heads and thick limbs.
    const tall = clamp((o.tall || 0) / 100, 0, 1), mix = (short, long) => short + (long - short) * tall;
    const heights = human ? [[0, 0], [24, mix(17.5, 24)], [38.8, mix(34.95, 38.8)], [46.6, 46.6]] : [[0, 0], [9, mix(6.6, 9)], [22.4, 22.4]];
    const tallness = y => { let i = 1; while (i < heights.length - 1 && y > heights[i][0]) i++; const [a, b] = [heights[i - 1], heights[i]]; return a[1] + (y - a[0]) / (b[0] - a[0]) * (b[1] - a[1]); };
    // Broad bodies are wider everywhere, but no taller.
    const wide = scale * broad * mix(human ? 1.55 : 1.25, 1), place = (p, head) => [p[0] * wide, tallness(p[1]) * scale, p[2] * scale * (human ? broad * mix(head ? 1.55 : 1.25, 1) : 1)];
    Undo.initEdit({outliner: true, elements: [], groups: []});
    const bone = (name, parent, pivot, role) => { const g = new Group({name: freeName(name), origin: pivot.map(x => round(x)), erethon_role: role || ''}); g.addTo(parent ? bones[parent] : 'root').init(); g.isOpen = false; return bones[name] = g; };
    const cube = (parent, a, b, material, more = {}) => {
        const [from, to] = lowHigh(a, b), c = new Cube({name: `${parent.name}_${material}`, from, to, origin: parent.origin.slice(), box_uv: false, autouv: 0});
        c.addTo(parent).init(); c.erethon_paint = JSON.stringify({material, ...more}); parts.push(c); return c; };
    for (const [name, [parent, pivot, role]] of Object.entries(human ? HUMAN : BEAST)) bone(name, parent, place(pivot), role);
    for (const [on, a, b, material, more, both] of human ? HUMAN_CUBES : BEAST_CUBES) for (const other of on.endsWith('_r') || both ? [false, true] : [false])
        cube(bones[other ? on.replace(/_r$/, '_l') : on], place(flip(a, other), on === 'h_head'), place(flip(b, other), on === 'h_head'), material, more);
    if (human && o.cape) for (let i = 0; i < 4; i++) {
        const top = 37 - i * 7, b = bone(`cape_${i + 1}`, i ? `cape_${i}` : 'chest', place([0, top, 2.9]), 'cloth');
        cube(b, place([-4.4 - i * .4, top - 7.1, 2.9]), place([4.4 + i * .4, top, 3.7]), 'cloth', {color: '#7a2430', seam: (i ? 't' : '') + (i < 3 ? 'b' : ''), ...i === 3 ? {torn: 4} : {}, ...i ? {} : {trim: 'gold', edges: 't'}});
    }
    if (human && WEAPONS[o.weapon]) {
        const hand = place([5.4, 22.3, 0]), size = scale * mix(1.2, 1), b = bone('weapon', 'hand_r', hand);
        // A weapon keeps its proportions on broad bodies.
        const hold = p => [hand[0] + (p[0] - 5.4) * size, hand[1] + (p[1] - 22.3) * size, p[2] * size];
        for (const [a, c, material] of WEAPONS[o.weapon]) cube(b, hold(a), hold(c), material);
    }
    addHitbox(parts);
    Undo.finishEdit('New creature', {outliner: true, elements: Cube.all, groups: Group.all});
    Canvas.updateAll();
    await paint(parts, 'Paint the new creature');
    drawFace(parts.find(c => c.parent === bones.h_head), human);
    if (o.moves) for (const kind of ['idle', 'walk']) await addMove({kind, much: 100, speed: 100, finish: true});
    Modes.options.edit.select();
}

/** Simple eyes on the layer for details, as a start for a real face. */
function drawFace(cube, human) {
    const texture = paintTexture(), layer = texture.layers.find(l => l.name === 'Details'), k = detail();
    Undo.initEdit({textures: [texture], bitmap: true});
    const draw = (face, spots) => { const p = placeOf(cube, face, texture); for (const [x, y, w, h, colour] of spots) { layer.ctx.fillStyle = colour; layer.ctx.fillRect(p.x + Math.round(x * p.w), p.y + Math.round(y * p.h), Math.max(1, Math.round(w * p.w)), Math.max(1, Math.round(h * p.h))); } };
    if (human) draw('north', [.14, .6].flatMap(x => [[x, .5, .26, .1 / k * 2, '#e8e2d8'], [x + (x < .5 ? .13 : 0), .5, .13, .1 / k * 2, '#26304a'], [x, .4, .26, .07 / k * 2, '#1f1a1e']]).concat([[.36, .8, .28, .06, '#8a4a3c']]));
    else { draw('west', [[.12, .3, .16, .14, '#f0b040'], [.12, .3, .07, .14, '#1a1210']]); draw('east', [[.72, .3, .16, .14, '#f0b040'], [.81, .3, .07, .14, '#1a1210']]); }
    texture.updateLayerChanges(true); Undo.finishEdit('Draw eyes', {textures: [texture], bitmap: true});
}

function addHitbox(cubes) {
    scene.updateMatrixWorld(true); const box = new THREE.Box3(); restPose();
    for (const c of cubes.length ? cubes : cubesOf()) if (!/^weapon/.test(c.parent.name || '')) box.expandByObject(c.mesh);
    const w = round(clamp(Math.min(box.max.x - box.min.x, box.max.z - box.min.z) * 1.1, 4, 160), 1), h = round(clamp(box.max.y, 4, 320), 1);
    let group = Group.all.find(g => g.name.toLowerCase() === 'hitbox'); if (!group) { group = new Group({name: 'hitbox', origin: [0, 0, 0]}); group.addTo('root').init(); }
    const c = new Cube({name: 'hitbox', from: [-w / 2, 0, -w / 2], to: [w / 2, h, w / 2], visibility: false}); c.addTo(group).init(); group.visibility = false; Canvas.updateVisibility(); return c;
}

/** Puts cubes that lie around freely into the bone that is closest. */
function sortLoose() {
    const loose = Cube.all.filter(c => !isBone(c.parent)), bones = Group.all.filter(g => !isHitbox(g) && g.children.some(c => c instanceof Cube || isBone(c)));
    if (!loose.length) return 0;
    if (!bones.length) { const b = new Group({name: 'body', origin: [0, 0, 0]}); b.addTo('root').init(); bones.push(b); }
    restPose(); const spot = V();
    for (const cube of loose) {
        cube.mesh.geometry.computeBoundingBox(); const at = cube.mesh.geometry.boundingBox.getCenter(V()).applyMatrix4(cube.mesh.matrixWorld);
        let best = null, near = Infinity;
        for (const bone of bones) {
            const start = pivotOf(bone), ends = bone.children.filter(isBone).map(pivotOf);
            for (const other of bone.children) if (other instanceof Cube && other.mesh) { other.mesh.geometry.computeBoundingBox(); ends.push(other.mesh.geometry.boundingBox.getCenter(V()).applyMatrix4(other.mesh.matrixWorld)); }
            for (const end of ends.length ? ends : [start]) { new THREE.Line3(start, end).closestPointToPoint(at, true, spot); const far = spot.distanceTo(at) + (bone.name === 'body' ? 4 : 0); if (far < near) { near = far; best = bone; } }
        }
        moveInto(cube, best);
    }
    return loose.length;
}

/** Moves a cube to another bone without moving it in the world, as long as that bone is not turned. */
function moveInto(cube, bone) { cube.addTo(bone); cube.preview_controller.updateTransform(cube); }

/** Cuts a cube into a chain of bones that can swing. */
function cutIntoChain(cube, o) {
    const parent = isBone(cube.parent) ? cube.parent : null, [lo, hi] = [cube.from.slice(), cube.to.slice()], axis = o.along === 'y' ? 1 : o.along === 'x' ? 0 : 2;
    // A chain goes down, or away from the middle of the model.
    const back = axis === 1 || lo[axis] + hi[axis] < 2 * (parent ? parent.origin[axis] : 0), step = (hi[axis] - lo[axis]) / o.pieces, settings = settingsOf(cube), made = [];
    const turn = new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(...cube.rotation.map(x => x * RAD), 'ZYX')), origin = V(...cube.origin);
    let bone = parent || 'root';
    for (let i = 0; i < o.pieces; i++) {
        const from = lo.slice(), to = hi.slice(), start = back ? hi[axis] - i * step : lo[axis] + i * step;
        if (back) { to[axis] = start; from[axis] = start - step; } else { from[axis] = start; to[axis] = start + step; }
        const top = from.map((x, a) => (x + to[a]) / 2); top[axis] = start; if (axis === 1) top[2] = from[2];
        const g = new Group({name: freeName(`${o.name}_${i + 1}`), origin: V(...top).sub(origin).applyMatrix4(turn).add(origin).toArray().map(x => round(x)), erethon_role: o.role}); g.addTo(bone).init(); bone = g; g.isOpen = true;
        const c = new Cube({name: `${o.name}_${i + 1}`, from: from.map(x => round(x)), to: to.map(x => round(x)), rotation: cube.rotation.slice(), origin: cube.origin.slice(), box_uv: false, autouv: 0}); c.addTo(g).init(); made.push(c);
        if (settings) {
            const s = {...settings}; delete s.box; if (i < o.pieces - 1) delete s.torn;
            if (s.edges) s.edges = s.edges.split('').filter(e => e === 's' || e === 't' && i === 0 || e === 'b' && i === o.pieces - 1).join('');
            // Where the pieces meet, nothing should show it.
            s.seam = (i ? 't' : '') + (i < o.pieces - 1 ? 'b' : '');
            c.erethon_paint = JSON.stringify(s);
        }
    }
    cube.remove(); return made;
}

let stretching = false;

/** Changes the size of a finished model, with its bones, animations and everything painted by hand. */
async function resize(o) {
    if (!Modes.edit) Modes.options.edit.select();
    const all = legs(), hip = all.length ? Math.max(...all.map(l => l.hip.y)) : 0, up = o.height / 100, leg = up * o.legs / 100, wide = o.width / 100, cubes = Cube.all.slice(), groups = Group.all.slice(), animations = Animation.all.slice();
    // The legs grow down to the ground, and everything above moves along with them.
    const map = p => [p[0] * wide, p[1] <= hip ? p[1] * leg : hip * leg + (p[1] - hip) * up, p[2] * wide];
    Undo.initEdit({outliner: true, elements: cubes, groups, animations});
    for (const cube of cubes) {
        const [a, b, c] = [cube.from, cube.to, cube.origin].map(p => p.slice()), to = map(c);
        // Turned cubes keep their shape, or they would be crooked.
        const [from, end] = cube.rotation.every(x => Math.abs(x) < .01) ? [map(a), map(b)] : [a, b].map(p => p.map((x, i) => to[i] + (x - c[i]) * (i === 1 ? up : wide)));
        cube.from = from.map(x => round(x)); cube.to = end.map(x => round(x)); cube.origin = to.map(x => round(x));
    }
    for (const group of groups) group.origin = map(group.origin).map(x => round(x));
    for (const animation of animations) for (const id in animation.animators) for (const key of animation.animators[id].keyframes) if (key.channel === 'position')
        for (const point of key.data_points) for (const [axis, factor] of [['x', wide], ['y', leg], ['z', wide]]) if (!isNaN(Number(point[axis]))) point[axis] = String(round(Number(point[axis]) * factor, 3));
    Undo.finishEdit('Resize', {outliner: true, elements: cubes, groups, animations}); Canvas.updateAll();
    if (cubes.some(settingsOf)) { stretching = true; try { await paint(cubesOf().filter(settingsOf), 'Paint after resizing'); } finally { stretching = false; } }
}

function dialogResize() {
    const slider = label => ({label, type: 'range', value: 100, min: 40, max: 250, step: 5, editable_range_label: true});
    new Dialog({id: 'erethon_resize', title: 'Resize', form: {height: slider('Height in percent'), width: slider('Width in percent'), legs: slider('Length of legs in percent')}, onConfirm(f) { this.hide(); guard(resize)(f); }}).show();
}

/** A halo, ring or collar out of straight pieces. */
function ring(o) {
    const parent = isBone(o.on) ? o.on : 'root', made = [], step = (o.end - o.start) / o.pieces, length = 2 * o.radius * Math.tan(step * RAD / 2) + .25;
    for (let i = 0; i < o.pieces; i++) {
        const angle = o.start + step * (i + .5), quarter = Math.round(angle / 90), rest = angle - quarter * 90, long = quarter % 2 !== 0;
        const mid = [o.radius * Math.cos(angle * RAD), o.radius * Math.sin(angle * RAD)], half = long ? [length / 2, o.thick / 2] : [o.thick / 2, length / 2];
        const flat = o.lies === 'flat', at = flat ? [o.at[0] + mid[0], o.at[1], o.at[2] - mid[1]] : [o.at[0] + mid[0], o.at[1] + mid[1], o.at[2]], size = flat ? [half[0], o.depth / 2, half[1]] : [half[0], half[1], o.depth / 2];
        const c = new Cube({name: 'ring', from: at.map((x, a) => round(x - size[a])), to: at.map((x, a) => round(x + size[a])), origin: at.map(x => round(x)), rotation: flat ? [0, round(rest), 0] : [0, 0, round(rest)], box_uv: false, autouv: 0});
        c.addTo(parent).init(); c.erethon_paint = JSON.stringify({material: o.material}); made.push(c);
    }
    return made;
}

// -- Motion

const animatorOf = (animation, bone) => animation.getBoneAnimator(bone);
function setKeys(animation, bone, channel, keys, how = 'linear') {
    const animator = animatorOf(animation, bone); animator[channel].slice().forEach(k => k.remove ? k.remove() : 0); animator[channel].splice(0);
    for (const [tick, value, own] of keys) animator.addKeyframe({channel, time: round(tick / 20), interpolation: own || how, data_points: [{x: round(value[0], 3), y: round(value[1], 3), z: round(value[2], 3)}]});
}

/** Goes through an animation tick by tick, with everything standing where it is at that moment. */
function sample(animation, from, to, step, visit) {
    const time = Timeline.time;
    for (let t = from; t <= to; t += step) {
        Timeline.time = t / 20; Animator.showDefaultPose(true); Animator.stackAnimations([animation], false); scene.updateMatrixWorld(true); visit(t);
    }
    Timeline.time = time; Animator.preview();
}

/** The turn a keyframe needs, close to the one before it. */
function keyFor(local, bone, last) {
    const e = new THREE.Euler().setFromQuaternion(local, 'ZYX'), own = bone.rotation, near = (v, l) => v + 360 * Math.round((l - v) / 360);
    const a = [e.x, e.y, e.z].map((x, i) => x / RAD - own[i]), b = [e.x + Math.PI, Math.PI - e.y, e.z + Math.PI].map((x, i) => x / RAD - own[i]), l = last || [0, 0, 0];
    const [p, q] = [a, b].map(s => s.map((x, i) => near(x, l[i]))), far = s => s.reduce((sum, x, i) => sum + Math.abs(x - l[i]), 0);
    return far(p) <= far(q) ? p : q;
}

/** Leaves out every key that a straight line between its neighbours replaces. */
function thin(points, tolerance) {
    const keep = new Set([0, points.length - 1]), todo = [[0, points.length - 1]];
    while (todo.length) {
        const [a, b] = todo.pop(); if (b - a < 2) continue; let worst = 0, at = a;
        for (let i = a + 1; i < b; i++) { const t = (i - a) / (b - a); for (let c = 0; c < 3; c++) { const off = Math.abs(points[i][1][c] - points[a][1][c] - (points[b][1][c] - points[a][1][c]) * t); if (off > worst) { worst = off; at = i; } } }
        if (worst > tolerance) { keep.add(at); todo.push([a, at], [at, b]); }
    }
    return [...keep].sort((a, b) => a - b).map(i => points[i]);
}

/** The two halves of every leg that ends in a foot, as they stand at rest. */
function legs() {
    restPose(); const found = [];
    for (const foot of Group.all.filter(g => g.erethon_role === 'foot')) {
        const lower = foot.parent, upper = lower && lower.parent; if (!isBone(lower) || !isBone(upper) || !isBone(upper.parent)) continue;
        const [hip, knee, ankle] = [upper, lower, foot].map(pivotOf), line = ankle.clone().sub(hip).normalize(), bend = knee.clone().sub(hip); bend.addScaledVector(line, -bend.dot(line));
        const pole = bend.length() > .15 ? bend.normalize() : V(0, 0, -1);
        found.push({foot, lower, upper, hip, ankle, pole, a: hip.distanceTo(knee), b: knee.distanceTo(ankle), knee, turns: [upper, lower, foot].map(g => turnOf(g.mesh)), rest: turnOf(upper.parent.mesh)});
    }
    return found;
}

function frame(along, pole) {
    const x = V().crossVectors(along, pole).normalize(), z = V().crossVectors(x, along).normalize();
    return new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().makeBasis(x, along.clone(), z));
}

/** Bends a leg so that its foot is at the target. tip lowers the toes. */
function bendLeg(leg, target, tip = 0, spin) {
    const base = turnOf(leg.upper.parent.mesh), hip = pivotOf(leg.upper), way = target.clone().sub(hip), far = clamp(way.length(), Math.abs(leg.a - leg.b) + .3, (leg.a + leg.b) * .998); way.normalize();
    // The knee follows the body when that turns.
    const pole = leg.pole.clone(); if (spin) pole.applyQuaternion(spin);
    const side = pole.clone().addScaledVector(way, -pole.dot(way)).normalize(), along = (leg.a ** 2 - leg.b ** 2 + far ** 2) / (2 * far);
    const knee = hip.clone().addScaledVector(way, along).addScaledVector(side, Math.sqrt(Math.max(0, leg.a ** 2 - along ** 2))), ankle = hip.clone().addScaledVector(way, far);
    const turned = (from, to, a, b, rest) => frame(b.clone().sub(a).normalize(), pole).multiply(frame(to.clone().sub(from).normalize(), leg.pole).invert()).multiply(rest);
    const upper = turned(leg.hip, leg.knee, hip, knee, leg.turns[0]), lower = turned(leg.knee, leg.ankle, knee, ankle, leg.turns[1]);
    const foot = new THREE.Quaternion().setFromAxisAngle(V(1, 0, 0), -tip * RAD); if (spin) foot.premultiply(spin); foot.multiply(leg.turns[2]);
    return [base.invert().multiply(upper), upper.clone().invert().multiply(lower), lower.clone().invert().multiply(foot)];
}

/** Writes the keys of all legs. where gives the place of a foot at a tick: x, y and z from where it stands, and how far its toes are down. */
function moveLegs(animation, where) {
    const all = legs(), ticks = Math.round(animation.length * 20); if (!all.length) return 0;
    for (const leg of all) for (const bone of [leg.upper, leg.lower, leg.foot]) for (const channel of ['rotation', 'position']) setKeys(animation, bone, channel, []);
    const keys = all.map(() => [[], [], []]);
    sample(animation, 0, ticks, 1, t => all.forEach((leg, i) => {
        const [x, y, z, tip] = where(leg, t, i), turns = bendLeg(leg, leg.ankle.clone().add(V(x, y, z)), tip);
        [leg.upper, leg.lower, leg.foot].forEach((bone, part) => { const list = keys[i][part]; list.push([t, keyFor(turns[part], bone, list.length ? list.at(-1)[1] : null)]); });
    }));
    all.forEach((leg, i) => [leg.upper, leg.lower, leg.foot].forEach((bone, part) => setKeys(animation, bone, 'rotation', thin(keys[i][part], .4))));
    return all.length;
}

/** Chains of bones that swing by themselves. */
function chains() {
    restPose(); const found = [], used = new Set();
    const walk = node => { for (const bone of node.children || node) { if (!isBone(bone) || isHitbox(bone)) continue;
        if (swings(bone) && !used.has(bone)) {
            const bones = [bone]; for (let next = bone; next = next.children.find(c => isBone(c) && c.erethon_role === bone.erethon_role);) bones.push(next);
            bones.forEach(b => used.add(b));
            if (isBone(bone.parent)) {
                const points = bones.map(pivotOf), box = new THREE.Box3(), last = bones.at(-1); last.children.forEach(c => { if (c instanceof Cube) box.expandByObject(c.mesh); });
                const middle = box.isEmpty() ? points.at(-1).clone().add(V(0, -4, 0)) : box.getCenter(V()), end = middle.clone().sub(points.at(-1)); points.push(points.at(-1).clone().add(end.length() > .2 ? end.multiplyScalar(2) : V(0, -4, 0)));
                const back = turnOf(bone.parent.mesh).invert(), root = points[0].clone().sub(pivotOf(bone.parent)), away = V(root.x, 0, root.z);
                found.push({role: bone.erethon_role, bones, on: bone.parent, root: root.applyQuaternion(back), length: bones.map((b, i) => points[i].distanceTo(points[i + 1])), rest: points.slice(1).map((p, i) => p.clone().sub(points[i]).normalize().applyQuaternion(back)),
                    turns: bones.map(b => back.clone().multiply(turnOf(b.mesh))), away: (away.length() > .5 ? away.normalize() : V(0, 0, 1)).applyQuaternion(back), phase: found.length * 1.3});
            }
        }
        walk(bone);
    } };
    walk(Outliner.root); return found;
}

const FEEL = {cloth: {fall: 300, stiff: 9, drag: .95}, hair: {fall: 40, stiff: 130, drag: .93}, tail: {fall: 0, stiff: 95, drag: .94}};

/** Lets cloth, hair and tails follow the motion of everything else. */
function swing(animation, o) {
    const all = chains(), ticks = Math.round(animation.length * 20), loop = animation.loop === 'loop'; if (!all.length) return 0;
    for (const chain of all) for (const bone of chain.bones) for (const channel of ['rotation', 'position']) setKeys(animation, bone, channel, []);
    // Where every chain hangs at each tick. One that hangs on another chain has to wait until that one is done.
    const inner = all.filter(c => !swings(c.on)), outer = all.filter(c => swings(c.on));
    for (const group of [inner, outer]) {
        if (!group.length) continue;
        const places = group.map(() => []);
        sample(animation, 0, ticks, 1, t => group.forEach((chain, i) => places[i][t] = [pivotOf(chain.on), turnOf(chain.on.mesh)]));
        group.forEach((chain, i) => { const frames = hang(chain, places[i], ticks, loop, o); chain.bones.forEach((bone, part) => { const list = []; frames.forEach((f, t) => list.push([t, keyFor(f[part], bone, list.length ? list.at(-1)[1] : null)])); setKeys(animation, bone, 'rotation', thin(list, .5)); }); });
    }
    return all.length;
}

function hang(chain, places, ticks, loop, o) {
    const feel = FEEL[chain.role], much = o.much / 100, n = chain.bones.length, steps = 4, dt = 1 / 20 / steps, cycle = Math.max(1, ticks), warm = loop ? cycle * Math.ceil(60 / cycle) : 40, frames = [];
    const at = t => { t = loop ? (t % cycle + cycle) % cycle : clamp(t, 0, ticks); const a = Math.floor(t), b = Math.min(ticks, a + 1), w = t - a; return [places[a][0].clone().lerp(places[b][0], w), places[a][1].clone().slerp(places[b][1], w)]; };
    let x = null, old = null;
    for (let tick = -warm; tick <= ticks; tick++) {
        let base;
        for (let s = 0; s < steps; s++) {
            const t = tick - 1 + (s + 1) / steps; base = at(t); const [origin, turn] = base, root = chain.root.clone().applyQuaternion(turn).add(origin), away = chain.away.clone().applyQuaternion(turn);
            const goal = [root]; chain.rest.forEach((d, i) => { const way = d.clone(); if (chain.role === 'tail') way.applyAxisAngle(V(0, 1, 0), .16 * much * Math.sin(t / cycle * Math.PI * 2 * Math.max(1, Math.round(cycle / 30)) - i * .7) * (i + 1)); goal.push(goal[i].clone().addScaledVector(way.applyQuaternion(turn), chain.length[i])); });
            if (!x) { x = goal.map(p => p.clone()); old = goal.map(p => p.clone()); }
            const wind = o.wind * (1 + .35 * Math.sin(t * .31 + chain.phase) + .2 * Math.sin(t * .83 + chain.phase * 2)), next = [root];
            for (let i = 1; i <= n; i++) {
                const move = x[i].clone().sub(old[i]).multiplyScalar(feel.drag).clampLength(0, 4), push = goal[i].clone().sub(x[i]).multiplyScalar(feel.stiff / i / Math.max(.2, much));
                next.push(x[i].clone().add(move).addScaledVector(push.add(V(0, -feel.fall, wind * (chain.role === 'cloth' ? 1 : .4))), dt * dt));
            }
            for (let turn3 = 0; turn3 < 3; turn3++) for (let i = 1; i <= n; i++) {
                const way = next[i].clone().sub(next[i - 1]).normalize(); if (chain.role === 'cloth' && way.y > .25) { way.y = .25; way.normalize(); }
                next[i].copy(next[i - 1]).addScaledVector(way, chain.length[i - 1]);
                // Nothing swings through the body.
                const in_ = goal[i].clone().sub(next[i]).dot(away); if (in_ > 0 && chain.role === 'cloth') next[i].addScaledVector(away, in_);
                if (next[i].y < .4) next[i].y = .4;
            }
            for (let i = 1; i <= n; i++) next[i].sub(next[i - 1]).setLength(chain.length[i - 1]).add(next[i - 1]);
            old = x; x = next;
        }
        if (tick < 0) continue;
        const back = base[1].clone().invert(), turns = chain.rest.map((d, i) => new THREE.Quaternion().setFromUnitVectors(d, x[i + 1].clone().sub(x[i]).normalize().applyQuaternion(back)).multiply(chain.turns[i]));
        frames.push(turns.map((q, i) => i ? turns[i - 1].clone().invert().multiply(q) : q.clone()));
    }
    // Cloth never comes back quite the same, so the last frames lead over to the first.
    if (loop) { const over = Math.min(12, Math.floor(cycle / 2)); for (let i = 0; i < over; i++) { const w = (i + 1) / over; frames[ticks - over + 1 + i].forEach((q, part) => q.slerp(frames[0][part], w * w * (3 - 2 * w))); } }
    return frames;
}

const MOVES = {idle: 'Idle', walk: 'Walk', swing: 'Attack: swing', stab: 'Attack: stab', slam: 'Attack: slam', bite: 'Attack: bite', hurt: 'Stagger', death: 'Death'};
/**
 * Drafts: the ticks of their key poses, and for each bone its turns (lean forward, turn right, tilt right) at them. Few
 * keys on purpose, so that they are easy to change by hand.
 */
const POSES = {
    swing: [[0, 9, 13, 16, 22, 32], {hips: [[0, 0, 0], [0, 24, 0], [0, 30, 0], [8, -26, 0], [8, -30, 0], [0, 0, 0]], chest: [[0, 0, 0], [-4, 32, 4], [-5, 36, 5], [10, -34, -4], [10, -38, -4], [0, 0, 0]], head: [[0, 0, 0], [2, -44, 0], [2, -50, 0], [-8, 44, 0], [-8, 50, 0], [0, 0, 0]],
        arm_r: [[0, 0, 0], [-62, 62, 26], [-66, 72, 28], [-84, -34, 0], [-70, -56, 0], [0, 0, 0]], forearm_r: [[0, 0, 0], [-42, 0, 0], [-50, 0, 0], [-8, 0, 0], [-20, 0, 0], [0, 0, 0]], hand_r: [[0, 0, 0], [22, 0, 0], [24, 0, 0], [76, 0, 0], [70, 0, 0], [0, 0, 0]], arm_l: [[0, 0, 0], [-28, 0, -20], [-30, 0, -20], [26, 0, -36], [28, 0, -38], [0, 0, 0]], forearm_l: [[0, 0, 0], [-40, 0, 0], [-42, 0, 0], [-20, 0, 0], [-20, 0, 0], [0, 0, 0]]}, {hips: [[0, 0, 0], [0, -1.6, 1.2], [0, -1.8, 1.4], [0, -2, -2.6], [0, -2, -2.6], [0, 0, 0]]}],
    stab: [[0, 9, 13, 16, 22, 32], {hips: [[0, 0, 0], [0, 26, 0], [0, 30, 0], [12, -18, 0], [12, -18, 0], [0, 0, 0]], chest: [[0, 0, 0], [0, 24, 0], [0, 28, 0], [10, -30, 0], [10, -30, 0], [0, 0, 0]], head: [[0, 0, 0], [0, -44, 0], [0, -50, 0], [-18, 42, 0], [-18, 42, 0], [0, 0, 0]],
        arm_r: [[0, 0, 0], [38, 0, 14], [46, 0, 16], [-78, 14, 0], [-76, 14, 0], [0, 0, 0]], forearm_r: [[0, 0, 0], [-96, 0, 0], [-104, 0, 0], [-6, 0, 0], [-8, 0, 0], [0, 0, 0]], hand_r: [[0, 0, 0], [54, 0, 0], [56, 0, 0], [66, 0, 0], [66, 0, 0], [0, 0, 0]], arm_l: [[0, 0, 0], [-36, 0, -14], [-38, 0, -14], [34, 0, -20], [34, 0, -20], [0, 0, 0]], forearm_l: [[0, 0, 0], [-50, 0, 0], [-52, 0, 0], [-24, 0, 0], [-24, 0, 0], [0, 0, 0]]}, {hips: [[0, 0, 0], [0, -1.4, 1.6], [0, -1.6, 2], [0, -2.4, -3.6], [0, -2.4, -3.6], [0, 0, 0]]}],
    slam: [[0, 12, 18, 21, 29, 40], {hips: [[0, 0, 0], [-10, 0, 0], [-13, 0, 0], [26, 0, 0], [26, 0, 0], [0, 0, 0]], chest: [[0, 0, 0], [-16, 0, 0], [-19, 0, 0], [26, 0, 0], [27, 0, 0], [0, 0, 0]], head: [[0, 0, 0], [16, 0, 0], [20, 0, 0], [-34, 0, 0], [-34, 0, 0], [0, 0, 0]],
        arm_r: [[0, 0, 0], [-150, -14, 0], [-160, -14, 0], [-62, -16, 0], [-58, -16, 0], [0, 0, 0]], forearm_r: [[0, 0, 0], [-44, 0, 0], [-52, 0, 0], [-6, 0, 0], [-8, 0, 0], [0, 0, 0]], arm_l: [[0, 0, 0], [-150, 14, 0], [-160, 14, 0], [-62, 24, 0], [-58, 24, 0], [0, 0, 0]], forearm_l: [[0, 0, 0], [-44, 0, 0], [-52, 0, 0], [-10, 0, 0], [-12, 0, 0], [0, 0, 0]]}, {hips: [[0, 0, 0], [0, .3, .8], [0, .4, 1], [0, -4, -2], [0, -4, -2], [0, 0, 0]]}],
    bite: [[0, 9, 12, 15, 17, 26], {hips: [[0, 0, 0], [4, 0, 0], [4, 0, 0], [-6, 0, 0], [-4, 0, 0], [0, 0, 0]], neck: [[0, 0, 0], [22, 0, 0], [24, 0, 0], [-10, 0, 0], [-8, 0, 0], [0, 0, 0]], head: [[0, 0, 0], [-26, 0, 0], [-28, 0, 0], [8, 0, 0], [8, 0, 0], [0, 0, 0]], jaw: [[0, 0, 0], [8, 0, 0], [36, 0, 0], [30, 0, 0], [0, 0, 0], [0, 0, 0]]}, {hips: [[0, 0, 0], [0, -2.2, 2.4], [0, -2.5, 2.8], [0, .2, -4.6], [0, 0, -4], [0, 0, 0]]}],
    hurt: [[0, 3, 10, 24], {hips: [[0, 0, 0], [-14, 0, 0], [16, 0, 0], [0, 0, 0]], chest: [[0, 0, 0], [-18, 10, 0], [20, 6, 0], [0, 0, 0]], head: [[0, 0, 0], [22, -8, 0], [18, 0, 6], [0, 0, 0]], arm_r: [[0, 0, 0], [-30, 0, 30], [-6, 0, 8], [0, 0, 0]], arm_l: [[0, 0, 0], [-30, 0, -30], [-6, 0, -8], [0, 0, 0]]}, {hips: [[0, 0, 0], [0, -.6, 2], [0, -3, 1], [0, 0, 0]]}]};

/** Adds an animation, or replaces the one with its name. */
async function addMove(o) {
    const name = o.kind in {idle: 1, walk: 1, death: 1} ? o.kind : o.name || (o.kind === 'hurt' ? 'stagger' : 'attack'), feet = legs(); restPose();
    const upper = feet.map(l => l.upper), above = g => { const list = []; for (g = g.parent; isBone(g); g = g.parent) list.push(g); return list; };
    // Everything that carries all legs, such as the hips.
    const hips = named('hips') || upper.length && above(upper[0]).find(g => upper.every(u => above(u).includes(g))) || Group.all.find(g => !isHitbox(g) && g.children.some(isBone)) || Group.all.find(g => !isHitbox(g));
    if (!hips) return say('The model needs bones first');
    const long = feet.length ? feet.reduce((s, l) => s + l.a + l.b, 0) / feet.length : 12, much = o.much / 100, speed = 100 / o.speed;
    const ticks = Math.max(4, Math.round(({idle: 60, walk: feet.length > 2 ? clamp(long * 1.5, 14, 36) : clamp(long * 1.25, 18, 44), death: 34}[o.kind] || POSES[o.kind][0].at(-1)) * speed));
    if (!Modes.animate) Modes.options.animate.select();
    const old = Animation.all.find(a => a.name === name);
    Undo.initEdit({animations: old ? [old] : []});
    const animation = old || new Animation({name, length: ticks / 20, loop: 'once', snapping: 20}).add(false);
    animation.length = ticks / 20; animation.snapping = 20; animation.loop = o.kind === 'idle' || o.kind === 'walk' ? 'loop' : o.kind === 'death' ? 'hold' : 'once'; animation.select();
    for (const id in animation.animators) { const a = animation.animators[id]; for (const c in a.channels) if (a[c]) a[c].splice(0); }
    // Turns are easier to think of as leaning forward, turning right and tilting right. Forward is -z here.
    const turn = v => [-v[0] * much, -v[1] * much, -v[2] * much], unit = long / 21;
    const wave = (bone, f, channel = 'rotation', count = 8) => { if (bone) setKeys(animation, bone, channel, Array.from({length: count + 1}, (_, i) => { const v = f(i / count * Math.PI * 2); return [Math.round(i / count * ticks), channel === 'rotation' ? turn(v) : v.map(x => x * much * unit)]; }), 'catmullrom'); };
    const s = Math.sin, c = Math.cos, chest = named('chest'), head = named('head'), arm = side => [named('arm_' + side), named('forearm_' + side)];
    let where = () => [0, 0, 0, 0];
    if (o.kind === 'idle') {
        wave(hips, w => [0, -.35 + .3 * c(w), 0], 'position'); wave(chest, w => [1.6 * s(w), 0, 0]); wave(head, w => [-1.4 * s(w - .5), 2.5 * s(w), 0]);
        for (const [side, k] of [['r', 1], ['l', -1]]) { const [a, f] = arm(side); wave(a, w => [2 * s(w - .6) - 3, 0, k * (4 + 1.5 * s(w - .3))]); wave(f, w => [-10 - 2 * s(w - .9), 0, 0]); }
    } else if (o.kind === 'walk') {
        const two = feet.length <= 2, step = long * (two ? .36 : .3) * much, late = feet.map((l, i) => two ? (l.ankle.x > 0 ? 0 : Math.PI) : (l.ankle.x > 0 ? 0 : Math.PI) + (rowOf(feet, l) % 2 ? Math.PI + .4 : 0));
        wave(hips, w => [0, (two ? -.9 : -.6) + .55 * c(2 * w + (two ? .4 : 0)), 0], 'position', 12);
        if (two) { wave(hips, w => [4, 5 * c(w), 1.6 * s(w)]); wave(chest, w => [2, -11 * c(w), -1.4 * s(w)]); wave(head, w => [-5, 6 * c(w), 0]); }
        else { wave(hips, w => [1.4 * s(2 * w), 0, 1.4 * s(w)], 'rotation', 12); wave(chest, w => [-1.6 * s(2 * w), 0, -1.6 * s(w)], 'rotation', 12); wave(named('neck'), w => [2.5 * s(2 * w), 0, 0], 'rotation', 12); }
        for (const [side, k] of [['r', 1], ['l', -1]]) { const [a, f] = arm(side); wave(a, w => [k * 26 * c(w) - 2, 0, k * 4]); wave(f, w => [-20 - k * -10 * c(w - .5), 0, 0]); }
        where = (leg, t, i) => {
            const w = ((t / ticks * Math.PI * 2 + late[i]) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
            // Half of the time the foot stands and goes back with the ground.
            if (w < Math.PI) return [0, 0, -step + 2 * step * w / Math.PI, 0];
            const q = (w - Math.PI) / Math.PI, e = q * q * (3 - 2 * q); return [0, long * .16 * much * s(q * Math.PI), step - 2 * step * e, (two ? 38 : 30) * s(q * Math.PI) * (1 - q) * 1.4 - (two ? 14 : 0) * q * q * (1 - q) * 4];
        };
    } else if (o.kind === 'death') {
        const whole = named('body') || hips, at = [0, 7, 20, 25, 34].map(t => Math.round(t * speed));
        [[whole, [[0, 0, 0], [0, 0, 0], [-84, 0, 0], [-80, 0, 0], [-84, 0, 0]]], [hips, [[0, 0, 0], [-8, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0]]], [chest, [[0, 0, 0], [14, 8, 0], [-6, 0, 0], [3, 0, 0], [0, 0, 0]]], [head, [[0, 0, 0], [20, 0, 10], [-12, 0, 0], [8, 10, 0], [0, 16, 0]]],
            [named('hand_r'), [[0, 0, 0], [20, 0, 0], [60, 0, 0], [86, 0, 0], [86, 0, 0]]], [arm('r')[0], [[0, 0, 0], [-20, 0, 20], [-50, 0, 40], [-6, 0, 46], [-4, 0, 44]]], [arm('l')[0], [[0, 0, 0], [-10, 0, -20], [-60, 0, -40], [-6, 0, -50], [-4, 0, -52]]]]
            .forEach(([bone, turns]) => bone && setKeys(animation, bone, 'rotation', turns.map((v, i) => [at[i], [-v[0], -v[1], -v[2]]]), 'catmullrom'));
        const back = 2.6 * unit; setKeys(animation, whole, 'position', at.map((t, i) => [t, [0, [0, 0, .8, 1, .8][i] * back, 0]]), 'catmullrom');
        where = null;
    } else {
        const [times, turns, moves] = POSES[o.kind], at = times.map(t => Math.round(t * speed)), how = i => i === times.length - 1 || i < 2 ? 'bezier' : 'linear';
        for (const n in turns) { const bone = named(n); if (bone) setKeys(animation, bone, 'rotation', turns[n].map((v, i) => [at[i], turn(v), how(i)])); }
        for (const n in moves) setKeys(animation, n === 'hips' ? hips : named(n), 'position', moves[n].map((v, i) => [at[i], v.map(x => x * much * unit), how(i)]));
    }
    if (o.kind === 'walk' || o.finish && where) moveLegs(animation, where);
    if (o.finish) swing(animation, {much: 100, wind: o.kind === 'walk' ? 110 : 12});
    Undo.finishEdit(`Add ${name}`, {animations: [animation]});
    Animator.preview(); return animation;
}

/** Counts from the front, so that legs one behind the other can take turns. */
function rowOf(feet, leg) { return [...new Set(feet.map(l => Math.round(l.ankle.z / 2)))].sort((a, b) => a - b).indexOf(Math.round(leg.ankle.z / 2)); }

// -- Checking

const TICK = 1 / 20;
/** Everything that Daedalus or Minecraft cannot show as it looks here. fix is there if this can repair it. */
function findProblems() {
    restPose(); const list = [], add = (text, nodes, fix) => list.push({text, nodes: nodes || [], fix}), cubes = cubesOf(), S = (n, one) => `${n} ${one}${n === 1 ? '' : 's'}`;
    const loose = Cube.all.filter(c => !isBone(c.parent)); if (loose.length) add(`${S(loose.length, 'cube')} outside of bones, which would be missing in the game`, loose, sortLoose);
    const tilted = cubes.filter(c => c.rotation.filter(x => Math.abs(x) > .01).length > 1);
    if (tilted.length) add(`${S(tilted.length, 'cube')} turned around more than one axis, but Minecraft can only do one`, tilted, () => tilted.forEach(c => {
        const g = new Group({name: freeName(c.name + '_turned'), origin: c.origin.slice(), rotation: c.rotation.slice()}); g.addTo(c.parent).init(); c.addTo(g); c.rotation = [0, 0, 0]; c.preview_controller.updateTransform(c); }));
    const inflated = cubes.filter(c => c.inflate); if (inflated.length) add(`${S(inflated.length, 'inflated cube')}, which would be smaller in the game`, inflated, () => inflated.forEach(c => { const [lo, hi] = boundsOf(c); c.from = lo.map(x => round(x)); c.to = hi.map(x => round(x)); c.inflate = 0; c.preview_controller.updateGeometry(c); }));
    const bare = cubes.filter(c => Object.values(c.faces).some(f => !f.getTexture())); if (bare.length) add(`${S(bare.length, 'cube')} with faces that have no texture, which would be black and purple. Choose a material or a texture`, bare);
    const names = {}; Group.all.forEach(g => (names[g.name.toLowerCase().replace(/[^a-z0-9_]/g, '_')] ||= []).push(g)); const twice = Object.values(names).filter(g => g.length > 1).flatMap(g => g.slice(1));
    if (twice.length) add(`${S(twice.length, 'bone')} with a name that another one has`, twice, () => twice.forEach(g => { g.name = freeName(g.name.toLowerCase().replace(/[^a-z0-9_]/g, '_'), g); }));
    const box = Group.all.find(g => g.name.toLowerCase() === 'hitbox');
    if (!box || !box.children.some(c => c instanceof Cube)) add('No hitbox, so nobody can hit it properly', [], () => addHitbox([]));
    else if (box.children.length > 1) add('The hitbox has more than one part, but only the first counts', box.children);
    const wide = Group.all.filter(g => { const b = new THREE.Box3(), back = g.mesh.matrixWorld.clone().invert(); if (isHitbox(g)) return false; g.children.forEach(c => { if (c instanceof Cube) { c.mesh.geometry.computeBoundingBox(); b.union(c.mesh.geometry.boundingBox.clone().applyMatrix4(back.clone().multiply(c.mesh.matrixWorld))); } }); return !b.isEmpty() && Math.max(...b.getSize(V()).toArray()) > 120; });
    if (wide.length) add(`${S(wide.length, 'bone')} with cubes more than 120 pixels apart, which is too much for Minecraft. Split them into several bones`, wide);
    const other = Outliner.elements.filter(e => !(e instanceof Cube)); if (other.length) add(`${S(other.length, 'part')} that ${other.length === 1 ? 'is' : 'are'} no cube, and only cubes are shown`, other);
    const odd = Texture.all.filter(t => t.width !== t.height); if (odd.length) add(`Textures have to be square: ${odd.map(t => t.name).join(', ')}`);
    const flicker = overlaps(cubes); if (flicker.length) add(`${S(flicker.length, 'pair')} of cubes with faces in the same place, which flicker`, flicker.map(f => f[0]), () => flicker.forEach(([c, axis, way]) => { const end = way > 0 ? c.to : c.from; end[axis] = round(end[axis] - way * .03); c.preview_controller.updateGeometry(c); }));
    for (const name of ['idle', 'walk']) if (!Animation.all.some(a => a.name === name)) add(`No animation called ${name}`, []);
    const off = [], words = new Set(); Animation.all.forEach(a => { for (const id in a.animators) for (const k of a.animators[id].keyframes) { if (Math.abs(k.time / TICK - Math.round(k.time / TICK)) > .02) off.push(k); if (k.data_points.some(p => ['x', 'y', 'z'].some(x => p[x] !== undefined && String(p[x]).trim() !== '' && isNaN(Number(p[x]))))) words.add(a.name); } });
    if (off.length) add(`${S(off.length, 'keyframe')} between two ticks of the game`, [], () => off.forEach(k => { k.time = round(Math.round(k.time / TICK) * TICK); }));
    if (words.size) add(`Formulas in keyframes do not work in the game: ${[...words].join(', ')}`);
    return list;
}

/** Faces of straight cubes in the same bone that lie in one plane, look the same way and cover each other. */
function overlaps(cubes) {
    const found = [], groups = new Map(); cubes.forEach(c => { if (c.rotation.every(x => Math.abs(x) < .01)) { if (!groups.has(c.parent)) groups.set(c.parent, []); groups.get(c.parent).push(c); } });
    for (const list of groups.values()) for (let i = 0; i < list.length; i++) for (let j = 0; j < i; j++) {
        const a = boundsOf(list[i]), b = boundsOf(list[j]);
        for (let axis = 0; axis < 3; axis++) for (const way of [1, -1]) {
            const end = way > 0 ? 1 : 0; if (Math.abs(a[end][axis] - b[end][axis]) > .004) continue;
            if ([0, 1, 2].every(o => o === axis || Math.min(a[1][o], b[1][o]) - Math.max(a[0][o], b[0][o]) > .05)) found.push([list[i], axis, way]);
        }
    }
    return found;
}

function checkDialog() {
    if (!Modes.edit) Modes.options.edit.select();
    const problems = findProblems(), dialog = new Dialog({
        id: 'erethon_check', title: 'Check for the game', width: 620, buttons: problems.some(p => p.fix) ? ['Repair all', 'Close'] : ['Close'],
        component: {
            data: () => ({problems}),
            methods: {
                show(p) { unselectAllElements(); p.nodes.forEach(n => isBone(n) ? n.multiSelect() : n.markAsSelected()); updateSelection(); dialog.hide(); },
                repair(p) { repairAll([p]); dialog.hide(); checkDialog(); }
            },
            template: `<div><p v-if="!problems.length">Everything is fine.</p><div v-for="p in problems" style="display:flex;gap:8px;align-items:center;padding:7px 0;border-bottom:1px solid var(--color-border)">
                <span style="flex:1">{{ p.text }}</span><button v-if="p.nodes.length" @click="show(p)">Show</button><button v-if="p.fix" @click="repair(p)">Repair</button></div></div>`
        },
        onButton(i) { if (i === 0 && problems.some(p => p.fix)) { repairAll(problems); setTimeout(checkDialog, 50); } }
    });
    dialog.show();
}

function repairAll(problems) {
    const fixes = problems.filter(p => p.fix); if (!fixes.length) return;
    const before = {outliner: true, elements: Outliner.elements.slice(), groups: Group.all.slice(), animations: Animation.all.slice()};
    Undo.initEdit(before); restPose(); fixes.forEach(p => p.fix());
    Undo.finishEdit('Repair for the game', {outliner: true, elements: Outliner.elements.slice(), groups: Group.all.slice(), animations: Animation.all.slice()}); Canvas.updateAll();
}

// -- Library: what people made themselves, kept on this computer

const KINDS = {material: 'Materials', texture: 'Textures', animation: 'Animations', pose: 'Poses', part: 'Parts', creature: 'Creatures'};
let library = [];
/** What everybody has. It comes with the plugin and is not stored. */
let included = null;
const starter = () => included ||= TEXTURES.map(([name, tag, type, size, depth, on, second, turn]) => { const data = cleanTexture({type, size, depth, on, second, turn}); return {id: 'starter_' + name, kind: 'texture', name, tag, changed: 1, data, thumb: drawTexture(document.createElement('canvas'), data).toDataURL(), starter: true}; });

/** All entries are in the storage of Blockbench, which has room for textures too. */
async function store(mode, work) {
    const db = await new Promise((ok, no) => { const r = indexedDB.open('erethon_library', 1); r.onupgradeneeded = () => r.result.createObjectStore('entries', {keyPath: 'id'}); r.onsuccess = () => ok(r.result); r.onerror = () => no(r.error); });
    try { return await new Promise((ok, no) => { const t = db.transaction('entries', mode), q = work(t.objectStore('entries')); t.oncomplete = () => ok(q && q.result); t.onerror = t.onabort = () => no(t.error); }); } finally { db.close(); }
}
const refreshPanels = () => ['erethon_materials', 'erethon_library'].forEach(id => { const p = Interface.Panels[id]; if (p && p.inside_vue && p.inside_vue.refresh) p.inside_vue.refresh(); });
async function openLibrary() { library = [...await store('readonly', s => s.getAll()), ...starter()].sort((a, b) => a.name.localeCompare(b.name)); refreshPanels(); }
async function keep(entries) { await store('readwrite', s => { entries.forEach(e => s.put(e)); }); await openLibrary(); }
async function forget(entry) { await store('readwrite', s => s.delete(entry.id)); await openLibrary(); }
const newEntry = (kind, name, tag, data, more = {}) => ({id: guid(), kind, name, tag: tag || '', changed: Date.now(), data, ...more});

/** Asks for a name and a tag. again is the entry that is replaced, if there is one. */
function askName(title, name, again) {
    return new Promise(ok => { let done = false; new Dialog({id: 'erethon_name', title, form: {name: {label: 'Name', type: 'text', value: again ? again.name : name}, tag: {label: 'Tag', type: 'text', value: again ? again.tag : '', placeholder: 'undead, town, boss'}},
        onConfirm(f) { done = true; this.hide(); ok({name: f.name.trim() || name, tag: f.tag.trim()}); }, onCancel() { if (!done) ok(null); }}).show(); });
}
const ask = (title, message, yes) => new Promise(ok => Blockbench.showMessageBox({title, message, buttons: [yes, 'Cancel'], cancelIndex: 1}, b => ok(b === 0)));

async function save(kind, name, make, again) {
    const words = await askName(again ? `Replace ${again.name}` : `Save to library`, name, again); if (!words) return;
    const {data, ...more} = await make(), entry = newEntry(kind, words.name, words.tag, data, more); if (again) entry.id = again.id;
    await keep([entry]); showShelf(kind); say(`${words.name} is in the library`); return entry;
}

/** Pictures of these cubes. With an animation it is a strip of frames. */
function photograph(cubes, animation, size = 96, back = false) {
    const frames = animation ? 10 : 1, shown = new Set(cubes), strip = document.createElement('canvas'), box = new THREE.Box3(), hidden = Cube.all.map(c => [c, c.mesh.visible]);
    strip.width = size * frames; strip.height = size; if (!cubes.length) return strip.toDataURL();
    const renderer = new THREE.WebGLRenderer({alpha: true, antialias: true, preserveDrawingBuffer: true}); renderer.setSize(size, size); renderer.setClearColor(0, 0);
    if (!animation) scene.updateMatrixWorld(true); else restPose();
    const at = f => animation.length * 20 * f / frames, reach = () => cubes.forEach(c => box.expandByObject(c.mesh)); if (animation) for (let f = 0; f < frames; f += 2) sample(animation, at(f), at(f), 1, reach); else reach();
    // Long things, such as weapons, are seen from the side.
    const extent = box.getSize(V()), long = !animation && extent.z > 14 && extent.z > extent.x * 2 && !back, lines = Cube.all.filter(c => c.mesh.outline && c.mesh.outline.visible);
    const middle = box.getCenter(V()), radius = Math.max(1, box.getSize(V()).length() / 2) * .92, camera = new THREE.OrthographicCamera(-radius, radius, radius, -radius, .1, radius * 20);
    camera.position.copy(middle).add(V(long ? -1 : -.62, .42, back ? 1 : long ? -.35 : -1).normalize().multiplyScalar(radius * 8)); camera.lookAt(middle); camera.updateMatrixWorld(true);
    let i = 0; const shoot = () => { renderer.render(scene, camera); strip.getContext('2d').drawImage(renderer.domElement, i++ * size, 0, size, size); };
    try {
        hidden.forEach(([c]) => c.mesh.visible = shown.has(c)); lines.forEach(c => c.mesh.outline.visible = false);
        Canvas.withoutGizmos(() => { if (animation) for (let f = 0; f < frames; f++) sample(animation, at(f), at(f), 1, shoot); else shoot(); });
    } finally { hidden.forEach(([c, was]) => c.mesh.visible = was); lines.forEach(c => c.mesh.outline.visible = true); renderer.dispose(); renderer.forceContextLoss(); }
    return strip.toDataURL('image/webp', .8);
}

// Own materials. A model carries a copy of those it uses, so that it looks the same for everybody.

const LOOKS = {base: ['Brightness', .15, .9], grain: ['Grain', 0, .4], blotch: ['Patches', 0, .4], edge: ['Bright edges', 0, .4], fold: ['Folds', 0, .4], scratch: ['Scratches', 0, .3], streak: ['Wood grain', 0, .4], sheen: ['Shine from above', 0, .4], ao: ['Shadows', 0, 1]};
const PATTERNS = {'': 'None', mail: 'Rings', wrap: 'Wrapped'};
const hex = c => '#' + c.map(x => clamp(Math.round(x), 0, 255).toString(16).padStart(2, '0')).join('');
const usedMaterials = cubes => [...new Set(cubes.map(settingsOf).filter(Boolean).flatMap(s => [s.material, s.edges && s.trim, s.texture && s.texture.second]).filter(id => id && !MATERIALS[id]))];
const fromLibrary = id => { const e = library.find(e => e.kind === 'material' && e.id === id); return e && {...e.data, label: e.name, changed: e.changed}; };

/** Only what a material can have, for those that come from a file. */
function cleanMaterial(m) {
    const colours = (Array.isArray(m && m.colours) ? m.colours : []).filter(c => /^#[0-9a-f]{6}$/i.test(c)).slice(0, 9); if (colours.length < 2) return null;
    const clean = {colours}; for (const [k, [, low, high]] of Object.entries(LOOKS)) if (Number.isFinite(m[k])) clean[k] = clamp(m[k], low, high);
    if (PATTERNS[m.pattern] && m.pattern) clean.pattern = m.pattern; if (m.glow > 0) clean.glow = 15; return clean;
}

/** Puts copies of materials into this model. */
function carry(ids, from = {}, again) {
    const all = copies(); let changed = false;
    for (const id of ids) if (!MATERIALS[id] && (again || !all[id])) { const m = from[id] || fromLibrary(id) || ModelProject.all.map(p => copies(p)[id]).find(Boolean); if (m) { all[id] = m; changed = true; } }
    if (changed) { Project.erethon_materials = JSON.stringify(all); Project.saved = false; }
}
const outdated = () => Project ? Object.entries(copies()).filter(([id, m]) => { const e = library.find(e => e.id === id); return e && e.changed > (m.changed || 0); }).map(([id]) => id) : [];
async function updateMaterials(ids) {
    carry(ids, {}, true); const cubes = cubesOf().filter(c => usedMaterials([c]).some(id => ids.includes(id))); if (cubes.length) await paint(cubes, 'Update materials'); refreshPanels();
}

const sampleCube = () => ({from: [0, 0, 0], to: [16, 16, 8], origin: [0, 0, 0], inflate: 0, uuid: 'sample', mesh: {matrixWorld: new THREE.Matrix4()}});
function drawMaterial(canvas, look) { const image = paintFace(sampleCube(), {material: 'sample', look}, 'north', 2, []); canvas.width = image.width; canvas.height = image.height; canvas.getContext('2d').putImageData(image, 0, 0); return canvas; }

function dialogMaterial(entry) {
    const cubes = entry || !Project ? [] : chosen(), s = cubes[0] && settingsOf(cubes[0]), like = entry ? entry.data : {...lookup(s ? s.material : 'cloth')};
    const plain = m => ({...PLAIN, base: .5, pattern: '', ...m, colours: m.colours.slice(), glow: !!m.glow});
    const start = plain(like); if (s && !entry) { if (s.color) start.colours = rampOf(s.color, start.colours.length).map(hex); start.base = clamp(start.base + (s.bright || 0) / 100, .15, .9); }
    const inUse = entry && Project && copies()[entry.id];
    const dialog = new Dialog({id: 'erethon_material', title: entry ? `Change ${entry.name}` : 'New material', width: 560, buttons: ['dialog.confirm', 'dialog.cancel'],
        component: {
            data: () => ({m: start, name: entry ? entry.name : '', tag: entry ? entry.tag : '', like: '', here: !!inUse, inUse: !!inUse, paintIt: cubes.length > 0, count: cubes.length, sliders: LOOKS, patterns: PATTERNS, options: choices()}),
            mounted() { this.draw(); }, watch: {m: {deep: true, handler() { this.draw(); }}},
            methods: {
                draw() { drawMaterial(this.$refs.look, toMaterial(this.m)); },
                take(id) { if (id) this.m = plain(lookup(id)); this.like = id; },
                shades(colour) { this.m.colours = rampOf(colour, Math.max(5, this.m.colours.length)).map(hex); }
            },
            template: `<div class="erethon_material"><canvas ref="look"></canvas><div>
                <label>Name<input class="dark_bordered" type="text" v-model="name" placeholder="Frost steel"></label><label>Tag<input class="dark_bordered" type="text" v-model="tag"></label>
                <label>Start from<select :value="like" @change="take($event.target.value)"><option value="">This one</option><option v-for="(n, id) in options" :value="id">{{ n }}</option></select></label>
                <label>All shades of<input type="color" :value="m.colours[Math.floor(m.colours.length / 2)]" @change="shades($event.target.value)"></label>
                <label>Dark to bright<span class="colours"><input v-for="(c, i) in m.colours" type="color" :value="c" @input="$set(m.colours, i, $event.target.value)"></span>
                    <button :disabled="m.colours.length < 3" @click.prevent="m.colours.pop()">−</button><button :disabled="m.colours.length > 8" @click.prevent="m.colours.push(m.colours[m.colours.length - 1])">+</button></label>
                <label v-for="(l, k) in sliders">{{ l[0] }}<input type="range" :min="l[1]" :max="l[2]" step="0.01" v-model.number="m[k]"></label>
                <label>Pattern<select v-model="m.pattern"><option v-for="(n, id) in patterns" :value="id">{{ n }}</option></select></label><label>Glows<input type="checkbox" v-model="m.glow"></label>
                <label v-if="inUse">Change this model too<input type="checkbox" v-model="here"></label><label v-if="count">Use it on the selected cubes<input type="checkbox" v-model="paintIt"></label></div></div>`
        },
        onConfirm: guard(async function () {
            const v = dialog.content_vue; const made = newEntry('material', v.name.trim() || 'Own material', v.tag.trim(), toMaterial(v.m)); if (entry) made.id = entry.id;
            made.thumb = drawMaterial(document.createElement('canvas'), made.data).toDataURL(); const [here, paintIt] = [v.here, v.paintIt]; dialog.hide();
            await keep([made]); showShelf('material');
            if (inUse && here) await updateMaterials([made.id]);
            if (cubes.length && paintIt) { await paint(cubes, 'Use a new material', c => give(c, {material: made.id, color: '', bright: 0})); refreshPanels(); }
        })});
    dialog.show();
}
function dialogTexture(entry) {
    const cubes = entry || !Project ? [] : chosen(), s = cubes[0] && settingsOf(cubes[0]), start = cleanTexture(entry ? entry.data : s && s.texture ? {...s.texture, on: s.material} : {type: 'bricks', size: 3, on: s ? s.material : 'stone'});
    const dialog = new Dialog({id: 'erethon_texture', title: entry ? `Change ${entry.name}` : 'New texture', width: 560, buttons: ['dialog.confirm', 'dialog.cancel'],
        component: {
            data: () => ({d: start, name: entry && !entry.starter ? entry.name : '', tag: entry ? entry.tag : '', paintIt: cubes.length > 0, count: cubes.length, kinds: Object.fromEntries(Object.entries(GENERATORS).map(([id, g]) => [id, g[0]])), options: choices()}),
            mounted() { this.draw(); }, watch: {d: {deep: true, handler() { this.draw(); }}}, methods: {draw() { drawTexture(this.$refs.look, this.d); }},
            template: `<div class="erethon_material"><canvas ref="look"></canvas><div>
                <label>Name<input class="dark_bordered" type="text" v-model="name" placeholder="Castle wall"></label><label>Tag<input class="dark_bordered" type="text" v-model="tag"></label>
                <label>Kind<select v-model="d.type"><option v-for="(n, id) in kinds" :value="id">{{ n }}</option></select></label>
                <label>Size<input type="range" min="1" max="24" step="0.5" v-model.number="d.size"></label><label>Depth<input type="range" min="0" max="200" step="5" v-model.number="d.depth"></label>
                <label>Turned<input type="checkbox" :checked="d.turn" @change="d.turn = $event.target.checked ? 1 : 0"></label><label>Made for<select v-model="d.on"><option v-for="(n, id) in options" :value="id">{{ n }}</option></select></label>
                <label>Second material<select v-model="d.second"><option value="">None</option><option v-for="(n, id) in options" :value="id">{{ n }}</option></select></label>
                <button class="wide" @click.prevent="d.seed = 1 + Math.floor(Math.random() * 9000)">Other variant</button><label v-if="count">Use it on the selected cubes<input type="checkbox" v-model="paintIt"></label></div></div>`
        },
        onConfirm: guard(async function () {
            const v = dialog.content_vue, data = cleanTexture(v.d), paintIt = v.paintIt, made = newEntry('texture', v.name.trim() || GENERATORS[data.type][0], v.tag.trim(), {...data, materials: ownOf(data)}); if (entry && !entry.starter) made.id = entry.id;
            made.thumb = drawTexture(document.createElement('canvas'), data).toDataURL(); dialog.hide(); await keep([made]); showShelf('texture');
            if (cubes.length && paintIt) await putTexture(made, cubes);
        })});
    dialog.show();
}
const ownOf = d => Object.fromEntries([d.on, d.second].filter(id => id && !MATERIALS[id]).map(id => [id, lookup(id)]));
/** Cubes keep their material. Those without one get that of the texture. */
function putTexture(entry, cubes, both) {
    const {on, materials = {}, ...texture} = entry.data; if (!cubes.length) return say('Select the cubes for it first');
    carry(Object.keys(materials), materials); return paint(cubes, 'Change texture', c => { const s = settingsOf(c); give(c, {texture: {...texture, id: entry.id}, ...both || !s ? {material: on, color: ''} : {}}); }).then(refreshPanels);
}
const toMaterial = m => cleanMaterial({...m, glow: m.glow ? 15 : 0});

// Animations and poses. They are matched by the names of the bones, and distances grow with the creature.

const nameWords = name => name.replace(/([a-z])([A-Z])/g, '$1_$2').toLowerCase().split(/[^a-z0-9]+/).filter(w => w && w !== 'h').map(w => ({right: 'r', left: 'l'}[w] || w)).sort().join('_');
const OTHER = {r: 'l', l: 'r', R: 'L', L: 'R', right: 'left', left: 'right', Right: 'Left', Left: 'Right', RIGHT: 'LEFT', LEFT: 'RIGHT'};
const otherSide = name => name.replace(/(^|[^a-zA-Z])(r|l|R|L|right|left|Right|Left|RIGHT|LEFT)(?![a-z])/g, (_, a, s) => a + OTHER[s]).replace(/([a-z])(Right|Left)(?![a-z])/g, (_, a, s) => a + OTHER[s]);
const bonesOf = () => Group.all.filter(g => !isHitbox(g));
function findBone(name) { const all = bonesOf(), low = name.toLowerCase(), words = nameWords(name); return all.find(g => g.name.toLowerCase() === low) || all.find(g => nameWords(g.name) === words) || null; }

function measure() {
    const all = legs(), box = new THREE.Box3(); cubesOf().forEach(c => box.expandByObject(c.mesh));
    return {legs: all.length ? all.reduce((s, l) => s + l.a + l.b, 0) / all.length : 0, height: box.isEmpty() ? 16 : Math.max(1, box.max.y - box.min.y)};
}
const growth = (was, now) => was.legs && now.legs ? now.legs / was.legs : now.height / was.height;
/** How a leg stands at rest. Turns only fit another leg if that one stands alike. */
const shapeOf = leg => [leg.knee.clone().sub(leg.hip), leg.ankle.clone().sub(leg.knee)].flatMap(v => v.divideScalar(leg.a + leg.b).toArray()).map(x => round(x, 3));

function animationData(animation) {
    const bones = {}, feet = {}, size = measure(), ticks = Math.max(1, Math.round(animation.length * 20));
    for (const id in animation.animators) {
        const animator = animation.animators[id], bone = Group.all.find(g => g.uuid === id); if (!bone || !animator.keyframes.length) continue;
        bones[bone.name] = animator.keyframes.map(k => { const copy = k.getUndoCopy(); delete copy.animator; return JSON.parse(JSON.stringify(copy)); });
    }
    const all = legs(); all.forEach(l => feet[l.foot.name] = {shape: shapeOf(l), on: [l.upper.name, l.lower.name], way: []});
    if (all.length) sample(animation, 0, ticks, 1, () => all.forEach(l => {
        const long = l.a + l.b, at = pivotOf(l.foot).sub(l.ankle).divideScalar(long), turn = new THREE.Euler().setFromQuaternion(turnOf(l.foot.mesh).multiply(l.turns[2].clone().invert()), 'YXZ');
        feet[l.foot.name].way.push([...at.toArray(), -turn.x / RAD].map(x => round(x, 3)));
    }));
    return {name: animation.name, length: animation.length, loop: animation.loop, bones, feet, size, loose: bonesOf().filter(swings).map(b => b.name)};
}

const saveAnimation = (animation, again) => {
    if (!animation || !(animation instanceof Animation)) return say('Select an animation first');
    return save('animation', animation.name, () => ({data: animationData(animation), thumb: photograph(cubesOf().filter(c => c.visibility !== false), animation), frames: 10, long: animation.length}), again);
};

const times = (value, factor) => { const n = Number(value); return factor === 1 || value === undefined ? value : isNaN(n) || String(value).trim() === '' ? `(${value}) * ${factor}` : String(round(n * factor, 3)); };
const mirrorSigns = {rotation: [1, -1, -1], position: [-1, 1, 1], scale: [1, 1, 1]};

function addAnimation(entry, o) {
    const d = entry.data; if (!Modes.animate) Modes.options.animate.select();
    const size = growth(d.size, measure()), slow = 100 / o.speed, old = Animation.all.find(a => a.name === o.name), ticks = Math.max(1, Math.round(d.length * 20 * slow));
    Undo.initEdit({animations: old ? [old] : []});
    const animation = old || new Animation({name: o.name, length: ticks / 20, loop: d.loop, snapping: 20}).add(false);
    animation.length = ticks / 20; animation.snapping = 20; animation.loop = d.loop; animation.select();
    for (const id in animation.animators) { const a = animation.animators[id]; for (const c in a.channels) if (a[c]) a[c].splice(0); }
    for (const name in d.bones) {
        const bone = o.match[name]; if (!bone) continue;
        const animator = animatorOf(animation, bone), taken = new Set();
        for (const key of d.bones[name]) {
            const tick = Math.min(ticks, Math.round(key.time * 20 * slow)), spot = key.channel + tick; if (!animator[key.channel] || taken.has(spot)) continue; taken.add(spot);
            const signs = (o.mirror ? mirrorSigns[key.channel] : null) || [1, 1, 1], factor = signs.map(x => round(x * (key.channel === 'position' ? size : 1), 5)), copy = JSON.parse(JSON.stringify(key)); copy.time = round(tick / 20);
            for (const point of copy.data_points) ['x', 'y', 'z'].forEach((a, i) => { if (point[a] !== undefined) point[a] = times(point[a], factor[i]); });
            for (const k of ['bezier_left_value', 'bezier_right_value']) if (copy[k]) copy[k] = copy[k].map((x, i) => x * factor[i]);
            for (const k of ['bezier_left_time', 'bezier_right_time']) if (copy[k]) copy[k] = copy[k].map(x => x * slow);
            animator.addKeyframe(copy);
        }
    }
    if (o.feet) {
        const ways = new Map(Object.keys(d.feet).map(n => [findBone(o.mirror ? otherSide(n) : n), d.feet[n].way]));
        moveLegs(animation, (leg, t) => {
            const way = ways.get(leg.foot); if (!way || !way.length) return [0, 0, 0, 0];
            const at = clamp(t / ticks * (way.length - 1), 0, way.length - 1), i = Math.floor(at), a = way[i], b = way[Math.min(way.length - 1, i + 1)], long = leg.a + leg.b;
            return a.map((x, c) => (x + (b[c] - x) * (at - i)) * (c === 3 ? 1 : long * (o.mirror && c === 0 ? -1 : 1)));
        });
    }
    if (o.cloth) swing(animation, {much: 100, wind: /walk|run/i.test(o.name) ? 110 : 12});
    Undo.finishEdit(`Add ${o.name}`, {animations: [animation]}); Animator.preview(); return animation;
}

function dialogAnimation(entry, mirror = false) {
    if (!Project || !bonesOf().length) return say('The model needs bones first');
    const d = entry.data, names = Object.keys(d.bones), all = legs(), fits = Object.keys(d.feet).some(findBone);
    // Cloth swings by itself, and legs that are built in another way cannot follow these.
    const byItself = new Set([...d.loose || [], ...fits ? [] : Object.entries(d.feet).flatMap(([n, f]) => [n, ...f.on])]), missing = names.filter(n => !findBone(n) && !byItself.has(n));
    // With the same legs, the turns fit as they are. Others have to reach for the ground themselves.
    const known = Object.keys(d.feet).map(n => [findBone(n), d.feet[n]]), other = all.some(l => { const f = known.find(([b]) => b === l.foot); return f && shapeOf(l).some((x, i) => Math.abs(x - f[1].shape[i]) > .03) || f && !d.bones[f[1].on[0]]; });
    if (Modes.animate) Animator.preview();
    const options = {'': 'Leave out', ...Object.fromEntries(bonesOf().map(g => [g.uuid, g.name]))};
    const form = {name: {label: 'Name', type: 'text', value: /^(idle|walk|spawn|death)$/.test(entry.data.name || '') ? entry.data.name : entry.name.toLowerCase().replace(/[^a-z0-9_]+/g, '_')}, speed: {label: 'Speed in percent', type: 'range', value: 100, min: 40, max: 220, step: 5, editable_range_label: true},
        mirror: {label: 'Other side', type: 'checkbox', value: mirror}, feet: {label: 'Fit the feet to these legs', type: 'checkbox', value: other, condition: () => known.some(([b]) => b)}, cloth: {label: 'Swing cloth, hair and tails', type: 'checkbox', value: chains().length > 0}};
    if (missing.length) { form.info = {type: 'info', text: missing.length === names.filter(n => !byItself.has(n)).length ? 'No bone has the same name. Choose which ones move.' : 'These bones have other names here:'}; missing.forEach((n, i) => form['bone_' + i] = {label: n, type: 'select', options, value: ''}); }
    if (Modes.animate) Animator.preview();
    new Dialog({id: 'erethon_add_animation', title: `Add ${entry.name}`, form, async onConfirm(f) {
        this.hide(); const name = f.name.trim() || 'attack';
        if (Animation.all.some(a => a.name === name) && !await ask('Add animation', `This replaces the animation ${name}.`, 'Replace')) return;
        const match = {}; for (const n of names) { const i = missing.indexOf(n); match[n] = i < 0 ? findBone(f.mirror ? otherSide(n) : n) || findBone(n) : f['bone_' + i] ? Group.all.find(g => g.uuid === f['bone_' + i]) : null; }
        guard(addAnimation)(entry, {...f, name, match});
    }}).show();
}

/** How every bone stands at this moment. Swinging parts find their own place. */
function poseData(animation) {
    const bones = {}; for (const bone of bonesOf()) { if (swings(bone)) continue; const a = animation.animators[bone.uuid], at = c => a && a[c].length ? (a.interpolate(c) || [0, 0, 0]).map(x => round(x, 3)) : [0, 0, 0]; bones[bone.name] = {rotation: at('rotation'), position: at('position')}; }
    return {bones, size: measure()};
}
const savePose = again => {
    const animation = Animation.selected; if (!Modes.animate || !(animation instanceof Animation)) return say('Go to a pose in an animation first');
    return save('pose', `${animation.name} pose`, () => { const data = poseData(animation); Animator.preview(); return {data, thumb: photograph(cubesOf().filter(c => c.visibility !== false))}; }, again);
};
function addPose(entry, mirror) {
    const animation = Animation.selected; if (!Modes.animate || !(animation instanceof Animation)) return say('Select the animation for it first');
    const d = entry.data, size = growth(d.size, measure()), time = round(Math.round(Timeline.time * 20) / 20); let count = 0;
    Undo.initEdit({animations: [animation]});
    for (const name in d.bones) {
        const bone = findBone(mirror ? otherSide(name) : name); if (!bone) continue; count++; const animator = animatorOf(animation, bone);
        for (const channel of ['rotation', 'position']) {
            const value = d.bones[name][channel].map((x, i) => round(x * (mirror ? mirrorSigns[channel][i] : 1) * (channel === 'position' ? size : 1), 3));
            if (value.every(x => !x) && !animator[channel].length) continue;
            animator[channel].filter(k => Math.abs(k.time - time) < .01).forEach(k => k.remove());
            animator.addKeyframe({channel, time, interpolation: 'catmullrom', data_points: [{x: value[0], y: value[1], z: value[2]}]});
        }
    }
    Undo.finishEdit('Add pose', {animations: [animation]}); Timeline.setTime(time); Animator.preview(); say(count ? `${entry.name} at ${time} s` : 'No bone has the same name');
}

// Parts: bones and cubes with their look

const canvasOf = (w, h) => { const c = document.createElement('canvas'); c.width = Math.max(1, w); c.height = Math.max(1, h); c.getContext('2d').imageSmoothingEnabled = false; return c; };
const selectedNodes = () => { const all = [...Group.all.filter(g => g.selected), ...Cube.selected], inside = n => { for (let p = n.parent; isBone(p); p = p.parent) if (all.includes(p)) return true; return false; }; return all.filter(n => !isHitbox(n) && !inside(n)); };
const cubesIn = nodes => { const found = []; const walk = n => { if (n instanceof Cube) found.push(n); else if (isBone(n)) n.children.forEach(walk); }; nodes.forEach(walk); return found; };

/** The picture on a face, the way it looks from outside. */
function cutFace(canvas, texture, f) {
    const sx = canvas.width / texture.getUVWidth(), sy = (texture.display_height || canvas.height) / texture.getUVHeight(), [a, b, c, d] = f.uv, x = Math.round(Math.min(a, c) * sx), y = Math.round(Math.min(b, d) * sy), w = Math.max(1, Math.round(Math.abs(c - a) * sx)), h = Math.max(1, Math.round(Math.abs(d - b) * sy));
    const turn = (f.rotation || 0) / 90 % 4, out = canvasOf(turn % 2 ? h : w, turn % 2 ? w : h), ctx = out.getContext('2d');
    ctx.translate(out.width / 2, out.height / 2); ctx.rotate(turn * Math.PI / 2); ctx.scale(c < a ? -1 : 1, d < b ? -1 : 1); ctx.drawImage(canvas, x, y, w, h, -w / 2, -h / 2, w, h); return out;
}

function partData(nodes) {
    const cubes = cubesIn(nodes), parent = isBone(nodes[0].parent) ? nodes[0].parent : null, painted = paintTexture(), tiles = [];
    // Materials are painted anew, so that only what was drawn by hand has to be kept.
    let hand = null; if (painted && painted.layers_enabled) { hand = canvasOf(painted.width, painted.height); const base = painted.layers.find(l => l.name === 'Materials') || painted.layers[0]; for (const l of painted.layers) if (l !== base && l.visible !== false) hand.getContext('2d').drawImage(l.canvas, l.offset[0], l.offset[1]); }
    const tree = node => {
        if (isBone(node)) return {name: node.name, origin: node.origin.slice(), rotation: node.rotation.slice(), role: node.erethon_role || '', children: node.children.filter(c => isBone(c) || c instanceof Cube).map(tree)};
        const s = settingsOf(node), faces = {}; if (s) { delete s.box; delete s.detail; }
        for (const face in FACES) {
            const f = node.faces[face], texture = f.getTexture(); if (f.texture === null) { faces[face] = null; continue; }
            const from = s ? texture === painted && hand : texture && texture.canvas; if (!from) continue;
            const image = cutFace(from, texture, f); if (s && !image.getContext('2d').getImageData(0, 0, image.width, image.height).data.some((x, i) => i % 4 === 3 && x)) continue;
            const tile = {size: [image.width, image.height], image}; tiles.push(tile); faces[face] = tile;
        }
        return {cube: true, name: node.name, from: node.from.slice(), to: node.to.slice(), origin: node.origin.slice(), rotation: node.rotation.slice(), inflate: node.inflate || 0, light: node.light_emission || 0, paint: s, faces};
    };
    const roots = nodes.map(tree); let size = 16; const order = tiles.slice().sort((a, b) => b.size[1] - a.size[1] || b.size[0] - a.size[0]);
    while (!pack(order, size)) if ((size *= 2) > 4096) throw new Error('The part has too much texture for the library');
    const sheet = canvasOf(size, size); for (const t of tiles) { sheet.getContext('2d').drawImage(t.image, ...t.at); t.at = [...t.at, ...t.size]; delete t.image; delete t.size; }
    return {roots, sheet: tiles.length ? sheet.toDataURL() : '', on: parent ? parent.name : '', anchor: parent ? parent.origin.slice() : [0, 0, 0], size: measure(), materials: Object.fromEntries(usedMaterials(cubes).map(id => [id, lookup(id)]))};
}
const savePart = again => {
    const nodes = Project ? selectedNodes() : []; if (!cubesIn(nodes).length) return say('Select the bones or cubes of the part first');
    if (!Modes.edit) Modes.options.edit.select();
    return save('part', nodes[0].name, () => ({data: partData(nodes), thumb: photograph(cubesIn(nodes))}), again);
};

const loadImage = url => new Promise((ok, no) => { const i = new Image(); i.onload = () => ok(i); i.onerror = () => no(new Error('The picture of this part is broken')); i.src = url; });

async function addPart(entry, o) {
    const d = entry.data, sheet = d.sheet ? await loadImage(d.sheet) : null, target = o.on, k = o.scale / 100, flipIt = o.mirror ? -1 : 1, base = target ? target.origin : [d.anchor[0] * flipIt * k, d.anchor[1] * k, d.anchor[2] * k];
    if (!Modes.edit) Modes.options.edit.select();
    const place = p => p.map((x, i) => round(base[i] + (x - d.anchor[i]) * k * (i === 0 ? flipIt : 1))), turn = r => o.mirror ? [r[0], round(-r[1]), round(-r[2])] : r.slice();
    const cubes = [], groups = [], own = new Map(), details = new Map(), roots = [], gone = o.instead && target ? target.children.filter(n => n instanceof Cube) : [];
    carry(Object.keys(d.materials), d.materials);
    Undo.initEdit({outliner: true, elements: gone, groups: []}); gone.forEach(n => n.remove());
    const build = (node, parent) => {
        if (!node.cube) {
            const g = new Group({name: freeName(o.mirror ? otherSide(node.name) : node.name), origin: place(node.origin), rotation: turn(node.rotation), erethon_role: node.role}); g.addTo(parent).init(); groups.push(g); node.children.forEach(c => build(c, g)); return g;
        }
        const [from, to] = lowHigh(place(node.from), place(node.to)), c = new Cube({name: o.mirror ? otherSide(node.name) : node.name, from, to, origin: place(node.origin), rotation: turn(node.rotation), inflate: node.inflate * k, box_uv: false, autouv: 0, light_emission: node.light});
        c.addTo(parent).init(); cubes.push(c); if (node.paint) c.erethon_paint = JSON.stringify(node.paint);
        for (const face in node.faces) {
            const tile = node.faces[face], side = o.mirror ? {east: 'west', west: 'east'}[face] || face : face; if (!tile) { c.faces[side].extend({texture: null}); continue; }
            const [x, y, w, h] = tile.at, image = canvasOf(w, h), ctx = image.getContext('2d'); if (o.mirror) { ctx.translate(w, 0); ctx.scale(-1, 1); } ctx.drawImage(sheet, x, y, w, h, 0, 0, w, h);
            const all = node.paint ? details : own; if (!all.has(c)) all.set(c, {}); all.get(c)[side] = node.paint ? image : ctx.getImageData(0, 0, w, h);
        }
        return c;
    };
    for (const node of d.roots) roots.push(build(node, target || 'root'));
    Undo.finishEdit(`Add ${entry.name}`, {outliner: true, elements: cubes, groups}); Canvas.updateAll();
    await paint(cubes, `Paint ${entry.name}`, null, own, details);
    unselectAllElements(); roots.forEach(n => isBone(n) ? n.multiSelect() : n.markAsSelected()); updateSelection(); return roots;
}

function dialogPart(entry, mirror = false) {
    if (!Project) { newProject(Formats.free); Project.name = 'creature'; }
    if (!Modes.edit) Modes.options.edit.select();
    const d = entry.data, picked = Group.first_selected || chosen()[0]?.parent, auto = isBone(picked) && !isHitbox(picked) ? picked : null, size = cubesOf().length ? clamp(Math.round(growth(d.size, measure()) * 20) * 5, 10, 400) : 100;
    const options = {name: d.on ? `Bone called ${d.on}, or none` : 'No bone', ...Object.fromEntries(bonesOf().map(g => [g.uuid, g.name]))};
    new Dialog({id: 'erethon_add_part', title: `Add ${entry.name}`, form: {on: {label: 'Attach to', type: 'select', options, value: auto ? auto.uuid : 'name'}, scale: {label: 'Size in percent', type: 'range', value: Math.abs(size - 100) < 10 ? 100 : size, min: 10, max: 400, step: 5, editable_range_label: true}, mirror: {label: 'Other side', type: 'checkbox', value: mirror}, instead: {label: 'Replace the cubes of that bone', type: 'checkbox', value: !!d.instead}},
        onConfirm(f) { this.hide(); const on = f.on !== 'name' ? Group.all.find(g => g.uuid === f.on) : d.on ? findBone(f.mirror ? otherSide(d.on) : d.on) : null; guard(addPart)(entry, {...f, on}); }}).show();
}

// Whole creatures

const saveCreature = again => {
    if (!Project || !cubesOf().length) return say('Open a model first');
    if (!Modes.edit) Modes.options.edit.select();
    return save('creature', Project.name || 'creature', () => { restPose(); return {data: {model: Codecs.project.compile({raw: true, bitmaps: true, absolute_paths: false})}, thumb: photograph(cubesOf().filter(c => c.visibility !== false))}; }, again);
};
function openCreature(entry) {
    const model = JSON.parse(typeof entry.data.model === 'string' ? entry.data.model : JSON.stringify(entry.data.model));
    if (!Project || Outliner.elements.length || Group.all.length || Texture.all.length) newProject(Formats[model.meta.model_format] || Formats.free);
    Codecs.project.parse(model, ''); Project.name = entry.name.toLowerCase().replace(/[^a-z0-9_]+/g, '_'); Project.save_path = Project.export_path = ''; Project.saved = false; Canvas.updateAll(); Modes.options.edit.select();
}

// Files, to give entries to others

const exportEntries = entries => { if (!entries.length) return say('You have not saved anything yet'); entries = entries.map(({starter, ...e}) => starter ? {...e, id: guid()} : e); Blockbench.export({type: 'Erethon library', extensions: ['json'], name: entries.length === 1 ? entries[0].name : 'erethon_library', content: JSON.stringify({erethon_library: 1, entries}), savetype: 'text'}); };
function readEntries(text) {
    let file; try { file = JSON.parse(text); } catch (e) { file = null; }
    if (!file || !file.erethon_library || !Array.isArray(file.entries)) throw new Error('This file is no library');
    const good = {animation: d => d.bones && d.feet && d.size, pose: d => d.bones && d.size, part: d => Array.isArray(d.roots) && d.anchor && d.size && d.materials, creature: d => !!d.model, texture: d => !!cleanTexture(d), material: d => !!cleanMaterial(d)};
    return file.entries.filter(e => e && typeof e.id === 'string' && KINDS[e.kind] && !e.id.startsWith('starter_') && e.data && good[e.kind](e.data) && !(e.kind === 'material' && MATERIALS[e.id])).map(e => ({id: e.id, kind: e.kind, name: String(e.name || 'Unnamed').slice(0, 80), tag: String(e.tag || '').slice(0, 80), changed: Number(e.changed) || 1,
        data: e.kind === 'material' ? cleanMaterial(e.data) : e.kind === 'texture' ? {...cleanTexture(e.data), materials: Object.fromEntries(Object.entries(e.data.materials || {}).map(([id, m]) => [id, cleanMaterial(m) && {...cleanMaterial(m), label: String(m.label || 'Own material').slice(0, 80)}]).filter(([id, m]) => m && !MATERIALS[id]))} : e.data, thumb: /^data:image\/(?:png|webp);base64,[\w+/=]*$/.test(e.thumb) ? e.thumb : '', ...e.frames ? {frames: clamp(Math.round(Number(e.frames)) || 1, 1, 60), long: clamp(Number(e.long) || 1, .1, 60)} : {}}));
}
async function addEntries(entries) {
    const known = entries.filter(e => library.some(l => l.id === e.id && l.changed !== e.changed)); let fresh = entries.filter(e => !library.some(l => l.id === e.id));
    if (known.length && await ask('Import', `${known.length} of these are in your library already, but differ: ${known.slice(0, 8).map(e => e.name).join(', ')}. Replace yours?`, 'Replace')) fresh = fresh.concat(known);
    if (fresh.length) await keep(fresh); say(`${fresh.length} added or replaced`);
}
const importEntries = () => Blockbench.import({type: 'Erethon library', extensions: ['json'], readtype: 'text', multiple: true}, guard(async files => { for (const f of files) await addEntries(readEntries(f.content)); }));

// The panel

const SAVES = {material: ['New Material...', () => dialogMaterial()], texture: ['New Texture...', () => dialogTexture()], animation: ['Save This Animation...', () => saveAnimation(Animation.selected)], pose: ['Save This Pose...', () => savePose()], part: ['Save Selection as Part...', () => savePart()], creature: ['Save This Model...', () => saveCreature()]};
const again = {animation: e => saveAnimation(Animation.selected, e), pose: savePose, part: savePart, creature: saveCreature};
function showShelf(kind) { const p = Interface.Panels.erethon_library; if (p && p.inside_vue) { p.inside_vue.kind = kind; p.inside_vue.search = ''; } }

function useEntry(entry, mirror = false) {
    if (entry.kind === 'animation') return dialogAnimation(entry, mirror);
    if (entry.kind === 'pose') return addPose(entry, mirror);
    if (entry.kind === 'part') return dialogPart(entry, mirror);
    if (entry.kind === 'creature') return openCreature(entry);
    if (entry.kind === 'texture') return putTexture(entry, Project ? chosen() : []);
    const cubes = Project ? chosen() : []; if (!cubes.length) return say('Select the cubes for it first');
    return paint(cubes, 'Change material', c => give(c, {material: entry.id, color: ''})).then(refreshPanels);
}

function entryMenu(entry, event) {
    const item = (name, icon, work) => ({name, icon, click: () => guard(work)()});
    new Menu([item('Use', 'add', () => useEntry(entry)), ...['animation', 'pose', 'part'].includes(entry.kind) ? [item('Use for the other side', 'flip', () => useEntry(entry, true))] : entry.kind === 'texture' ? [item('Use with its material', 'format_paint', () => putTexture(entry, Project ? chosen() : [], true))] : [], '_',
        ...entry.kind === 'texture' ? [item(entry.starter ? 'Change a copy...' : 'Change...', 'tune', () => dialogTexture(entry))] : entry.kind === 'material' ? [item('Change...', 'tune', () => dialogMaterial(entry))] : [item('Name and tag...', 'edit', async () => { const w = await askName('Name and tag', entry.name, entry); if (w) await keep([{...entry, ...w, changed: Date.now()}]); }), item({animation: 'Replace with this animation...', pose: 'Replace with this pose...', part: 'Replace with the selection...', creature: 'Replace with this model...'}[entry.kind], 'sync', () => again[entry.kind](entry))],
        item('Export...', 'file_download', () => exportEntries([entry])), ...entry.starter ? [] : ['_', item('Delete...', 'delete', async () => { if (await ask('Delete', `This deletes ${entry.name} from your library for good. Models that use it stay as they are.`, 'Delete')) await forget(entry); })]]).open(event);
}

function libraryPanel() {
    const p = new Panel('erethon_library', {name: 'Library', icon: 'inventory_2', condition: {modes: ['edit', 'paint', 'animate']}, growable: true, resizable: true, default_position: {slot: 'left_bar', float_position: [0, 0], float_size: [300, 420], height: 360},
        component: {
            data: () => ({entries: [], kind: 'texture', search: '', kinds: KINDS}),
            computed: {
                found() { const words = this.search.toLowerCase().split(/\s+/).filter(Boolean); return this.entries.filter(e => e.kind === this.kind && words.every(w => `${e.name} ${e.tag}`.toLowerCase().includes(w))); },
                saveName() { return SAVES[this.kind][0]; }
            },
            methods: {
                refresh() { this.entries = library.map(({id, kind, name, tag, thumb, frames, long}) => ({id, kind, name, tag, thumb, frames, long})); },
                entry: id => library.find(e => e.id === id), use(id) { guard(useEntry)(this.entry(id)); }, menu(id, event) { entryMenu(this.entry(id), event); },
                save() { guard(SAVES[this.kind][1])(); }, load: () => importEntries(), give: () => exportEntries(library.filter(e => !e.starter)),
                look: e => ({backgroundImage: e.thumb ? `url(${e.thumb})` : 'none', ...e.frames ? {backgroundSize: `${e.frames * 100}% 100%`, animationDuration: `${e.long}s`, animationTimingFunction: `steps(${e.frames}, jump-none)`} : {}})
            },
            template: `<div class="erethon_library"><div class="kinds"><button v-for="(n, id) in kinds" :class="{on: kind === id}" @click="kind = id">{{ n }}</button></div>
                <button class="wide" @click="save">{{ saveName }}</button><input class="dark_bordered" type="text" v-model="search" placeholder="Search names and tags">
                <div class="shelf"><div v-for="e in found" :key="e.id" @click="use(e.id)" @contextmenu.prevent.stop="menu(e.id, $event)" :title="e.tag ? e.name + ' (' + e.tag + ')' : e.name"><i :class="{moving: e.frames, flat: e.kind === 'material' || e.kind === 'texture'}" :style="look(e)"></i><span>{{ e.name }}</span></div></div>
                <p v-if="!found.length">{{ search ? 'Nothing found' : 'Nothing saved yet' }}</p><div class="kinds"><button @click="load">Import...</button><button @click="give">Export All...</button></div></div>`
        }});
    created.push(p, Blockbench.on('select_mode', ({mode}) => { const v = p.inside_vue; if (!v || !mode) return; const moves = ['animation', 'pose'].includes(v.kind); if (mode.id === 'animate' && !moves) v.kind = 'animation'; if (mode.id === 'edit' && moves) v.kind = 'texture'; }));
    created.push(Blockbench.addCSS(`.erethon_library{padding:4px 10px;overflow-y:auto;max-height:100%}.erethon_library .kinds{display:flex;flex-wrap:wrap;gap:3px;margin:4px 0}.erethon_library .kinds button{flex:1 1 auto;min-width:0;padding:0 7px;height:26px;line-height:24px;font-size:12px}.erethon_library .kinds .on{background:var(--color-accent);color:var(--color-accent_text)}
        .erethon_library .wide,.erethon_library>input{width:100%;margin-bottom:4px}.erethon_library>p{color:var(--color-subtle_text);text-align:center}.erethon_library .shelf{display:grid;grid-template-columns:repeat(auto-fill,minmax(78px,1fr));gap:4px}
        .erethon_library .shelf>div{cursor:pointer;text-align:center;font-size:11px;line-height:13px;padding:3px;overflow-wrap:anywhere}.erethon_library .shelf>div:hover{background:var(--color-button)}.erethon_library i{display:block;aspect-ratio:1;background-color:var(--color-back);background-size:100% 100%;margin-bottom:2px}.erethon_library .flat{image-rendering:pixelated}
        .erethon_library .moving{background-position-x:44.4%}.erethon_library .shelf>div:hover .moving{animation:erethon_play 1s infinite}@keyframes erethon_play{from{background-position-x:0%}to{background-position-x:100%}}
        .erethon_material{display:flex;gap:14px}.erethon_material canvas{width:150px;height:150px;image-rendering:pixelated;flex:none}.erethon_material>div{flex:1}.erethon_material label{display:flex;align-items:center;gap:6px;min-height:30px}.erethon_material label>input[type=range],.erethon_material label>input[type=text],.erethon_material select{margin-left:auto;width:210px}
        .erethon_material label>input[type=checkbox],.erethon_material label>input[type=color],.erethon_material .colours{margin-left:auto}.erethon_material .colours input{width:20px;padding:0}.erethon_material label button{min-width:0;width:26px;padding:0}`));
    openLibrary().catch(e => { console.error(e); say('The library could not be opened'); });
}

// -- Menu and panel

const shown = () => {
    const own = {}; if (Project) for (const [id, m] of Object.entries(copies())) own[id] = m; library.forEach(e => { if (e.kind === 'material') own[e.id] = {...e.data, label: e.name}; });
    return [...Object.entries(MATERIALS).filter(([, m]) => m.group), ...Object.entries(own).map(([id, m]) => [id, {...m, group: 'Own'}])];
};
const texturesOf = () => Object.fromEntries(library.filter(e => e.kind === 'texture').map(e => [e.id, e.name]));
const choices = () => Object.fromEntries(shown().map(([id, m]) => [id, m.label]));
const chosen = () => Cube.selected.filter(c => !isHitbox(c));
const guard = work => async (...args) => { try { return await work(...args); } catch (e) { console.error(e); Blockbench.showMessageBox({title: 'Erethon Tools', message: String(e.message || e)}); } };

function dialogNew() {
    new Dialog({id: 'erethon_new', title: 'New creature', form: {
        body: {label: 'Body', type: 'select', options: {human: 'Two legs', beast: 'Four legs', ...Object.fromEntries(library.filter(e => e.kind === 'creature').map(e => [e.id, e.name]))}}, height: {label: 'Height in blocks', type: 'range', value: 2, min: .5, max: 8, step: .1, editable_range_label: true, condition: f => ['human', 'beast'].includes(f.body)}, tall: {label: 'Slender (0 is Minecraft)', type: 'range', value: 0, min: 0, max: 100, step: 5, editable_range_label: true, condition: f => ['human', 'beast'].includes(f.body)},
        build: {label: 'Build', type: 'select', options: {slim: 'Slim', normal: 'Normal', broad: 'Broad'}, value: 'normal', condition: f => ['human', 'beast'].includes(f.body)},
        weapon: {label: 'Weapon', type: 'select', options: {none: 'None', sword: 'Sword', greatsword: 'Greatsword', axe: 'Axe', spear: 'Spear', staff: 'Staff'}, condition: f => f.body === 'human'},
        cape: {label: 'Cape', type: 'checkbox', condition: f => f.body === 'human'}, moves: {label: 'Idle and walk', type: 'checkbox', value: true, condition: f => ['human', 'beast'].includes(f.body)}},
        onConfirm(f) { this.hide(); const own = library.find(e => e.id === f.body); guard(own ? openCreature : newCreature)(own || f); }}).show();
}

function dialogMove() {
    new Dialog({id: 'erethon_move', title: 'Add animation', form: {
        kind: {label: 'Kind', type: 'select', options: MOVES}, name: {label: 'Name', type: 'text', value: 'attack', condition: f => !['idle', 'walk', 'death'].includes(f.kind)},
        much: {label: 'Strength', type: 'range', value: 100, min: 30, max: 170, step: 5}, speed: {label: 'Speed', type: 'range', value: 100, min: 40, max: 220, step: 5}, finish: {label: 'Feet, cloth and hair too', type: 'checkbox', value: true}},
        onConfirm(f) {
            this.hide(); const name = ['idle', 'walk', 'death'].includes(f.kind) ? f.kind : f.name || 'attack';
            const go = () => guard(addMove)(f);
            if (Animation.all.some(a => a.name === name)) Blockbench.showMessageBox({title: 'Add animation', message: `This replaces the animation ${name}.`, buttons: ['Replace', 'Cancel'], cancelIndex: 1}, b => b === 0 && go()); else go();
        }}).show();
}

function dialogFinish() {
    const animation = Animation.selected; if (!animation) return say('Select an animation first');
    const walks = /walk|run/i.test(animation.name);
    new Dialog({id: 'erethon_finish', title: `Finish ${animation.name}`, form: {
        feet: {label: 'Keep feet on the ground', type: 'checkbox', value: !walks}, cloth: {label: 'Swing cloth, hair and tails', type: 'checkbox', value: true},
        much: {label: 'How loose', type: 'range', value: 100, min: 20, max: 250, step: 10}, wind: {label: 'Wind from the front', type: 'range', value: walks ? 110 : 12, min: 0, max: 300, step: 2}},
        onConfirm: guard(function (f) {
            Undo.initEdit({animations: [animation]}); let feet = 0, loose = 0;
            if (f.feet) feet = moveLegs(animation, () => [0, 0, 0, 0]); if (f.cloth) loose = swing(animation, f);
            Undo.finishEdit('Finish animation', {animations: [animation]}); Animator.preview();
            say(feet || loose ? `${feet} legs, ${loose} swinging parts` : 'No bone is a foot, cloth, hair or tail yet. Set that with Bone purpose.', 3500);
        })}).show();
}

function dialogRole() {
    const bones = Group.all.filter(g => g.selected); if (!bones.length) return say('Select a bone first');
    new Dialog({id: 'erethon_role', title: 'Bone purpose', form: {role: {label: 'Purpose', type: 'select', options: ROLES, value: bones[0].erethon_role || ''}, below: {label: 'Bones inside too', type: 'checkbox', value: swings(bones[0])}},
        onConfirm(f) {
            const all = new Set(bones); if (f.below && f.role !== 'foot') bones.forEach(b => b.forEachChild(c => all.add(c), Group));
            Undo.initEdit({groups: [...all]}); all.forEach(b => b.erethon_role = f.role); Undo.finishEdit('Set bone purpose', {groups: [...all]});
        }}).show();
}

function dialogCut() {
    const cubes = chosen(); if (!cubes.length) return say('Select the cube of a cape, braid or tail');
    const s = cubes[0].size(), longest = s.indexOf(Math.max(...s));
    new Dialog({id: 'erethon_cut', title: 'Make it swing', form: {
        name: {label: 'Name', type: 'text', value: longest === 1 ? 'cape' : 'tail'}, role: {label: 'Kind', type: 'select', options: {cloth: ROLES.cloth, hair: ROLES.hair, tail: ROLES.tail}, value: longest === 1 ? 'cloth' : 'tail'},
        pieces: {label: 'Pieces', type: 'number', value: clamp(Math.round(s[longest] / 6), 2, 8), min: 2, max: 12, step: 1}, along: {label: 'Direction', type: 'select', options: {y: 'Down', z: 'Front to back', x: 'Sideways'}, value: ['x', 'y', 'z'][longest]}},
        onConfirm: guard(async function (f) {
            const name = f.name.toLowerCase().replace(/[^a-z0-9_]/g, '_') || 'cape'; let made = [];
            Undo.initEdit({outliner: true, elements: cubes, groups: []}); cubes.forEach((c, i) => made.push(...cutIntoChain(c, {...f, pieces: clamp(Math.round(f.pieces), 2, 12), name: cubes.length > 1 ? `${name}_${i + 1}` : name})));
            Undo.finishEdit('Make it swing', {outliner: true, elements: made, groups: Group.all}); Canvas.updateAll();
            if (made.some(settingsOf)) await paint(made.filter(settingsOf), 'Paint the pieces');
        })}).show();
}

function dialogRing() {
    const on = Group.first_selected || chosen()[0]?.parent, at = Cube.selected.length ? [0, 1, 2].map(i => (Cube.selected[0].from[i] + Cube.selected[0].to[i]) / 2) : isBone(on) ? on.origin.slice() : [0, 16, 0];
    new Dialog({id: 'erethon_ring', title: 'Ring', form: {
        radius: {label: 'Radius', type: 'number', value: 8, min: 1, max: 100, step: .5}, thick: {label: 'Thickness', type: 'number', value: 1, min: .1, max: 30, step: .1}, depth: {label: 'Depth', type: 'number', value: 1, min: .1, max: 60, step: .1}, pieces: {label: 'Pieces', type: 'number', value: 12, min: 3, max: 48, step: 1},
        lies: {label: 'Position', type: 'select', options: {up: 'Upright, seen from the front', flat: 'Flat, like a collar'}}, start: {label: 'From degrees', type: 'number', value: 0, min: -360, max: 360, step: 15}, end: {label: 'To degrees', type: 'number', value: 360, min: -360, max: 720, step: 15},
        material: {label: 'Material', type: 'select', options: choices(), value: 'gold'}},
        onConfirm: guard(async function (f) {
            if (f.end <= f.start) return say('The end has to be after the start');
            Undo.initEdit({outliner: true, elements: []}); const made = ring({...f, pieces: Math.max(Math.round(f.pieces), Math.ceil((f.end - f.start) / 120)), on, at}); Undo.finishEdit('Ring', {outliner: true, elements: made});
            Canvas.updateAll(); await paint(made, 'Paint the ring');
        })}).show();
}

function panel() {
    const swatch = ([id, m]) => ({id, label: m.label, look: `linear-gradient(135deg, ${m.colours.at(-1)}, ${m.colours[Math.floor(m.colours.length / 2)]} 45%, ${m.colours[1]})`});
    const groupsOf = () => { const all = shown(); return [...new Set(all.map(([, m]) => m.group))].map(name => ({name, materials: all.filter(([, m]) => m.group === name).map(swatch)})); };
    const p = new Panel('erethon_materials', {name: 'Materials', icon: 'format_paint', condition: {modes: ['edit', 'paint']}, growable: true, resizable: true, default_position: {slot: 'right_bar', float_position: [0, 0], float_size: [300, 420], height: 420},
        component: {
            data: () => ({groups: groupsOf(), old: 0, count: 0, on: null, s: {}, detail: 2, options: choices(), light: lightOf(), sides: LIGHTS, textures: texturesOf()}),
            methods: {
                refresh() { this.groups = groupsOf(); this.textures = texturesOf(); this.options = choices(); this.old = outdated().length; if (!Project) return; const cubes = chosen(); this.count = cubes.length; this.s = {bright: 0, torn: 0, texture: null, edges: '', trim: 'gold', color: '', ...cubes[0] && settingsOf(cubes[0])}; this.on = cubes[0] ? this.s.material || null : null; this.detail = detail(); this.light = lightOf(); },
                pick(id) { if (!this.count) return say('Select the cubes for it first'); this.change({material: id, color: ''}); },
                change(more) { const cubes = chosen(); if (!cubes.length) return; guard(paint)(cubes, 'Change material', c => { const now = settingsOf(c); if (!now && !more.material) return; give(c, more); }).then(() => this.refresh()); },
                setTexture(id) { const e = library.find(e => e.id === id); if (e) guard(putTexture)(e, chosen()); else this.change({texture: null}); }, tune(more) { this.change({texture: {...this.s.texture, ...more}}); },
                edge(e) { const has = this.s.edges || ''; this.change({edges: has.includes(e) ? has.replace(e, '') : has + e, trim: this.s.trim || 'gold'}); },
                setDetail(value) { Project.erethon_detail = Number(value); Project.saved = false; if (cubesOf().some(settingsOf)) guard(repaint)(); },
                setLight(more) { this.light = {...lightOf(), ...more}; Project.erethon_light = JSON.stringify(this.light); Project.saved = false; clearTimeout(waiting); if (cubesOf().some(settingsOf)) waiting = setTimeout(guard(async () => { while (painting) await new Promise(r => setTimeout(r, 50)); await repaint(); }), 200); },
                release() { const cubes = chosen().filter(settingsOf); Undo.initEdit({elements: cubes}); cubes.forEach(c => c.erethon_paint = ''); Undo.finishEdit('Paint by hand'); this.refresh(); say('Its texture stays as it is now'); },
                all: () => guard(repaint)(), make: () => guard(dialogMaterial)(), update: () => guard(updateMaterials)(outdated()),
                menu(id, event) {
                    const entry = library.find(e => e.id === id), copy = copies()[id]; if (entry) return entryMenu(entry, event);
                    if (copy) new Menu([{name: 'Save to my library', icon: 'inventory_2', click: guard(() => { const {label, changed, ...data} = copy, clean = cleanMaterial(data); return keep([{...newEntry('material', label || 'Own material', '', clean), id, changed: changed || 1, thumb: drawMaterial(document.createElement('canvas'), clean).toDataURL()}]); })}]).open(event);
                }
            },
            template: `<div class="erethon_materials">
                <div v-for="g in groups"><p class="panel_toolbar_label">{{ g.name }}</p><div class="erethon_swatches"><div v-for="m in g.materials" :class="{on: on === m.id}" @click="pick(m.id)" @contextmenu.prevent.stop="menu(m.id, $event)" :title="m.label"><i :style="{background: m.look}"></i><span>{{ m.label }}</span></div></div></div>
                <div class="erethon_more"><button class="wide" @click="make">New material...</button><button v-if="old" class="wide" @click="update">Update {{ old }} changed {{ old === 1 ? 'material' : 'materials' }}</button></div>
                <div v-if="on" class="erethon_more">
                    <label>Own colour<input type="color" :value="s.color || '#888888'" @change="change({color: $event.target.value})"><button v-if="s.color" @click="change({color: ''})">Reset</button></label>
                    <label>Brightness<input type="range" min="-40" max="40" step="2" :value="s.bright" @change="change({bright: Number($event.target.value)})"></label>
                    <label>Texture<select :value="s.texture ? textures[s.texture.id] ? s.texture.id : 'other' : ''" @change="setTexture($event.target.value)"><option value="">None</option><option v-if="s.texture && !textures[s.texture.id]" value="other">From this model</option><option v-for="(n, id) in textures" :value="id">{{ n }}</option></select></label>
                    <template v-if="s.texture"><label>Texture size<input type="range" min="1" max="24" step="0.5" :value="s.texture.size" @change="tune({size: Number($event.target.value)})"></label>
                    <label>Texture depth<input type="range" min="0" max="200" step="5" :value="s.texture.depth" @change="tune({depth: Number($event.target.value)})"></label>
                    <label>Second material<select :value="s.texture.second" @change="tune({second: $event.target.value})"><option value="">None</option><option v-for="(n, id) in options" :value="id">{{ n }}</option></select></label>
                    <label><button @click="tune({turn: s.texture.turn ? 0 : 1})">Turn</button><button @click="tune({seed: 1 + Math.floor(Math.random() * 9000)})">Other variant</button></label></template>
                    <label>Torn edge<input type="range" min="0" max="12" step="1" :value="s.torn" @change="change({torn: Number($event.target.value)})"></label>
                    <label>Trim<button v-for="(n, e) in {t: 'Top', b: 'Bottom', s: 'Sides'}" :class="{on: (s.edges || '').includes(e)}" @click="edge(e)">{{ n }}</button></label>
                    <label v-if="s.edges">Trim material<select :value="s.trim" @change="change({trim: $event.target.value})"><option v-for="(n, id) in options" :value="id">{{ n }}</option></select></label>
                    <button class="wide" @click="release">Paint it by hand from now on</button>
                </div>
                <div class="erethon_more"><label>Detail<select :value="detail" @change="setDetail($event.target.value)"><option value="1">Like Minecraft</option><option value="2">Fine</option><option value="4">Very fine</option></select></label>
                    <label>Shadows in corners<input type="range" min="0" max="200" step="10" :value="light.corners" @change="setLight({corners: Number($event.target.value)})"></label>
                    <label>Light<input type="range" min="0" max="100" step="5" :value="light.light" @change="setLight({light: Number($event.target.value)})"></label>
                    <label v-if="light.light > 0">Light from<select :value="light.from" @change="setLight({from: $event.target.value})"><option v-for="(l, id) in sides" :value="id">{{ l[0] }}</option></select></label>
                    <label>Darker at the feet<input type="range" min="0" max="100" step="5" :value="light.ground" @change="setLight({ground: Number($event.target.value)})"></label>
                    <button class="wide" @click="all">Paint everything again</button></div></div>`
        }});
    created.push(p, Blockbench.on('update_selection select_project finished_edit undo redo', () => p.inside_vue && p.inside_vue.refresh && p.inside_vue.refresh()));
    created.push(Blockbench.addCSS(`.erethon_materials{padding:4px 10px;overflow-y:auto;max-height:100%}.erethon_swatches{display:grid;grid-template-columns:repeat(auto-fill,minmax(64px,1fr));gap:4px}
        .erethon_swatches>div{cursor:pointer;text-align:center;font-size:11px;line-height:13px;padding:3px 2px;border:2px solid transparent}.erethon_swatches>div:hover{background:var(--color-button)}.erethon_swatches>.on{border-color:var(--color-accent)}
        .erethon_swatches i{display:block;height:24px;margin-bottom:2px}.erethon_more{margin-top:8px;border-top:1px solid var(--color-border);padding-top:6px}.erethon_more label{display:flex;align-items:center;gap:6px;min-height:30px}.erethon_more input[type=range],.erethon_more select{flex:1;min-width:60px}
        .erethon_more label button{min-width:0;padding:0 8px;height:26px;line-height:24px}.erethon_more button.on{background:var(--color-accent);color:var(--color-accent_text)}.erethon_more .wide{width:100%;margin-top:4px}`));
}

Plugin.register('erethon_tools', {
    title: 'Erethon Tools', author: 'Erethon', icon: 'auto_fix_high', version: '1.3.0', min_version: '5.0.0', variant: 'both', tags: ['Minecraft: Java Edition', 'Animation'],
    description: 'Materials that paint themselves, skeletons, swinging cloth and a check for Daedalus.',
    onload() {
        created.push(new Property(Cube, 'string', 'erethon_paint', {default: ''}), new Property(Group, 'string', 'erethon_role', {default: ''}), new Property(Texture, 'boolean', 'erethon_painted', {default: false}), new Property(ModelProject, 'number', 'erethon_detail', {default: 2}), new Property(ModelProject, 'string', 'erethon_materials', {default: ''}), new Property(ModelProject, 'string', 'erethon_light', {default: ''}));
        const has = () => !!Project, action = (id, name, icon, click, condition = has) => { const a = new Action('erethon_' + id, {name, icon, click: guard(click), condition}); created.push(a); return a; };
        const structure = [action('new', 'New Creature...', 'accessibility_new', dialogNew, () => true), action('resize', 'Resize...', 'height', dialogResize), action('ring', 'Ring...', 'trip_origin', dialogRing), '_', action('paint', 'Paint Everything Again', 'format_paint', repaint), '_',
            action('sort', 'Put Loose Cubes into Bones', 'account_tree', () => { const n = Cube.all.filter(c => !isBone(c.parent)).length; if (n) repairAll([{fix: sortLoose}]); say(n ? `Moved ${n} cubes` : 'All cubes are in bones'); }), action('cut', 'Make It Swing...', 'air', dialogCut), action('role', 'Bone Purpose...', 'label', dialogRole), '_',
            action('move', 'Add Animation...', 'directions_run', dialogMove), action('finish', 'Finish Animation...', 'auto_fix_high', dialogFinish), '_',
            action('save_part', 'Save Selection as Part...', 'inventory_2', () => savePart()), action('save_animation', 'Save Animation to Library...', 'inventory_2', () => saveAnimation(Animation.selected)), action('save_pose', 'Save Pose to Library...', 'inventory_2', () => savePose()), action('save_creature', 'Save Model to Library...', 'inventory_2', () => saveCreature()), '_', action('check', 'Check for the Game...', 'task_alt', checkDialog)];
        created.push(new BarMenu('erethon', structure, {name: 'Erethon'})); MenuBar.update(); panel(); libraryPanel();
        const find = id => structure.find(a => a.id === 'erethon_' + id), menus = [[Group.prototype.menu, find('save_part')], [Cube.prototype.menu, find('save_part')], [Animation.prototype.menu, find('save_animation')]];
        menus.forEach(([menu, a]) => menu.addAction(a)); created.unshift({delete: () => menus.forEach(([menu, a]) => menu.removeAction(a))});
        // Scripts and the console can use the same tools.
        Codecs.project.on('compile', writeGlow); created.push({delete: () => Codecs.project.removeListener('compile', writeGlow)});
        window.ErethonTools = {MATERIALS, paint, repaint, newCreature, resize, addMove, swing, moveLegs, findProblems, repairAll, cutIntoChain, ring, sortLoose, give, settingsOf, legs, chains,
            library: {all: () => library, keep, forget, newEntry, animationData, addAnimation, poseData, addPose, partData, addPart, openCreature, putTexture, readEntries, addEntries, photograph, findBone, otherSide}};
    },
    onunload() { created.splice(0).forEach(x => x.delete && x.delete()); delete MenuBar.menus.erethon; MenuBar.update(); delete window.ErethonTools; }
});
})();
