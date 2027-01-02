// A raiva do céu: quem fica parado morre (e ele pousa e come); quem desvia na hora em que ele trava escapa, e tonto no chão ele apanha.
export async function CENA(c) {
  const { p, d, say, esp, f } = c, v = () => c.sapo.getComponent("health").currentValue, cmd = (x) => { p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude " + x); p.commandPermissionLevel = 0; };
  const acompanha = async (n, faz) => { let de = "-", t = 0, alto = 0, torto = 0, antes, r = ""; for (; t < n; t++) { let a, l; try { a = c.anim(); l = c.sapo.location; } catch { break; } alto = Math.max(alto, l.y - 121); if (a !== de) (r += ` ${t}:${a}@${f(l.y - 121)}`), (de = a); if (antes && a === "sky_rise") torto = Math.max(torto, Math.hypot(l.x - antes.x, l.y - antes.y, l.z - antes.z)); antes = l; if (await faz?.(t, a, l)) break; await esp(1); } return `${r} | fim ${t}, mais alto ${f(alto)}, maior passo subindo ${f(torto)}`; };
  c.volta(); await esp(5); c.nasce(10); await esp(5); cmd("ceu"); await esp(1);
  const v0 = v(); c.sapo.applyDamage(50, { cause: "entityAttack", damagingEntity: p }); say(`== subindo: vida ${v0}, bati 50 e ficou ${v()}`);
  let morreu = -1; say(`== parado:${await acompanha(560, (t, a) => { if (morreu < 0 && c.vida() <= 0) morreu = t; return morreu >= 0 && t > morreu + 60; })} | morreu no ${morreu}, pose ${c.anim()}`);
  await c.limpa(3); c.volta(); await esp(12); c.nasce(10); await esp(5); cmd("ceu"); await esp(1);
  let saiu = 0, tonto = 0, bati = ""; const lado = { x: 0.5, y: 121, z: 9.5 };
  say(`== desviando:${await acompanha(560, (t, a, l) => { if (a === "sky_dive" && !saiu && Math.hypot(l.x - p.location.x, l.y - 121, l.z - p.location.z) < 12) (saiu = t), p.teleport(lado); if (a === "tired" && !tonto) { tonto = t; } if (tonto && t === tonto + 10) { const x = v(); c.sapo.applyDamage(20, { cause: "entityAttack", damagingEntity: p }); bati = `${f(x)} -> ${f(v())}`; } return tonto && t > tonto + 95; })} | saí no ${saiu}, tonto no ${tonto}, apanhou ${bati}, vida dela ${f(c.vida())}`);
  const l = c.sapo.location; let buraco = 0; for (let x = -12; x <= 12; x++) for (let z = -12; z <= 12; z++) for (const y of [119, 120]) if (d.getBlock({ x: Math.floor(x), y, z: Math.floor(z) })?.isAir) buraco++;
  say(`== cratera: ${buraco} blocos; ele em ${f(l.x)},${f(l.y)},${f(l.z)}, pose ${c.anim()}`);
}
