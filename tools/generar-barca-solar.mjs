// Genera un modelo 3D ilustrativo (GLB) de la barca solar de Keops.
//
// Es una interpretación estilizada creada para este proyecto académico:
// no es una réplica arqueológica ni se basa en medidas reales.
// Uso: node tools/generar-barca-solar.mjs
// Salida: src/main/resources/static/models/historia/barca-solar-keops.glb
//
// No requiere dependencias: construye la geometría con triángulos y escribe
// el formato binario glTF 2.0 (GLB) directamente.

import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const SALIDA = join(dirname(fileURLToPath(import.meta.url)), "..",
    "src/main/resources/static/models/historia/barca-solar-keops.glb");

// ---------- Utilidades vectoriales ----------
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const add = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
const mul = (a, s) => [a[0] * s, a[1] * s, a[2] * s];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const norm = (a) => { const l = Math.hypot(...a) || 1; return [a[0] / l, a[1] / l, a[2] / l]; };

// Cada material acumula triángulos con sombreado plano (normal por cara).
function crearMalla() {
    const posiciones = [];
    const normales = [];
    return {
        posiciones,
        normales,
        triangulo(a, b, c) {
            const n = norm(cross(sub(b, a), sub(c, a)));
            for (const p of [a, b, c]) { posiciones.push(...p); normales.push(...n); }
        },
        cuadrilatero(a, b, c, d) { this.triangulo(a, b, c); this.triangulo(a, c, d); }
    };
}

const madera = crearMalla();
const maderaOscura = crearMalla();
const dorado = crearMalla();

// Prisma rectangular entre dos puntos (remos, postes, mástiles).
function prisma(malla, p0, p1, ancho, alto = ancho) {
    const eje = norm(sub(p1, p0));
    const ref = Math.abs(eje[1]) > 0.9 ? [1, 0, 0] : [0, 1, 0];
    const u = mul(norm(cross(eje, ref)), ancho / 2);
    const v = mul(norm(cross(eje, u)), alto / 2);
    const esquinas = (p) => [add(add(p, u), v), add(sub(p, u), v), sub(sub(p, u), v), sub(add(p, u), v)];
    const a = esquinas(p0);
    const b = esquinas(p1);
    for (let i = 0; i < 4; i++) {
        const j = (i + 1) % 4;
        malla.cuadrilatero(a[i], a[j], b[j], b[i]);
    }
    malla.cuadrilatero(a[3], a[2], a[1], a[0]);
    malla.cuadrilatero(b[0], b[1], b[2], b[3]);
}

// Caja alineada a los ejes (cabina y toldo).
function caja(malla, centro, tam) {
    const [cx, cy, cz] = centro;
    const [sx, sy, sz] = mul(tam, 0.5);
    const p0 = [cx, cy - sy, cz];
    const p1 = [cx, cy + sy, cz];
    prisma(malla, p0, p1, sz * 2, sx * 2);
}

// ---------- Casco ----------
// Eje X: proa (+) a popa (-). Eje Y: altura. Eje Z: babor/estribor.
const LARGO = 4;
const SECCIONES = 56;
const SEGMENTOS = 14;

function perfil(t) {
    const ancho = 0.42 * Math.pow(Math.max(0, 1 - t * t), 0.55) + 0.012;
    const cubierta = 0.22 + 0.42 * Math.pow(Math.abs(t), 5);
    const quilla = -0.17 * Math.pow(Math.max(0, 1 - t * t), 0.7) + 0.45 * Math.pow(Math.abs(t), 5);
    return { ancho, cubierta, quilla };
}

function puntoCasco(t, a) {
    const { ancho, cubierta, quilla } = perfil(t);
    return [t * LARGO / 2, cubierta - (cubierta - quilla) * Math.sin(a), ancho * Math.cos(a)];
}

for (let i = 0; i < SECCIONES; i++) {
    const t0 = -1 + (2 * i) / SECCIONES;
    const t1 = -1 + (2 * (i + 1)) / SECCIONES;
    for (let k = 0; k < SEGMENTOS; k++) {
        const a0 = (Math.PI * k) / SEGMENTOS;
        const a1 = (Math.PI * (k + 1)) / SEGMENTOS;
        madera.cuadrilatero(puntoCasco(t0, a0), puntoCasco(t1, a0), puntoCasco(t1, a1), puntoCasco(t0, a1));
    }
    // Cubierta plana en la zona central.
    if (Math.abs(t0) < 0.82 && Math.abs(t1) < 0.82) {
        const d0 = perfil(t0);
        const d1 = perfil(t1);
        const y0 = d0.cubierta - 0.04;
        const y1 = d1.cubierta - 0.04;
        const x0 = t0 * LARGO / 2;
        const x1 = t1 * LARGO / 2;
        maderaOscura.cuadrilatero(
            [x0, y0, -d0.ancho * 0.97], [x0, y0, d0.ancho * 0.97],
            [x1, y1, d1.ancho * 0.97], [x1, y1, -d1.ancho * 0.97]);
    }
}

// ---------- Remates en forma de papiro (proa y popa) ----------
function remate(signo, altura, curva) {
    const extremo = puntoCasco(signo * 0.995, 0);
    const control = [extremo[0] + signo * 0.25, extremo[1] + altura * 0.6, 0];
    const fin = [extremo[0] + signo * 0.1 - signo * curva, extremo[1] + altura, 0];
    const pasos = 10;
    let anterior = extremo;
    for (let s = 1; s <= pasos; s++) {
        const t = s / pasos;
        const p = add(add(mul(extremo, (1 - t) ** 2), mul(control, 2 * t * (1 - t))), mul(fin, t * t));
        prisma(madera, anterior, p, 0.07 - 0.035 * t);
        anterior = p;
    }
    // Umbela dorada al final del remate.
    prisma(dorado, anterior, add(anterior, [-signo * 0.05, 0.08, 0]), 0.13, 0.13);
}
remate(1, 0.55, 0.05);
remate(-1, 0.75, 0.35);

