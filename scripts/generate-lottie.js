/**
 * Lottie JSON generator v2 — proper keyframe easing, compatible with Android Lottie.
 * Output: src/assets/lottie/
 */

const fs = require('fs')
const path = require('path')

const OUT = path.resolve(__dirname, '../src/assets/lottie')

// ── helpers ──────────────────────────────────────────

/** Static value */
const sv = (k) => ({ a: 0, k })

/** Easing helpers — standard ease-in-out */
const eInOut = (dim = 1) => {
  const val = Array.isArray(dim) ? dim.map(() => 0.833) : Array(dim).fill(0.833)
  const outVal = Array.isArray(dim) ? dim.map(() => 0.167) : Array(dim).fill(0.167)
  return { i: { x: val, y: val }, o: { x: outVal, y: outVal } }
}
const eIn = (dim = 1) => {
  const val = Array.isArray(dim) ? dim.map(() => 0.667) : Array(dim).fill(0.667)
  return { i: { x: val, y: [1] }, o: { x: [0.333], y: [0] } }
}
const eOut = (dim = 1) => {
  const val = Array.isArray(dim) ? dim.map(() => 0.333) : Array(dim).fill(0.333)
  return { i: { x: val, y: [1] }, o: { x: [0.667], y: [0] } }
}
const eLinear = (dim = 1) => ({ i: { x: [1], y: [1] }, o: { x: [0], y: [0] } })

/** A single keyframe with easing */
const kfe = (t, s, easingFn = eInOut, extras = {}) => {
  const dim = Array.isArray(s) ? s.length : 1
  const e = easingFn(dim)
  return { ...e, t, s, ...extras }
}

/** Animated property: array of kfe keyframes */
const anim = (kfs) => ({ a: 1, k: kfs })

/** 3D position keyframe with spatial data */
const pos3d = (x, y) => [x, y, 0]

// ── Build helpers ────────────────────────────────────

const flatten = (arr) => {
  if (!Array.isArray(arr)) return [arr]
  return arr.reduce((acc, v) => acc.concat(flatten(v)), [])
}

/** An ellipse shape */
const ellipse = (nm, cx, cy, w, h) => ({
  ty: 'el', nm, p: sv([cx, cy]), s: sv([w, h]),
})

/** A circle (ellipse with equal w/h) */
const circle = (nm, cx, cy, r) => ellipse(nm, cx, cy, r * 2, r * 2)

/** A rectangle shape */
const rect = (nm, cx, cy, w, h, r = 0) => ({
  ty: 'rc', nm, p: sv([cx, cy]), s: sv([w, h]), r: sv(r),
})

/** A path shape */
const pathShape = (nm, d) => ({
  ty: 'sh', nm, ks: { a: 0, k: { c: false, v: d, i: [], o: [] } },
})

/** Fill */
const fill = (r, g, b, a = 1) => ({
  ty: 'fl', c: sv([r / 255, g / 255, b / 255, 1]), o: sv(a * 100), r: 1,
})

/** Stroke */
const stroke = (r, g, b, a = 1, w = 2) => ({
  ty: 'st', c: sv([r / 255, g / 255, b / 255, 1]), o: sv(a * 100), w: sv(w), lc: 1, lj: 1,
})

/** Shape group transform */
const shapeTransform = (pos, anchor = [0, 0]) => ({
  ty: 'tr',
  p: sv(pos || [0, 0]),
  a: sv(anchor || [0, 0]),
  s: sv([100, 100]),
  r: sv(0),
  o: sv(100),
  sk: sv(0),
  sa: sv(0),
})

/** Group with transform */
const shapeGroup = (nm, items, pos) => ({
  ty: 'gr', nm, it: [...items, shapeTransform(pos)],
  np: items.length + 1, cix: 2, bm: 0, ix: 1,
})

/** A layer (ty:4 = shape layer) */
const layer = (nm, shapes, ksOverrides = {}, ind = 1) => ({
  ddd: 0, ind, ty: 4, nm, sr: 1,
  ip: 0, op: 999, st: 0,
  ks: {
    o: sv(100), r: sv(0),
    p: sv(pos3d(100, 100)),
    a: sv(pos3d(0, 0)),
    s: sv([100, 100, 100]),
    ...ksOverrides,
  },
  ao: 0,
  shapes: flatten(shapes),
})

/** Build full Lottie JSON document v5.7.4 (same as tap_burst.json) */
const doc = (nm, w, h, fr, op, layers) => ({
  v: '5.7.4', fr, ip: 0, op, w, h, nm, ddd: 0,
  assets: [], markers: [],
  layers: [...layers].reverse(),
})

