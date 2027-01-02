// Os olhos, tick a tick: quanto leva pra ele reparar, de frente e de costas, de dia e de noite, em pé e agachada, a cada distância.
export async function CENA(c) {
  const { d, p, esp, say } = c; d.runCommand("effect @e[type=froggydude:froggydude] slowness 9999 9");
  for (const [nome, hora] of [["dia", "noon"], ["noite", "midnight"]]) {
    d.runCommand("time set " + hora); await esp(40); // (a luz do céu muda com a hora)
    for (const costas of [false, true]) for (const agacha of [false, true]) {
      const r = [];
      for (const x of [5, 10, 20, 35, 55, 75]) {
        for (const e of d.getEntities({ type: "froggydude:froggydude" })) e.remove(); p.isSneaking = agacha; p.teleport({ x: -60 + x, y: 121, z: -30.5 }); await esp(4);
        const s = (c.nasce(-60, -30.5), c.sapo); s.setRotation({ x: 0, y: costas ? 90 : -90 }); let t = 0;
        for (; t < 70 && !p.hasTag("froggydude_alvo"); t++) { await esp(1); const l = s.location; if (Math.hypot(l.x + 60, l.z + 30.5) > 0.3) break; s.setRotation({ x: 0, y: costas ? 90 : -90 }); }
        r.push(`${x}:${p.hasTag("froggydude_alvo") ? t : c.anim() === "run" ? "cheiro" : "não"}`);
      }
      say(`== ${nome}, ${costas ? "de costas" : "de frente"}, ${agacha ? "agachada" : "em pé"}: ${r.join("  ")}`);
    }
  }
  p.isSneaking = false; d.runCommand("time set day");
}
