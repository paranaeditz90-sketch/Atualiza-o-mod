// O mundo fecha no meio da marreta (a segunda metade é a cena salva2, no mesmo servidor).
export async function CENA(c) { await c.limpa(); const r = await c.derrubado(); await c.esp(6); c.say(`== fechando com ele em ${r} / ${c.anim()} preso ${c.preso()}`); }