// ── Eye with pupil ──────────────────────────────────

const eyeShapes = (cx, cy, size) => [
  // White
  shapeGroup('EyeWhite', [
    ellipse('ball', 0, 0, size, size),
    fill(255, 255, 255),
    stroke(40, 40, 50, 0.3, 1.5),
  ], [cx, cy]),
  // Pupil
  shapeGroup('Pupil', [
    ellipse('pupil', 0, 0, size * 0.36 * 2, size * 0.36 * 2),
    fill(30, 30, 40),
  ], [cx, cy]),
  // Highlight
  shapeGroup('Highlight', [
    ellipse('hl', 0, 0, size * 0.22 * 2, size * 0.22 * 2),
    fill(255, 255, 255, 0.9),
  ], [cx - size * 0.14, cy - size * 0.18]),
]

// ── Monster builders ──────────────────────────────────

const fps = 30
const cx = 100
const cy = 100

const accessoryShapes = {
  meal: [
    shapeGroup('Bib', [
      rect('bib', 0, 0, 24, 10, 4),
      fill(255, 255, 255),
    ], [100, 75]),
  ],
  bath: [
    shapeGroup('Bubble1', [
      ellipse('b1', 0, 0, 16, 14),
      fill(135, 206, 250, 0.4),
    ], [95, 58]),
    shapeGroup('Bubble2', [
      ellipse('b2', 0, 0, 10, 10),
      fill(135, 206, 250, 0.3),
    ], [115, 54]),
  ],
  tidy: [
    shapeGroup('ToyBox', [
      rect('box', 0, 0, 20, 16, 3),
      fill(255, 180, 100),
    ], [105, 68]),
  ],
  school: [
    shapeGroup('Backpack', [
      rect('bag', 0, 0, 18, 14, 3),
      fill(100, 149, 237),
    ], [100, 70]),
  ],
  sleep: [
    shapeGroup('Moon', [
      ellipse('moon', 0, 0, 16, 14),
      fill(255, 250, 205, 0.7),
    ], [105, 60]),
  ],
}

const palettes = {
  meal:   { body: [255, 200, 150], belly: [255, 230, 200] },
  bath:   { body: [150, 210, 255], belly: [210, 235, 255] },
  tidy:   { body: [170, 220, 160], belly: [210, 240, 200] },
  school: { body: [255, 180, 180], belly: [255, 215, 215] },
  sleep:  { body: [200, 180, 230], belly: [230, 215, 245] },
}

/** Build a monster idle layer with breathing animation */
function monsterLayer(nm, p, nameSuffix, ind) {
  const pal = palettes[nm]
  const acc = accessoryShapes[nm]
  const bodyW = 55, bodyH = 50

  const shapes = [
    // Feet
    shapeGroup('FeetL', [
      ellipse('footPad', 0, 0, 18, 12),
      fill(60, 60, 80),
    ], [cx - 18, cy + 38]),
    shapeGroup('FeetR', [
      ellipse('footPad', 0, 0, 18, 12),
      fill(60, 60, 80),
    ], [cx + 18, cy + 38]),

    // Body
    shapeGroup('Body', [
      ellipse('bodyShape', 0, 0, bodyW * 2, bodyH * 2),
      fill(...pal.body),
      stroke(40, 40, 50, 0.15, 3),
    ], [cx, cy]),

    // Belly
    shapeGroup('Belly', [
      ellipse('belly', 0, 0, bodyW * 1.2, bodyH * 0.8),
      fill(...pal.belly, 0.6),
    ], [cx, cy + 6]),

    // Eyes
    ...eyeShapes(cx - 14, cy - 5, 14),
    ...eyeShapes(cx + 14, cy - 5, 14),

    // Mouth
    shapeGroup('Mouth', [
      pathShape('smile', [
        [0, 0], [0, 5.6], [0, 0],
        [-8, 0, 0, 2.4, 5.6, 5.6, 8, 0],
      ]),
      stroke(40, 40, 50, 0.4, 2),
    ], [cx, cy + 10]),

    // Blush
    shapeGroup('BlushL', [
      ellipse('b', 0, 0, 10, 6),
      fill(255, 150, 170, 0.35),
    ], [cx - 24, cy + 6]),
    shapeGroup('BlushR', [
      ellipse('b', 0, 0, 10, 6),
      fill(255, 150, 170, 0.35),
    ], [cx + 24, cy + 6]),

    // Accessory
    ...acc,
  ]

  // Breathing: Y position oscillates
  const totalFrames = 120
  const breathePeriod = 50
  const breatheAmplitude = -5
  const pKeyframes = []
  for (let f = 0; f <= totalFrames; f += Math.floor(breathePeriod / 2)) {
    const y = f % breathePeriod === 0 ? 100 : 100 + breatheAmplitude
    pKeyframes.push(kfe(f, pos3d(100, y), f % breathePeriod === 0 ? eInOut : eInOut))
  }
  // Ensure last frame
  if (pKeyframes[pKeyframes.length - 1].t < totalFrames) {
    pKeyframes.push(kfe(totalFrames, pos3d(100, 100), eInOut))
  }

  return layer(`monster_${nm}_${nameSuffix}`, shapes, {
    p: anim(pKeyframes),
  }, ind)
}

