// As vontades dele (brain/Drives do Java), de 0 a 1: a fome sobe com o tempo, a raiva sobe apanhando e quando a presa escapa, o tédio sobe
// à toa. A raiva cheia dispara a raiva 2 (raiva2.js); o resto entra na conta de quem for usar.
import { cl, tenta } from "./util.js";

const FOME = 1 / 240, CORRENDO = 0.5 / 240, ESFRIA = 1 / 300, TEDIO = 1 / 150, OCUPADO = 1 / 40, GUARDA = 20;
const um = (v) => cl(v, 0, 1);
export const VONTADES = { fome: "fome", hunger: "fome", raiva: "raiva", anger: "raiva", tedio: "tedio", boredom: "tedio" };

export class Vontades {
  constructor(e) {
    this.e = e;
    const g = tenta(() => JSON.parse(e.getDynamicProperty("vontades")), null);
    [this.fome, this.raiva, this.tedio] = Array.isArray(g) ? g : [0.4, 0.1, 0.2];
  }
  /** A cada segundo. */
  segundo(correndo, ocupado, n) {
    this.fome = um(this.fome + FOME + (correndo ? CORRENDO : 0));
    this.raiva = um(this.raiva - ESFRIA);
    this.tedio = um(this.tedio + (ocupado ? -OCUPADO : TEDIO));
    if (n % GUARDA === 0) tenta(() => this.e.setDynamicProperty("vontades", JSON.stringify([this.fome, this.raiva, this.tedio].map((v) => +v.toFixed(3)))));
  }
  comeu(q) {
    this.fome = um(this.fome - q);
    this.tedio = um(this.tedio - 0.2);
  }
  /** `parte` = quanto da vida saiu neste golpe (0 a 1). */
  apanhou(parte) {
    this.raiva = um(this.raiva + cl(parte * 4, 0.02, 0.3));
    this.tedio = um(this.tedio - 0.3);
  }
  escapou() {
    this.raiva = um(this.raiva + 0.25);
  }
  /** O rastro acabou e ele não achou ninguém. */
  perdeuRastro() {
    this.raiva = um(this.raiva + 0.08);
  }
  matou() {
    this.raiva = um(this.raiva - 0.5);
    this.comeu(0.7);
    this.tedio = 0;
  }
  acalma(ate) {
    this.raiva = Math.min(this.raiva, ate);
  }
}
