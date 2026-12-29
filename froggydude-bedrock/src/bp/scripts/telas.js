// As telas: Configurações (abas IA, Gore e Idioma, como em Mods > Froggydude > Configurar do Java) e o aviso da primeira vez.
import { system } from "@minecraft/server";
import { ActionFormData, FormCancelationReason, MessageFormData } from "@minecraft/server-ui";
import { GORE, IA, IDIOMAS, diz, gore, ia, idioma, indiceGore, marcaAviso, mudaGore, mudaIA, mudaIdioma, texto, viuAviso } from "./ajustes.js";
import { tenta } from "./util.js";

const NL = { text: "\n\n" }, junta = (...r) => ({ rawtext: r });
/** Os desenhos de tools/icones.py; `sim` = o que está valendo (moldura verde e o visto). */
const icone = (nome, sim) => `textures/ui/froggydude/${nome}${sim ? "_sim" : ""}`;
/**
 * Um botão de duas linhas: o nome em negrito e o que ele faz. Sem código de cor: o botão é cinza-claro, vira verde no toque, e só a cor
 * que o próprio jogo dá aparece nos dois (LM 29/12: "Desligado" em §7 sumia no cinza). Quem dá a cor é o desenho do lado.
 */
const botao = (f, p, nome, baixo, desenho, sim) =>
  f.button(junta({ text: "§l" }, texto(p, nome), { text: "§r" }, ...(sim ? [{ text: " " }, texto(p, "settings.current")] : []), { text: "\n" }, texto(p, baixo)), icone(desenho, sim));
/** A IA é do mundo: só quem manda nele muda. */
export const manda = (p) => tenta(() => p.commandPermissionLevel >= 1, false) || tenta(() => p.playerPermissionLevel === 2, false);

/** Mostra e chama a ação do botão. O jogo recusa enquanto outra tela está aberta (o chat fechando, o mundo carregando): tenta de novo. */
function abre(p, form, acoes, fechou, vezes = 40) {
  form.show(p).then((r) => {
    if (r.cancelationReason === FormCancelationReason.UserBusy) {
      if (vezes > 0) system.runTimeout(() => tenta(() => p.isValid, false) && abre(p, form, acoes, fechou, vezes - 1), 10);
      return;
    }
    if (r.canceled) return fechou?.();
    acoes[r.selection]?.();
  }).catch(() => {}); // saiu do mundo com a tela aberta
}

export function configura(p) {
  const f = new ActionFormData().title(texto(p, "settings.title")).body(texto(p, "settings.about"));
  botao(f, p, "settings.ai", `ai.${ia().id}`, `ia_${ia().id}`);
  botao(f, p, "settings.gore", `gore.${gore(p).id}`, `gore_${gore(p).id}`);
  botao(f, p, "settings.tab.language", `lang.${idioma(p)}`, `lingua_${idioma(p)}`);
  f.button(texto(p, "settings.done"), icone("pronto"));
  abre(p, f, [() => telaIA(p), () => telaGore(p), () => telaIdioma(p)]);
}
/** O fim de cada aba: o Voltar e, embaixo dele, a explicação inteira do que está valendo (os botões ficam logo no alto da tela). */
function fim(p, f, acoes, ...explica) {
  f.button(texto(p, "settings.back"), icone("voltar"));
  acoes.push(() => configura(p));
  if (explica.length) f.label(junta(...explica));
  abre(p, f, acoes);
}
const sobre = (p, n, chave) => [{ text: n.cor }, texto(p, chave), { text: "§r: " }, texto(p, `${chave}.desc`)];

function telaIA(p) {
  const n = ia(), pode = manda(p), acoes = [], f = new ActionFormData().title(texto(p, "settings.ai"));
  if (!pode) return fim(p, f.body(junta(...sobre(p, n, `ai.${n.id}`), NL, texto(p, "settings.ai.owner"))), acoes);
  f.body(texto(p, "settings.ai.world"));
  for (const k of IA) {
    botao(f, p, `ai.${k.id}`, `ai.${k.id}.short`, `ia_${k.id}`, k === n);
    acoes.push(() => (mudaIA(k.id), telaIA(p)));
  }
  fim(p, f, acoes, ...sobre(p, n, `ai.${n.id}`));
}
/** Os cinco níveis em botões. O Extremo pergunta antes. */
function niveis(p, f, acoes, depois) {
  const i = indiceGore(p);
  GORE.forEach((g, k) => {
    botao(f, p, `gore.${g.id}`, `gore.${g.id}.short`, `gore_${g.id}`, k === i);
    acoes.push(() => {
      if (g.id !== "extreme" || k === i) return mudaGore(p, k), depois();
      const m = new MessageFormData().title(texto(p, "extreme.title")).body(junta(texto(p, "extreme.question"), NL, texto(p, "extreme.line")))
        .button1(texto(p, "extreme.no")).button2(texto(p, "extreme.yes"));
      abre(p, m, [depois, () => (mudaGore(p, k), depois())], depois);
    });
  });
}
function telaGore(p) {
  const g = gore(p), acoes = [], f = new ActionFormData().title(texto(p, "settings.gore")).body(texto(p, "settings.gore.mine"));
  niveis(p, f, acoes, () => telaGore(p));
  fim(p, f, acoes, ...sobre(p, g, `gore.${g.id}`));
}
function telaIdioma(p) {
  const l = idioma(p), acoes = [], f = new ActionFormData().title(texto(p, "settings.tab.language")).body(texto(p, "settings.language.mine"));
  for (const k of IDIOMAS) {
    botao(f, p, `lang.${k}`, `lang.${k}.short`, `lingua_${k}`, k === l);
    acoes.push(() => (mudaIdioma(p, k), telaIdioma(p)));
  }
  fim(p, f, acoes, texto(p, "settings.language.about"));
}

/** A primeira vez de cada um no mundo: o que o mod tem e quanto a pessoa quer ver. Fechou sem escolher: fica no padrão. */
export function aviso(p) {
  if (viuAviso(p)) return;
  const acoes = [], f = new ActionFormData().title(texto(p, "warning.title"));
  f.body(junta(texto(p, "warning.line1"), { text: "\n§e" }, texto(p, "warning.line2"))); // curto: os botões têm que caber na primeira olhada
  const pronto = () => {
    marcaAviso(p);
    diz(p, "warning.chosen", texto(p, `gore.${gore(p).id}`));
  };
  niveis(p, f, acoes, pronto);
  f.label(texto(p, "warning.line3"));
  abre(p, f, acoes, pronto, 120);
}
