// Debaixo de árvore: o que o jogo responde sobre o céu, e se ele pula mesmo assim.
export async function CENA(c) {
  const b = (x, y, z, id) => c.d.getBlock({ x, y, z }).setType(id), y = 121;
  const pergunta = (n, x, z) => { const t = c.d.getTopmostBlock({ x, z }), luz = c.d.getSkyLightLevel({ x, y: y + 1, z }), r = c.d.getBlockFromRay({ x: x + 0.5, y: y + 0.1, z: z + 0.5 }, { x: 0, y: 1, z: 0 }, { includePassableBlocks: false, maxDistance: 200 }); c.say(`== ${n}: topo ${t?.typeId} y ${t?.y} luz ${luz} raio ${r?.block.typeId} y ${r?.block.y}`); };
  c.volta(); for (let i = 0; i < 60 && ![20, 32].every((x) => c.d.getBlock({ x, y, z: 0 })); i++) await c.esp(5); // o mundo carregar
  for (const [i, f] of ["birch_leaves", "oak_leaves", "glass", "stone", "oak_slab"].entries()) { b(20 + i * 3, y + 4, 0, f); await c.esp(3); pergunta(f, 20 + i * 3, 0); }
  pergunta("nada", 20, 5);
  for (let i = 0; i < 5; i++) b(20 + i * 3, y + 4, 0, "air");
  // ele debaixo da árvore, ela no aberto; ela debaixo e ele no aberto; os dois no aberto (o controle: aí ele tem que pular)
  const copa = (de, ate, id) => c.d.runCommand(`fill ${de} ${y + 4} -6 ${ate} ${y + 5} 6 ${id}`);
  for (const [n, onde] of [["ele embaixo da folha", [5, 24]], ["ela embaixo da folha", [-3, 3]], ["os dois no aberto", null]]) {
    c.volta(); if (onde) copa(...onde, "birch_leaves"); await c.esp(20); c.nasce(14.5); await c.esp(2); c.d.runCommand("froggydude:golpe sky_drop");
    let pulou = null, alto = 0; for (let i = 0; i < 60; i++) { await c.esp(1); const l = c.sapo.location; if (pulou === null && c.anim() === "sky_drop") pulou = l.x; alto = Math.max(alto, l.y - y); }
    c.say(`== ${n} (copa em x ${onde ?? "nenhuma"}): pulo do céu ${pulou === null ? "não" : "SIM, em x " + pulou.toFixed(1)}, subiu ${alto.toFixed(1)}`); if (onde) copa(...onde, "air");
  }
}