// ── Generate idle monsters ──────────────────────────

const monsterNames = ['meal', 'bath', 'tidy', 'school', 'sleep']

monsterNames.forEach((name, i) => {
  const layers = [monsterLayer(name, palettes[name], 'idle', 1)]
  const a = doc(
    `monster_${name}_idle`,
    200, 200, fps, 120, layers
  )
  fs.writeFileSync(path.join(OUT, `monster_${name}_idle.json`), JSON.stringify(a))
  console.log(`  ✓ monster_${name}_idle.json`)
})

// ── Celebration burst ────────────────────────────────

function sparkleBurst() {
  const layers = []

  // Central glow
  layers.push({
    ddd: 0, ind: 1, ty: 4, nm: 'Glow', sr: 1,
    ip: 0, op: 30, st: 0,
    ks: {
      o: anim([kfe(0, 0), kfe(5, 100, eIn), kfe(25, 0, eOut)]),
      r: sv(0),
      p: sv(pos3d(100, 100)),
      a: sv(pos3d(0, 0)),
      s: anim([kfe(0, [0, 0, 100]), kfe(8, [140, 140, 100], eOut), kfe(15, [100, 100, 100], eInOut)]),
    },
    ao: 0,
    shapes: [shapeGroup('glow', [
      ellipse('g', 0, 0, 100, 100),
      fill(255, 220, 100, 0.35),
    ], [0, 0])],
  })

  for (let i = 0; i < 10; i++) {
    const angle = (i / 10) * Math.PI * 2
    const dist = 55
    const tx = Math.cos(angle) * dist
    const ty = Math.sin(angle) * dist
    const delay = i * 2

    layers.push({
      ddd: 0, ind: 2 + i, ty: 4, nm: `Star${i}`, sr: 1,
      ip: 0, op: 30, st: 0,
      ks: {
        o: anim([kfe(delay, 100), kfe(delay + 10, 0, eOut)]),
        r: sv(0),
        p: anim([
          kfe(delay, pos3d(100, 100), eLinear),
          kfe(delay + 10, pos3d(100 + tx, 100 + ty), eOut),
        ]),
        a: sv(pos3d(0, 0)),
        s: anim([
          kfe(delay, [0, 0, 100]),
          kfe(delay + 5, [100, 100, 100], eOut),
          kfe(delay + 14, [30, 30, 100], eIn),
        ]),
      },
      ao: 0,
      shapes: [shapeGroup('st', [
        { ty: 'sr', sy: 1, d: 1,
          pt: sv(5), p: sv([0, 0]), r: sv(0),
          or: sv(8), os: sv(3), ir: sv(1.5), is: sv(0.7),
        },
        fill(255, 200 + i * 5, 50 + i * 15),
      ], [0, 0])],
    })
  }

  return doc('celebrate_burst', 200, 200, fps, 30, layers)
}

const burst = sparkleBurst()
fs.writeFileSync(path.join(OUT, 'celebrate_burst.json'), JSON.stringify(burst))
console.log(`  ✓ celebrate_burst.json`)

// ── Gacha machine idle ───────────────────────────────

