// Porta de madeira, de ferro, portão de cerca e alçapão: ele abre ou arromba? E a armadilha de porta solta.
export async function CENA(c) {
  await c.limpa(); const y = 121, B = (x, yy, z) => c.d.getBlock({ x, y: yy, z });
  c.d.runCommand(`fill -8 ${y + 3} -4 12 ${y + 3} 4 stone`); // teto: sem pulo do céu e sem escalar por cima
  c.d.runCommand(`fill 4 ${y} -4 4 ${y + 2} 4 stone`); c.d.runCommand(`fill -3 ${y} -4 -3 ${y + 2} 4 stone`); c.d.runCommand(`fill -3 ${y} -4 12 ${y + 2} -4 stone`); c.d.runCommand(`fill -3 ${y} 4 12 ${y + 2} 4 stone`);
  for (const [n, id] of [["madeira", "wooden_door"], ["ferro", "iron_door"], ["portão", "fence_gate"], ["cobre", "copper_door"]]) {
    c.d.runCommand(`fill 4 ${y} 0 4 ${y + 1} 0 air`);
    // a porta tem que tapar o vão: vira até um raio que atravessa a passagem bater nela
    let tapa = "";
    for (const lado of ["east", "south", "west", "north"]) {
      if (id === "fence_gate") { c.d.runCommand(`setblock 4 ${y} 0 ${id} ["minecraft:cardinal_direction"="${lado}"]`); c.d.runCommand(`setblock 4 ${y + 1} 0 glass`); }
      else for (const u of [0, 1]) c.d.runCommand(`setblock 4 ${y + u} 0 ${id} ["minecraft:cardinal_direction"="${lado}","upper_block_bit"=${!!u}]`);
      await c.esp(2); const bate = [0.25, 0.5, 0.75].every((z) => c.d.getBlockFromRay({ x: 6, y: y + 0.6, z }, { x: -1, y: 0, z: 0 }, { maxDistance: 3, includePassableBlocks: false })?.block.x === 4);
      if (bate) { tapa = lado; break; }
    }
    if (id === "fence_gate") c.d.runCommand(`setblock 4 ${y + 1} 0 air`);
    if (!tapa) c.say(`== ${n}: NENHUM lado tapa o vão`);
    await c.esp(3); const antes = B(4, y, 0).typeId; c.volta(); await c.esp(2); c.nasce(9.5); let passou = -1;
    for (let i = 0; i < 100; i++) { await c.esp(1); if (c.sapo.location.x < 3.4) { passou = i; break; } if (["smash", "pin_hold"].includes(c.anim())) break; }
    const b = B(4, y, 0); c.say(`== ${n} (virada ${tapa}): havia ${antes.replace("minecraft:", "")}, agora ${b.typeId.replace("minecraft:", "")} aberta ${b.permutation.getState("open_bit")}, passou ${passou < 0 ? "NÃO, em x " + c.sapo.location.x.toFixed(1) : "em " + passou + " ticks"} pose ${c.anim()}`); await c.limpa(3);
  }
  c.d.runCommand(`fill -8 ${y} -4 12 ${y + 3} 4 air`);
}
