// O que dá pra escolher: violência gráfica e idioma são de cada jogador, a IA é do mundo (config/GoreLevel, config/AiLevel e a tela
// FroggySettingsScreen do Java). Fica guardado no mundo.
import { world } from "@minecraft/server";
import { tenta } from "./util.js";

// ---------------------------------------------------------------- violência gráfica

/** quanto = multiplicador do sangue; poca = deixa poça; jorra = jato contínuo; corta = braço, cabeça e corpo se separam */
export const GORE = [
  { id: "off", quanto: 0, cor: "§7" },
  { id: "light", quanto: 0.35, corta: true, cor: "§e" },
  { id: "medium", quanto: 0.7, poca: true, corta: true, cor: "§6" },
  { id: "heavy", quanto: 1, poca: true, corta: true, cor: "§c" },
  { id: "extreme", quanto: 1.8, poca: true, jorra: true, corta: true, cor: "§4" },
];
const PADRAO = 3;
const P_GORE = "froggydude:gore", P_IA = "froggydude:ia", P_LINGUA = "froggydude:idioma", P_AVISO = "froggydude:aviso";
const lembra = new Map(); // id do jogador -> nível (ler a propriedade a cada gota pesa)

export const indiceGore = (p) => {
  let i = lembra.get(p.id);
  if (i === undefined) lembra.set(p.id, (i = tenta(() => p.getDynamicProperty(P_GORE)) ?? PADRAO));
  return GORE[i] ? i : PADRAO;
};
export const gore = (p) => GORE[indiceGore(p)];
export function mudaGore(p, i) {
  tenta(() => p.setDynamicProperty(P_GORE, i));
  lembra.set(p.id, i);
  aplica(p);
}
export const esquece = (id) => lembra.delete(id);

/** As entidades que mostram corpo despedaçado: quem desligou o gore recebe só pra ele o aviso de não desenhar. */
const cenas = new Set();
function veAssim(p, e) {
  tenta(() => (gore(p).corta ? p.clearPropertyOverridesForEntity(e) : p.setPropertyOverrideForEntity(e, "froggydude:gore", 0)));
}
export function mostra(e) {
  cenas.add(e);
  for (const p of world.getAllPlayers()) if (!gore(p).corta) veAssim(p, e);
}
export const some = (e) => cenas.delete(e);
export function aplica(p) {
  for (const e of cenas) tenta(() => e.isValid, false) ? veAssim(p, e) : cenas.delete(e);
}

// ---------------------------------------------------------------- inteligência

/**
 * Os números são os do AiLevel do Java. ve = alcance de visão, faro e rastro; reage = tempo entre ataques (menor = mais rápido);
 * preve = quanto ele mira onde a pessoa VAI estar; corta = corta caminho de quem foge; arromba = quebra porta; truques = corta caminho
 * até de quem vai pulando e vem em ziguezague quando miram nele; corre e dano = multiplicadores.
 */
export const IA = [
  { id: "min", ve: 0.55, reage: 1.7, preve: 0, corta: false, arromba: false, truques: false, corre: 0.85, dano: 0.75, cor: "§7" },
  { id: "medio", ve: 0.8, reage: 1.3, preve: 0.5, corta: true, arromba: true, truques: false, corre: 0.93, dano: 0.88, cor: "§f" },
  { id: "alto", ve: 1, reage: 1, preve: 1, corta: true, arromba: true, truques: false, corre: 1, dano: 1, cor: "§a" },
  { id: "extra", ve: 1.25, reage: 0.8, preve: 1.15, corta: true, arromba: true, truques: true, corre: 1.05, dano: 1.1, cor: "§2" },
  { id: "max", ve: 1.5, reage: 0.62, preve: 1.3, corta: true, arromba: true, truques: true, corre: 1.1, dano: 1.2, cor: "§2§l" },
  { id: "real", ve: 1.5, reage: 0.62, preve: 1.3, corta: true, arromba: true, truques: true, corre: 1.1, dano: 1.2, real: true, cor: "§4§l" },
];
let atual;
export const ia = () => (atual ??= IA.find((n) => n.id === tenta(() => world.getDynamicProperty(P_IA))) ?? IA[2]);
export function mudaIA(id) {
  atual = IA.find((n) => n.id === id) ?? IA[2];
  world.setDynamicProperty(P_IA, atual.id);
}
/** Ticks escalados pela reação (nunca menos de 1). */
export const ticks = (n) => Math.max(1, Math.round(n * ia().reage));

// ---------------------------------------------------------------- idioma

/** auto = o do Minecraft de cada um; pt e en valem só pros textos do mod. Os três jogos de texto vão em todo .lang (tools/build.py). */
export const IDIOMAS = ["auto", "pt", "en"];
export const idioma = (p) => {
  const l = tenta(() => p.getDynamicProperty(P_LINGUA));
  return IDIOMAS.includes(l) ? l : "auto";
};
export const mudaIdioma = (p, l) => tenta(() => p.setDynamicProperty(P_LINGUA, l));
/** Um texto do mod no idioma que ele escolheu. */
export function texto(p, chave, ...com) {
  const l = idioma(p), v = com.map((x) => (typeof x === "object" ? x : { text: String(x) }));
  return { translate: `froggydude.${l === "auto" ? "" : l + "."}${chave}`, ...(v.length ? { with: { rawtext: v } } : {}) };
}
export const diz = (p, chave, ...com) => tenta(() => p.sendMessage({ rawtext: [texto(p, chave, ...com)] }));
export const dizCor = (p, cor, chave, ...com) => tenta(() => p.sendMessage({ rawtext: [{ text: cor }, texto(p, chave, ...com)] }));

// ---------------------------------------------------------------- o aviso da primeira vez
export const viuAviso = (p) => !!tenta(() => p.getDynamicProperty(P_AVISO));
export const marcaAviso = (p) => tenta(() => p.setDynamicProperty(P_AVISO, true));
