// Desenha o pacote do Bedrock (modelo, animações e skins do build/rp) fora do jogo: é a prévia, não o jogo.
import * as T from "three";
const D = window.DADOS;
const tex = (b64) => { const t = new T.TextureLoader().load("data:image/png;base64," + b64); t.magFilter = t.minFilter = T.NearestFilter; t.flipY = false; t.colorSpace = T.SRGBColorSpace; return t; };
function caixa(c, W, H) {
  const i = c.inflate ?? 0, [ox, oy, oz] = c.origin, [w, h, d] = c.size, x0 = -(ox + w) - i, x1 = -ox + i, y0 = oy - i, y1 = oy + h + i, z0 = oz - i, z1 = oz + d + i;
  const P = [], U = [], I = [];
  // quatro cantos na ordem: cima-esquerda, cima-direita, baixo-direita, baixo-esquerda (como a textura é lida)
  const f = (q, u, v, uw, vh) => { const n = P.length / 3; P.push(...q.flat()); U.push(u / W, v / H, (u + uw) / W, v / H, (u + uw) / W, (v + vh) / H, u / W, (v + vh) / H); I.push(n, n + 1, n + 2, n, n + 2, n + 3); };
  if (Array.isArray(c.uv)) {
    const [u, v] = c.uv;
    f([[x1, y1, z1], [x1, y1, z0], [x1, y0, z0], [x1, y0, z1]], u, v + d, d, h);
    f([[x1, y1, z0], [x0, y1, z0], [x0, y0, z0], [x1, y0, z0]], u + d, v + d, w, h);
    f([[x0, y1, z0], [x0, y1, z1], [x0, y0, z1], [x0, y0, z0]], u + d + w, v + d, d, h);
    f([[x0, y1, z1], [x1, y1, z1], [x1, y0, z1], [x0, y0, z1]], u + 2 * d + w, v + d, w, h);
    f([[x1, y1, z1], [x0, y1, z1], [x0, y1, z0], [x1, y1, z0]], u + d, v, w, d);
    f([[x1, y0, z1], [x0, y0, z1], [x0, y0, z0], [x1, y0, z0]], u + d + w, v, w, d);
  } else for (const [q, k] of [[[[x1, y1, z1], [x0, y1, z1], [x0, y1, z0], [x1, y1, z0]], "up"], [[[x1, y0, z1], [x0, y0, z1], [x0, y0, z0], [x1, y0, z0]], "down"], [[[x1, y1, z0], [x0, y1, z0], [x0, y0, z0], [x1, y0, z0]], "north"], [[[x0, y1, z1], [x1, y1, z1], [x1, y0, z1], [x0, y0, z1]], "south"], [[[x1, y1, z1], [x1, y1, z0], [x1, y0, z0], [x1, y0, z1]], "west"], [[[x0, y1, z0], [x0, y1, z1], [x0, y0, z1], [x0, y0, z0]], "east"]].filter((x) => c.uv[x[1]])) f(q, ...c.uv[k].uv, ...c.uv[k].uv_size);
  const g = new T.BufferGeometry(); g.setAttribute("position", new T.Float32BufferAttribute(P, 3)); g.setAttribute("uv", new T.Float32BufferAttribute(U, 2)); g.setIndex(I); g.computeVertexNormals(); return g;
}
export class Boneco {
  constructor(geo, mat, escala) {
    const m = geo["minecraft:geometry"][0], W = m.description.texture_width, H = m.description.texture_height; this.g = new T.Group(); this.b = {};
    for (const b of m.bones) { const o = new T.Group(); o.rotation.order = "ZYX"; this.b[b.name.toLowerCase()] = { o, p: b.pivot, pai: b.parent?.toLowerCase(), r0: b.rotation ?? [0, 0, 0] }; for (const c of b.cubes ?? []) { const k = new T.Mesh(caixa(c, W, H), mat); k.position.set(b.pivot[0], -b.pivot[1], -b.pivot[2]); o.add(k); } }
    for (const b of Object.values(this.b)) { const q = b.pai ? this.b[b.pai] : null; (q ? q.o : this.g).add(b.o); b.base = [-(b.p[0] - (q?.p[0] ?? 0)), b.p[1] - (q?.p[1] ?? 0), b.p[2] - (q?.p[2] ?? 0)]; }
    this.g.scale.setScalar(escala / 16); this.pose([]);
  }
  /** anims: [[animação, tempo em segundos, peso]] */
  pose(anims, prop = {}) {
    const s = {}; for (const n in this.b) s[n] = { r: [0, 0, 0], p: [0, 0, 0], e: [1, 1, 1] };
    for (const [a, t0, peso] of anims) {
      const L = a.animation_length ?? 1, t = a.loop === true ? t0 % L : Math.min(t0, L);
      for (const [n, ch] of Object.entries(a.bones)) { const q = s[n.toLowerCase()]; if (!q) continue;
        for (const [c, k] of Object.entries(ch)) { const v = canal(k, t, prop); if (c === "rotation") v.forEach((x, i) => (q.r[i] += x * peso)); if (c === "position") v.forEach((x, i) => (q.p[i] += x * peso)); if (c === "scale") v.forEach((x, i) => (q.e[i] *= 1 + (x - 1) * peso)); } }
    }
    for (const n in s) { const { o, base, r0 } = this.b[n], q = s[n], R = Math.PI / 180; o.position.set(base[0] - q.p[0], base[1] + q.p[1], base[2] + q.p[2]); o.rotation.set(-(q.r[0] + r0[0]) * R, -(q.r[1] + r0[1]) * R, (q.r[2] + r0[2]) * R); o.scale.set(Math.max(1e-4, q.e[0]), Math.max(1e-4, q.e[1]), Math.max(1e-4, q.e[2])); }
  }
}
const cache = {};
const G = Math.PI / 180, MOL = { sin: (g) => Math.sin(g * G), cos: (g) => Math.cos(g * G), atan2: (y, x) => Math.atan2(y, x) / G, asin: (x) => Math.asin(x) / G, sqrt: Math.sqrt, pow: Math.pow, min: Math.min, max: Math.max, abs: Math.abs, clamp: (v, a, b) => Math.min(b, Math.max(a, v)) };
const js = (x) => x.replace(/math\./g, "M.").replace(/\bv\./g, "V.").replace(/q\.anim_time/g, "t").replace(/q\.delta_time/g, "0").replace(/q\.target_x_rotation/g, "(P.olhaX ?? 0)").replace(/q\.target_y_rotation/g, "(P.olhaY ?? 0)").replace(/q\.is_local_player/g, "(P.eu ?? 0)").replace(/q\.ground_speed/g, "(P.vh ?? 0)").replace(/q\.vertical_speed/g, "(P.vy ?? 0)").replace(/q\.property\('froggydude:(\w+)'\)/g, "(P.$1 ?? 0)");
export const V = {};
function conta(x, t, prop) { if (typeof x === "number") return x; return (cache[x] ??= new Function("t", "P", "M", "V", "return " + js(x)))(t, prop, MOL, V); }
export function antes(linhas, prop) { for (const l of linhas) (cache[l] ??= new Function("t", "P", "M", "V", js(l)))(0, prop, MOL, V); }
function canal(k, t, prop) {
  const lista = (v) => v.map((x) => conta(x, t, prop)); if (Array.isArray(k)) return lista(k); if (typeof k !== "object") return lista([k, k, k]);
  const ts = Object.keys(k).map((s) => [+s, k[s]]).sort((a, b) => a[0] - b[0]); const antes = (v) => lista(v.pre ?? v), depois = (v) => lista(v.post ?? v);
  if (t <= ts[0][0]) return depois(ts[0][1]);
  for (let i = 1; i < ts.length; i++) if (t < ts[i][0]) { const a = depois(ts[i - 1][1]), b = antes(ts[i][1]), f = (t - ts[i - 1][0]) / (ts[i][0] - ts[i - 1][0]); return a.map((x, j) => x + (b[j] - x) * f); }
  return depois(ts[ts.length - 1][1]);
}
const [L, A] = [960, 540];
const r = new T.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true }); r.setSize(L, A); document.body.append(r.domElement);
const c = new T.Scene(); c.background = new T.Color(0x8fb8ff); c.add(new T.AmbientLight(0xffffff, 2.1)); const sol = new T.DirectionalLight(0xffffff, 1.6); sol.position.set(3, 8, -4); c.add(sol);
const chao = new T.Mesh(new T.PlaneGeometry(80, 80, 1, 1), new T.MeshLambertMaterial({ color: 0x6aa84f })); chao.rotation.x = -Math.PI / 2; c.add(chao); const gr = new T.GridHelper(80, 80, 0x4f8a38, 0x5c9943); gr.position.y = 0.01; c.add(gr);
const mats = D.skins.map((s) => new T.MeshLambertMaterial({ map: tex(s), alphaTest: 0.5, side: T.DoubleSide }));
const sapo = new Boneco(D.geo, mats[0], 1.05), lingua = new Boneco(D.lingua, new T.MeshLambertMaterial({ map: tex(D.linguaTex), side: T.DoubleSide }), 1.05); c.add(sapo.g, lingua.g);
const bocas = D.bocas.map((s) => new T.MeshLambertMaterial({ map: tex(s), transparent: true, side: T.DoubleSide, polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -1 })), boca = new Boneco(D.geo, bocas[0], 1.05); c.add(boca.g); // a boca suja
// quem ele pega: um jogador qualquer (pele, camisa azul, calça roxa)
const pinta = document.createElement("canvas"); pinta.width = pinta.height = 64; const px = pinta.getContext("2d");
for (const [cor, x, y, w, h] of [["#c69076", 0, 0, 32, 16], ["#4a2f1b", 8, 0, 8, 8], ["#4a2f1b", 8, 8, 8, 2], ["#fff", 9, 12, 2, 1], ["#fff", 13, 12, 2, 1], ["#3b4aa8", 10, 12, 1, 1], ["#3b4aa8", 13, 12, 1, 1], ["#7a4a38", 11, 14, 2, 1], ["#0aa6a6", 16, 16, 24, 16], ["#c69076", 40, 16, 16, 16], ["#0aa6a6", 40, 16, 16, 8], ["#3f3a9c", 0, 16, 16, 16], ["#5a5a5a", 0, 29, 16, 3]]) { px.fillStyle = cor; px.fillRect(x, y, w, h); }
const pele = new T.CanvasTexture(pinta); pele.magFilter = pele.minFilter = T.NearestFilter; pele.flipY = false; pele.colorSpace = T.SRGBColorSpace;
const osso = (name, parent, pivot, origin, size, uv) => ({ name, parent, pivot, cubes: origin ? [{ origin, size, uv }] : [] });
const matL = new T.MeshLambertMaterial({ map: tex(D.linguaTex), side: T.DoubleSide }), fita = new Boneco({ "minecraft:geometry": [D.fita["minecraft:geometry"][0]] }, matL, 1.05), volta = new Boneco({ "minecraft:geometry": [D.fita["minecraft:geometry"][1]] }, matL, 1); c.add(fita.g, volta.g);
const tocos = new Boneco(D.tocos, new T.MeshLambertMaterial({ map: tex(D.tocoTex), side: T.DoubleSide }), 1.05); c.add(tocos.g); // a carne do golpe final
const braco = new Boneco({ "minecraft:geometry": [D.braco["minecraft:geometry"][0]] }, new T.MeshLambertMaterial({ map: tex(D.bracoTex), side: T.DoubleSide }), 1.05); c.add(braco.g); // o que ele come
const carnes = D.carnes.map((b) => new T.MeshLambertMaterial({ map: tex(b), side: T.DoubleSide, transparent: true, alphaTest: 0.5 })), carne = new Boneco({ "minecraft:geometry": [D.carne["minecraft:geometry"][0]] }, carnes[0] ?? new T.MeshLambertMaterial({ color: 0xb03030 }), 1.05); c.add(carne.g); // a isca na boca
const soltos = new T.Group(); c.add(soltos); // itens no chão e coisas voando
const vit = new Boneco({ "minecraft:geometry": [{ description: { texture_width: 64, texture_height: 64 }, bones: [osso("root", undefined, [0, 0, 0]), osso("waist", "root", [0, 12, 0]), osso("body", "waist", [0, 24, 0], [-4, 12, -2], [8, 12, 4], [16, 16]), osso("head", "body", [0, 24, 0], [-4, 24, -4], [8, 8, 8], [0, 0]),
  osso("rightArm", "body", [-5, 22, 0], [-8, 12, -2], [4, 12, 4], [40, 16]), osso("leftArm", "body", [5, 22, 0], [4, 12, -2], [4, 12, 4], [40, 16]), osso("rightLeg", "root", [-1.9, 12, 0], [-3.9, 0, -2], [4, 12, 4], [0, 16]), osso("leftLeg", "root", [1.9, 12, 0], [-0.1, 0, -2], [4, 12, 4], [0, 16])] }] }, new T.MeshLambertMaterial({ map: pele, side: T.DoubleSide }), 0.9375);
