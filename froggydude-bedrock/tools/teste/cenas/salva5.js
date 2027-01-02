// O mundo fecha com ele subindo pro céu (depois rodar a salva6 no mesmo servidor: ele tem que ter caído, com peso e pose normal).
export async function CENA(c) {
  const { p, say, esp, f } = c; c.volta(); await esp(5); c.nasce(8); await esp(5); p.commandPermissionLevel = 2; p.runCommand("froggydude:froggydude ceu"); await esp(200);
  say(`== fechando com ele a ${f(c.sapo.location.y - 121)} de altura, pose ${c.anim()}`); await esp(4000);
}