// ---------- Cabina principal y toldo de proa ----------
caja(maderaOscura, [-0.45, 0.38, 0], [1.2, 0.36, 0.5]);
caja(madera, [-0.45, 0.58, 0], [1.34, 0.04, 0.6]);
for (const x of [0.55, 1.05]) {
    for (const z of [-0.2, 0.2]) {
        prisma(madera, [x, 0.2, z], [x, 0.55, z], 0.03);
    }
}
caja(madera, [0.8, 0.57, 0], [0.62, 0.03, 0.5]);

// ---------- Remos (cinco por banda) y timones de popa ----------
for (let i = 0; i < 5; i++) {
    const x = -0.2 + i * 0.32;
    for (const lado of [-1, 1]) {
        const borde = [x, 0.27, lado * (perfil((2 * x) / LARGO).ancho + 0.01)];
        const pala = [x - 0.15, -0.3, lado * 1.15];
        prisma(madera, borde, pala, 0.025);
        const dir = norm(sub(pala, borde));
        prisma(maderaOscura, pala, add(pala, mul(dir, 0.28)), 0.11, 0.015);
    }
}
for (const lado of [-1, 1]) {
    const apoyo = [-1.55, 0.42, lado * 0.14];
    const pala = [-2.05, -0.25, lado * 0.32];
    prisma(madera, apoyo, pala, 0.03);
    prisma(maderaOscura, pala, add(pala, mul(norm(sub(pala, apoyo)), 0.3)), 0.13, 0.015);
}

// ---------- Escritura GLB ----------
// baseColorFactor está en espacio de color lineal (no sRGB), por eso los valores son bajos.
const mallas = [
    { malla: madera, color: [0.25, 0.11, 0.035, 1], rugosidad: 0.85, metal: 0 },
    { malla: maderaOscura, color: [0.11, 0.045, 0.015, 1], rugosidad: 0.9, metal: 0 },
    { malla: dorado, color: [0.56, 0.36, 0.02, 1], rugosidad: 0.4, metal: 0.6 }
];

const partesBinarias = [];
const bufferViews = [];
const accessors = [];
const primitives = [];
let desplazamiento = 0;

function agregarVista(datos) {
    const bytes = Buffer.from(new Float32Array(datos).buffer);
    bufferViews.push({ buffer: 0, byteOffset: desplazamiento, byteLength: bytes.length, target: 34962 });
    partesBinarias.push(bytes);
    desplazamiento += bytes.length;
    return bufferViews.length - 1;
}

mallas.forEach(({ malla }, indice) => {
    const cantidad = malla.posiciones.length / 3;
    const min = [Infinity, Infinity, Infinity];
    const max = [-Infinity, -Infinity, -Infinity];
    for (let i = 0; i < malla.posiciones.length; i++) {
        min[i % 3] = Math.min(min[i % 3], malla.posiciones[i]);
        max[i % 3] = Math.max(max[i % 3], malla.posiciones[i]);
    }
    accessors.push({ bufferView: agregarVista(malla.posiciones), componentType: 5126, count: cantidad, type: "VEC3", min, max });
    accessors.push({ bufferView: agregarVista(malla.normales), componentType: 5126, count: cantidad, type: "VEC3" });
    primitives.push({ attributes: { POSITION: accessors.length - 2, NORMAL: accessors.length - 1 }, material: indice });
});

const gltf = {
    asset: { version: "2.0", generator: "Gran Museo Egipcio - generar-barca-solar.mjs" },
    scene: 0,
    scenes: [{ nodes: [0] }],
    nodes: [{ mesh: 0, name: "BarcaSolarIlustrativa" }],
    meshes: [{ name: "BarcaSolar", primitives }],
    materials: mallas.map(({ color, rugosidad, metal }, i) => ({
        name: ["Madera", "MaderaOscura", "Dorado"][i],
        doubleSided: true,
        pbrMetallicRoughness: { baseColorFactor: color, roughnessFactor: rugosidad, metallicFactor: metal }
    })),
    accessors,
    bufferViews,
    buffers: [{ byteLength: desplazamiento }]
};

const rellenar = (buf, relleno) => Buffer.concat([buf, Buffer.alloc((4 - (buf.length % 4)) % 4, relleno)]);
const json = rellenar(Buffer.from(JSON.stringify(gltf)), 0x20);
const bin = rellenar(Buffer.concat(partesBinarias), 0);
const encabezadoChunk = (longitud, tipo) => { const b = Buffer.alloc(8); b.writeUInt32LE(longitud, 0); b.writeUInt32LE(tipo, 4); return b; };
const total = 12 + 8 + json.length + 8 + bin.length;
const encabezado = Buffer.alloc(12);
encabezado.writeUInt32LE(0x46546c67, 0); // "glTF"
encabezado.writeUInt32LE(2, 4);
encabezado.writeUInt32LE(total, 8);

mkdirSync(dirname(SALIDA), { recursive: true });
writeFileSync(SALIDA, Buffer.concat([encabezado, encabezadoChunk(json.length, 0x4e4f534a), json, encabezadoChunk(bin.length, 0x004e4942), bin]));
const triangulos = mallas.reduce((s, { malla }) => s + malla.posiciones.length / 9, 0);
console.log(`GLB generado: ${SALIDA} (${total} bytes, ${triangulos} triángulos)`);
