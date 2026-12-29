// O sapo velho, salvo num pedaço longe do mapa, apaga o de agora quando esse pedaço carrega? (no Java quem some é o velho)
export async function CENA(c) {
  const T = "froggydude:froggydude"; c.p.setGameMode("Creative");
  await c.limpa(3); c.d.runCommand("tickingarea add circle 1000 100 0 2 longe true"); await c.esp(40);
  c.d.runCommand("fill 995 120 -4 1005 120 4 stone"); const v = c.d.spawnEntity(T, { x: 1000, y: 121, z: 0 }); const idv = v.id; await c.esp(10); c.d.runCommand("tickingarea remove longe"); await c.esp(60);
  c.nasce(5.5); const idn = c.sapo.id; await c.esp(10); c.d.runCommand("tickingarea add circle 1000 100 0 2 longe true"); await c.esp(60);
  const l = c.d.getEntities({ type: T }).map((e) => (e.id === idv ? "VELHO" : e.id === idn ? "novo" : "?")); c.say(`== 2 descarregou ${!v.isValid || v.id !== idv}; sobrou: ${l.join() || "nenhum"}`); c.d.runCommand("tickingarea remove longe");
}
