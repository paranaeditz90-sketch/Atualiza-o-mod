// Fecha o mundo no meio do renascer (a salva4 abre o mesmo mundo e confere).
export async function CENA(c) {
  c.p.setGameMode("Creative"); await c.novo(); c.d.runCommand("froggydude:froggydude renascer"); await c.esp(60);
  c.say(`== fechando no meio: pose ${c.anim()} entidades ${c.restos()} pecas ${c.sapo.getProperty("froggydude:pecas")}`); c.d.runCommand("save-all"); await c.esp(400);
}