function gachaIdle() {
  const layers = [
    {
      ddd: 0, ind: 1, ty: 4, nm: 'MachineBody', sr: 1,
      ip: 0, op: 100, st: 0,
      ks: {
        o: sv(100), r: sv(0),
        p: sv(pos3d(100, 100)),
        a: sv(pos3d(0, 0)),
        s: sv([100, 100, 100]),
      },
      ao: 0,
      shapes: [
        // Base
        shapeGroup('Base', [
          rect('base', 0, 0, 80, 70, 12),
          fill(255, 140, 180),
          stroke(220, 100, 150, 0.4, 3),
        ], [100, 115]),
        // Dome
        shapeGroup('Dome', [
          rect('dome', 0, 0, 54, 44, 28),
          fill(200, 230, 255, 0.45),
          stroke(150, 200, 240, 0.5, 2.5),
        ], [100, 78]),
        // Egg inside
        shapeGroup('Egg', [
          ellipse('egg', 0, 0, 20, 24),
          fill(255, 220, 100),
          stroke(230, 180, 60, 0.4, 2),
        ], [100, 82]),
        // Knob
        shapeGroup('Knob', [
          ellipse('knob', 0, 0, 12, 12),
          fill(255, 200, 50),
          stroke(200, 160, 40, 0.4, 2),
        ], [100, 152]),
        // Plate
        shapeGroup('Plate', [
          rect('plate', 0, 0, 56, 10, 5),
          fill(255, 120, 160),
          stroke(200, 80, 130, 0.3, 2),
        ], [100, 160]),
        // Glow behind dome
        shapeGroup('Glow', [
          ellipse('g', 0, 0, 60, 50),
          fill(255, 220, 150, 0.18),
        ], [100, 80]),
      ],
    },
  ]
  return doc('gacha_machine_idle', 200, 200, 30, 100, layers)
}

const gacha = gachaIdle()
fs.writeFileSync(path.join(OUT, 'gacha_machine_idle.json'), JSON.stringify(gacha))
console.log(`  ✓ gacha_machine_idle.json`)

// ── Gacha drop ───────────────────────────────────────

function gachaDrop() {
  const layers = []

  // Falling egg
  layers.push({
    ddd: 0, ind: 1, ty: 4, nm: 'Egg', sr: 1,
    ip: 0, op: 60, st: 0,
    ks: {
      o: sv(100), r: sv(0),
      p: anim([
        kfe(0, pos3d(100, -30), eLinear),
        kfe(15, pos3d(100, 98), eOut),
        kfe(18, pos3d(100, 95), eInOut),
        kfe(21, pos3d(100, 98), eInOut),
        kfe(24, pos3d(100, 97), eInOut),
        kfe(32, pos3d(100, 100), eInOut),
      ]),
      a: sv(pos3d(0, 0)),
      s: sv([100, 100, 100]),
      r: anim([
        kfe(0, 0), kfe(20, 0),
        kfe(23, -10, eLinear), kfe(26, 10, eLinear),
        kfe(29, -8, eLinear), kfe(32, 8, eLinear),
        kfe(35, 0, eInOut),
      ]),
    },
    ao: 0,
    shapes: [shapeGroup('egg', [
      ellipse('e', 0, 0, 28, 34),
      fill(255, 220, 100),
      stroke(230, 180, 60, 0.5, 2.5),
    ], [0, 0])],
  })

  // Burst light
  layers.push({
    ddd: 0, ind: 2, ty: 4, nm: 'Burst', sr: 1,
    ip: 0, op: 60, st: 0,
    ks: {
      o: anim([kfe(0, 0), kfe(40, 0), kfe(43, 100, eIn), kfe(55, 0, eOut)]),
      r: sv(0),
      p: sv(pos3d(100, 100)),
      a: sv(pos3d(0, 0)),
      s: anim([kfe(40, [0, 0, 100]), kfe(46, [160, 160, 100], eOut), kfe(54, [120, 120, 100], eIn)]),
    },
    ao: 0,
    shapes: [shapeGroup('light', [
      ellipse('l', 0, 0, 70, 70),
      fill(255, 240, 200, 0.6),
    ], [0, 0])],
  })

  // Stars
  for (let i = 0; i < 8; i++) {
    const angle = (i / 8) * Math.PI * 2
    const dist = 50
    const tx = Math.cos(angle) * dist
    const ty = Math.sin(angle) * dist
    const delay = 43 + i

    layers.push({
      ddd: 0, ind: 3 + i, ty: 4, nm: `Star${i}`, sr: 1,
      ip: 0, op: 60, st: 0,
      ks: {
        o: anim([kfe(delay, 100), kfe(delay + 12, 0, eOut)]),
        r: sv(0),
        p: anim([
          kfe(delay, pos3d(100, 100), eLinear),
          kfe(delay + 10, pos3d(100 + tx, 100 + ty), eOut),
        ]),
        a: sv(pos3d(0, 0)),
        s: anim([
          kfe(delay, [0, 0, 100]),
          kfe(delay + 5, [100, 100, 100], eOut),
          kfe(delay + 14, [30, 30, 100], eIn),
        ]),
      },
      ao: 0,
      shapes: [shapeGroup('s', [
        { ty: 'sr', sy: 1, d: 1,
          pt: sv(5), p: sv([0, 0]), r: sv(0),
          or: sv(7), os: sv(2.5), ir: sv(1.2), is: sv(0.6),
        },
        fill(255, 200 + i * 7, 50 + i * 15),
      ], [0, 0])],
    })
  }

  return doc('gacha_drop', 200, 200, 30, 60, layers)
}