c.add(vit.g);
// o toco no ombro é um item: o osso "body" dele gruda no do jogador
const tocoNoOmbro = new Boneco({ "minecraft:geometry": [D.braco["minecraft:geometry"][1]] }, new T.MeshLambertMaterial({ map: tex(D.tocoTex), side: T.DoubleSide }), 1).b.body.o; vit.b.body.o.add(tocoNoOmbro);
// o renascer: os seis pedaços e a língua enrolada (cada um é uma entidade parada no lugar da cabeça)
const pecas = D.pecas["minecraft:geometry"].slice(0, 6).map((g) => new Boneco({ "minecraft:geometry": [g] }, mats[0], 1.05)), corda = new Boneco({ "minecraft:geometry": [D.pecas["minecraft:geometry"].at(-1)] }, matL, 1.05);
for (const b of [...pecas, corda]) c.add(b.g);
// o corpo mole: as dez geometrias, cada uma no lugar e no giro (quatérnio) que a física deu
const moles = D.pecas["minecraft:geometry"].slice(0, 10).map((g) => { const b = new Boneco({ "minecraft:geometry": [g] }, mats[0], 1.05), o = new T.Group(); o.add(b.g); c.add(o); return { b, o }; });
// blocos soltos do cenário: [x, y, z, largura, altura, fundo]
const blocos = new T.Group(); c.add(blocos);
const cam = new T.PerspectiveCamera(window.FOV ?? 70, L / A, 0.05, 200);
const AN = (n) => D.anim["animation.froggydude." + n];
const vira = (o, yaw) => (o.rotation.y = (-yaw * Math.PI) / 180 + Math.PI); // yaw do Minecraft: 0 = +Z; o modelo olha pra -Z
// o sangue na tela (ui/hud_screen.json), lido como o jogo lê: âncora, tamanho e deslocamento em partes do pai ("%y" = da própria altura)
const figuras = {}; for (const [n, b] of Object.entries(D.telas)) (figuras[n] = new Image()).src = "data:image/png;base64," + b;
const folha = document.createElement("canvas"); folha.width = L; folha.height = A; const fx = folha.getContext("2d"); fx.imageSmoothingEnabled = false;
const acende = (e, t) => { const m = e.bindings?.[1].source_property_name.match(/- '(.*)'\)/); return !m || t.replaceAll(m[1], "") !== t; }, ANC = { top_left: [0, 0], top_middle: [0.5, 0], center: [0.5, 0.5] };
function desenha(e, t, X, Y, W, H) {
  if (!acende(e, t)) return; const [sw, sh] = e.size ?? ["100%", "100%"], h = (parseFloat(sh) / 100) * H, w = sw.endsWith("%y") ? (parseFloat(sw) / 100) * h : (parseFloat(sw) / 100) * W, de = ANC[e.anchor_from ?? "center"], ate = ANC[e.anchor_to ?? "center"], [ox, oy] = (e.offset ?? ["0%", "0%"]).map(parseFloat);
  const x = X + de[0] * W + (ox / 100) * W - ate[0] * w, y = Y + de[1] * H + (oy / 100) * H - ate[1] * h; if (e.type === "image") { fx.globalAlpha = e.alpha ?? 1; fx.drawImage(figuras[e.texture], x, y, w, h); fx.globalAlpha = 1; }
  for (const k of e.controls ?? []) for (const f of Object.values(k)) desenha(f, t, x, y, w, h);
}
/** q = { sapo:{x,y,z,yaw}, anims:[[nome,t,peso]], skin, boca (0 a 21), tela (o título do tela.js), carne (0 a 11), soltos:[{x,y,z,w, carne | h,d,cor, rx,ry,rz}], mole:[[parte,x,y,z,qx,qy,qz,qw]], lingua, vit:{x,y,z,yaw,anim,t}|null, cam:{x,y,z, pitch,yaw | olha:{x,y,z}} } */
window.quadro = (q) => {
  for (const b of [sapo, lingua]) { b.g.position.set(q.sapo.x, q.sapo.y, q.sapo.z); vira(b.g, q.sapo.yaw); b.pose(q.anims.map(([n, t, p]) => [AN(n), t, p]), { lingua: q.lingua ?? 0, ritmo: 1, olhaX: q.olhaX, olhaY: q.olhaY, vh: q.vh, vy: q.vy }); }
  lingua.g.visible = (q.lingua ?? 0) > 0.1; sapo.g.traverse((m) => m.isMesh && (m.material = mats[q.skin ?? 0]));
  boca.g.visible = q.boca > 0; if (q.boca > 0) { boca.g.position.copy(sapo.g.position); vira(boca.g, q.sapo.yaw); boca.pose(q.anims.map(([n, t, p]) => [AN(n), t, p]), { ritmo: 1, olhaX: q.olhaX, olhaY: q.olhaY }); boca.g.traverse((m) => m.isMesh && (m.material = bocas[q.boca - 1])); }
  const R = q.pecas; sapo.g.visible = !R || !!q.inteiro; for (const b of [...pecas, corda]) b.g.visible = !!R;
  if (R) { // { o:[x,y,z], p:[[x,y,z,qx,qy,qz,qw] x6], c:{ex..lf}|null }
    const poe = (b, cli, anim, P) => { antes([...cli.initialize, ...cli.pre_animation], { vez: 1, ...P }); b.g.position.set(...R.o); vira(b.g, 0); b.pose([[AN(anim), 0, 1]], P); };
    pecas.forEach((b, i) => { b.g.traverse((m) => m.isMesh && (m.material = mats[q.skin ?? 0])); poe(b, D.cliPeca, "peca", Object.fromEntries(["x", "y", "z", "qx", "qy", "qz", "qw"].map((k, j) => [k, R.p[i][j]]))); });
    corda.g.visible = !!R.c && R.c.fr > 0.01; if (corda.g.visible) poe(corda, D.cliCorda, "corda", R.c); }
  for (const m of moles) m.o.visible = false;
  if (q.mole) { sapo.g.visible = lingua.g.visible = false; for (const [p, x, y, z, a, b, c2, w] of q.mole) { const m = moles[p]; m.o.visible = true; m.o.position.set(q.sapo.x + x, q.sapo.y + y, q.sapo.z + z); m.o.quaternion.set(a, b, c2, w); m.b.g.traverse((k) => k.isMesh && (k.material = mats[q.skin ?? 0])); } }
  if (q.blocos) { blocos.clear(); for (const [x, y, z, w, h, d, cor] of q.blocos) { const m = new T.Mesh(new T.BoxGeometry(w, h, d), new T.MeshLambertMaterial({ color: cor ?? 0x8a8a8a })); m.position.set(x + w / 2, y + h / 2, z + d / 2); blocos.add(m); } }
  fita.g.visible = !!q.fita; volta.g.visible = !!q.fita && !q.semVolta;
  if (q.fita) { // q.fita = { t (tick do golpe), longe, sobe, base }
    const P = { ...q.fita, fita: 1 }; antes(["v.t=" + q.fita.t + ";", ...D.pre.slice(1)], P); fita.g.position.copy(sapo.g.position); vira(fita.g, q.sapo.yaw); fita.pose([[AN("fita"), 0, 1]], P); if (q.vit) volta.g.position.set(q.vit.x, q.vit.y, q.vit.z); vira(volta.g, q.sapo.yaw + 180); lingua.g.visible = false; }
  const TOCOS = { finisher: "tocos", finisher_r: "tocos_r", arm_rip: "tocos_braco" }, fim = q.anims.find((a) => TOCOS[a[0]]); tocos.g.visible = !!fim; if (fim) { tocos.g.position.copy(sapo.g.position); vira(tocos.g, q.sapo.yaw); tocos.pose([[AN(TOCOS[fim[0]]), fim[1], 1]]); }
  braco.g.visible = q.braco > 0; if (q.braco > 0) { braco.g.position.copy(sapo.g.position); vira(braco.g, q.sapo.yaw); braco.pose([...q.anims.map(([n, t, p]) => [AN(n), t, p]), [AN("braco"), 0, 1]], { braco: q.braco, ritmo: 1 }); }
  carne.g.visible = q.carne > 0; if (q.carne > 0) { carne.g.position.copy(sapo.g.position); vira(carne.g, q.sapo.yaw); carne.pose(q.anims.map(([n, t, p]) => [AN(n), t, p]), { ritmo: 1 }); if (carnes.length) carne.g.traverse((m) => m.isMesh && (m.material = carnes[q.carne - 1])); }
  soltos.clear(); for (const i of q.soltos ?? []) { const m = i.carne ? new T.Mesh(new T.PlaneGeometry(i.w, i.w), carnes[i.carne - 1]) : new T.Mesh(new T.BoxGeometry(i.w, i.h, i.d), new T.MeshLambertMaterial({ color: i.cor })); m.position.set(i.x, i.y, i.z); m.rotation.set(i.rx ?? 0, i.ry ?? 0, i.rz ?? 0); soltos.add(m); }
  tocoNoOmbro.visible = !!q.vit?.toco; tocoNoOmbro.position.set(0, 0, 0);
  if (q.fov) { cam.fov = q.fov; cam.updateProjectionMatrix(); }
  vit.g.visible = !!q.vit; if (q.vit) { vit.g.position.set(q.vit.x, q.vit.y, q.vit.z); vira(vit.g, q.vit.yaw); vit.pose([...(q.vit.anim ? [[AN(q.vit.anim), q.vit.t, 1]] : []), ...(q.vit.sem ? [[AN("sem_braco"), 0, 1]] : [])], q.vit); }
  cam.position.set(q.cam.x, q.cam.y, q.cam.z); if (q.cam.olha) cam.lookAt(q.cam.olha.x, q.cam.olha.y, q.cam.olha.z); else { const p = (q.cam.pitch * Math.PI) / 180, y = (q.cam.yaw * Math.PI) / 180; cam.lookAt(q.cam.x - Math.sin(y) * Math.cos(p), q.cam.y - Math.sin(p), q.cam.z + Math.cos(y) * Math.cos(p)); }
  if (q.cam.roll) cam.rotateZ((q.cam.roll * Math.PI) / 180);
  r.render(c, cam); if (q.tela) { fx.drawImage(r.domElement, 0, 0); desenha(D.hud, q.tela, 0, 0, L, A); return folha.toDataURL("image/jpeg", 0.92); } return r.domElement.toDataURL("image/jpeg", 0.9);
};
window.pronto = true;
