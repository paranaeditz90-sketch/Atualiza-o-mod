// As telas: Configurações (abas IA, Gore e Idioma, como em Mods > Froggydude > Configurar do Java) e o aviso da primeira vez.
import { system } from "@minecraft/server";
import { ActionFormData, FormCancelationReason, MessageFormData } from "@minecraft/server-ui";
import { GORE, IA, IDIOMAS, diz, gore, ia, idioma, indiceGore, marcaAviso, mudaGore, mudaIA, mudaIdioma, texto, viuAviso } from "./ajustes.js";
import { tenta } from "./util.js";

const NL = { text: "\n\n" }, junta = (...r) => ({ rawtext: r });
const BANDEIRA = { auto: "textures/ui/froggydude_mundo", pt: "textures/ui/froggydude_br", en: "textures/ui/froggydude_us" };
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
const marca = (agora) => ({ text: agora ? " §r§l<" : "" });

export function configura(p) {
  const linha = (oque, valor, cor = "§f") => [texto(p, oque), { text: ": " + cor }, texto(p, valor), { text: "§r\n" }];
  const f = new ActionFormData().title(texto(p, "settings.title"))
    .body(junta(...linha("settings.ai", `ai.${ia().id}`, ia().cor), ...linha("settings.gore", `gore.${gore(p).id}`, gore(p).cor), ...linha("settings.tab.language", `lang.${idioma(p)}`)))
    .button(texto(p, "settings.tab.ai"), "textures/items/ender_eye").button(texto(p, "settings.tab.gore"), "textures/items/redstone_dust")
    .button(texto(p, "settings.tab.language"), BANDEIRA[idioma(p)]).button(texto(p, "settings.done"));
  abre(p, f, [() => telaIA(p), () => telaGore(p), () => telaIdioma(p)]);
}
function telaIA(p) {
  const n = ia(), pode = manda(p), f = new ActionFormData().title(texto(p, "settings.ai"));
  f.body(junta({ text: n.cor }, texto(p, `ai.${n.id}`), { text: "§r\n" }, texto(p, `ai.${n.id}.desc`), NL, texto(p, pode ? "settings.ai.world" : "settings.ai.owner")));
  const acoes = [];
  if (pode) for (const k of IA) {
    f.button(junta({ text: k.cor }, texto(p, `ai.${k.id}`), marca(k === n)));
    acoes.push(() => (mudaIA(k.id), telaIA(p)));
  }
  f.button(texto(p, "settings.back"));
  acoes.push(() => configura(p));
  abre(p, f, acoes);
}
/** Os cinco níveis em botões. O Extremo pergunta antes. */
function niveis(p, f, acoes, depois) {
  const i = indiceGore(p);
  GORE.forEach((g, k) => {
    f.button(junta({ text: g.cor + "§l" }, texto(p, `gore.${g.id}`), marca(k === i)));
    acoes.push(() => {
      if (g.id !== "extreme" || k === i) return mudaGore(p, k), depois();
      const m = new MessageFormData().title(texto(p, "extreme.title")).body(junta(texto(p, "extreme.question"), NL, texto(p, "extreme.line1"), NL, texto(p, "extreme.line2")))
        .button1(texto(p, "extreme.no")).button2(texto(p, "extreme.yes"));
      abre(p, m, [depois, () => (mudaGore(p, k), depois())], depois);
    });
  });
}
function telaGore(p) {
  const g = gore(p), acoes = [], f = new ActionFormData().title(texto(p, "settings.gore"));
  f.body(junta({ text: "§c" }, texto(p, "settings.caution"), { text: "§r\n\n" + g.cor }, texto(p, `gore.${g.id}`), { text: "§r\n" }, texto(p, `gore.${g.id}.desc`), NL, texto(p, "settings.gore.mine")));
  niveis(p, f, acoes, () => telaGore(p));
  f.button(texto(p, "settings.back"));
  acoes.push(() => configura(p));
  abre(p, f, acoes);
}
function telaIdioma(p) {
  const l = idioma(p), f = new ActionFormData().title(texto(p, "settings.tab.language")).body(texto(p, "settings.language.about"));
  for (const k of IDIOMAS) f.button(junta(texto(p, `lang.${k}`), marca(k === l)), BANDEIRA[k]);
  f.button(texto(p, "settings.back"));
  abre(p, f, [...IDIOMAS.map((k) => () => (mudaIdioma(p, k), telaIdioma(p))), () => configura(p)]);
}

/** A primeira vez de cada um no mundo: o que o mod tem e quanto a pessoa quer ver. Fechou sem escolher: fica no padrão. */
export function aviso(p) {
  if (viuAviso(p)) return;
  const acoes = [], f = new ActionFormData().title(texto(p, "warning.title"));
  f.body(junta(texto(p, "warning.line1"), NL, texto(p, "warning.line2"), NL, texto(p, "warning.line3")));
  const pronto = () => {
    marcaAviso(p);
    diz(p, "warning.chosen", texto(p, `gore.${gore(p).id}`));
  };
  niveis(p, f, acoes, pronto);
  abre(p, f, acoes, pronto, 120);
}