const drop = gachaDrop()
fs.writeFileSync(path.join(OUT, 'gacha_drop.json'), JSON.stringify(drop))
console.log(`  ✓ gacha_drop.json`)

// ── Mood transform ───────────────────────────────────

function moodTransform() {
  const layers = []

  // Gray monster
  layers.push({
    ddd: 0, ind: 1, ty: 4, nm: 'GrayMonster', sr: 1,
    ip: 0, op: 90, st: 0,
    ks: {
      o: anim([kfe(0, 100), kfe(42, 100), kfe(58, 0, eIn)]),
      r: sv(0),
      p: sv(pos3d(100, 100)),
      a: sv(pos3d(0, 0)),
      s: anim([kfe(0, [100, 100, 100]), kfe(58, [0, 0, 100], eIn)]),
    },
    ao: 0,
    shapes: [
      shapeGroup('Body', [
        ellipse('b', 0, 0, 80, 72),
        fill(150, 150, 160),
        stroke(120, 120, 130, 0.2, 2),
      ], [0, 0]),
      ...eyeShapes(-12, -10, 12),
      ...eyeShapes(12, -10, 12),
      shapeGroup('SadMouth', [
        pathShape('sad', [[0, 0], [0, 0], [0, 0], [6, 4, 0, 0, 3, 1.5, 8, 4]]),
        stroke(80, 80, 90, 0.5, 2),
      ], [0, 4]),
      shapeGroup('Tear', [
        ellipse('t', 0, 0, 3, 5),
        fill(150, 200, 255, 0.7),
      ], [-20, 8]),
    ],
  })

  // Color monster
  layers.push({
    ddd: 0, ind: 2, ty: 4, nm: 'ColorMonster', sr: 1,
    ip: 0, op: 90, st: 0,
    ks: {
      o: anim([kfe(0, 0), kfe(42, 0), kfe(54, 100, eIn)]),
      r: sv(0),
      p: sv(pos3d(100, 100)),
      a: sv(pos3d(0, 0)),
      s: anim([kfe(0, [0, 0, 100]), kfe(50, [110, 110, 100], eOut)]),
    },
    ao: 0,
    shapes: [
      shapeGroup('Body', [
        ellipse('b', 0, 0, 80, 72),
        fill(170, 130, 255),
        stroke(80, 60, 180, 0.3, 2),
      ], [0, 0]),
      ...eyeShapes(-12, -12, 14),
      ...eyeShapes(12, -12, 14),
      shapeGroup('HappyMouth', [
        pathShape('smile', [[0, 0], [0, 5.6], [0, 0], [-8, 0, 0, 2.4, 5.6, 5.6, 8, 0]]),
        stroke(60, 40, 80, 0.5, 2),
      ], [0, 6]),
      shapeGroup('BlushL', [
        ellipse('b', 0, 0, 10, 5),
        fill(255, 150, 180, 0.5),
      ], [-22, 6]),
      shapeGroup('BlushR', [
        ellipse('b', 0, 0, 10, 5),
        fill(255, 150, 180, 0.5),
      ], [22, 6]),
      // Stars after transform
      ...[0, 72, 144, 216, 288].map((angle, i) => {
        const rad = (angle * Math.PI) / 180
        const d = 60
        return shapeGroup(`Spark${i}`, [
          { ty: 'sr', sy: 1, d: 1,
            pt: sv(5), p: sv([0, 0]), r: sv(0),
            or: sv(8), os: sv(3), ir: sv(1.5), is: sv(0.7),
          },
          fill(200 + i * 10, 180, 255),
        ], [Math.cos(rad) * d, Math.sin(rad) * d])
      }),
    ],
  })

  return doc('mood_transform', 200, 200, 30, 90, layers)
}

const mood = moodTransform()
fs.writeFileSync(path.join(OUT, 'mood_transform.json'), JSON.stringify(mood))
console.log(`  ✓ mood_transform.json`)

console.log('\n✅ All Lottie assets generated!')
