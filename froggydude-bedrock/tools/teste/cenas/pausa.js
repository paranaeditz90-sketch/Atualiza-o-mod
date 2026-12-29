// Depois de cada golpe, quantos ticks ele leva pra voltar a correr atrás de quem está fugindo (no Java ele emenda).
export async function CENA(c) {
  for (let i = 0; i < 40; i++) { for (const e of c.d.getEntities({ type: "froggydude:froggydude" })) e.remove(); await c.esp(1); }
  for (let n = 0; n < 5; n++) {
    c.volta(); await c.esp(4); c.nasce(2.6); await c.esp(2); c.d.runCommand("froggydude:golpe bite");
    for (let i = 0; i < 60 && c.anim() !== "bite"; i++) await c.esp(1);
    c.p.move(-1, 0, 1); while (c.anim() === "bite") await c.esp(1);
    let l = "", foi = -1; for (let i = 0; i < 16; i++) { const v = c.sapo.getVelocity(), h = Math.hypot(v.x, v.z); if (foi < 0 && h > 0.1) foi = i; l += ` ${c.anim().slice(0, 2)}${h.toFixed(2)}`; await c.esp(1); }
    c.p.stopMoving(); c.say(`== correu em ${foi} ticks |${l}`);
  }
}
