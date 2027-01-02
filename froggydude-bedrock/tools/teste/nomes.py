#!/usr/bin/env python3
"""Tudo que o cérebro pede pelo nome existe no pacote? (um som, fala, pose ou texto com nome errado não dá erro no jogo: some calado)
E o contrário: o que está no pacote e o cérebro nunca usa."""
import json
import re
import sys
from pathlib import Path

R = Path(__file__).resolve().parents[2]
fonte = {p.name: p.read_text(encoding='utf-8') for p in (R / 'src/bp/scripts').glob('*.js')}
js = '\n'.join(fonte.values())
g = (R / 'build/bp/scripts/gerado.js').read_text(encoding='utf-8')
le = lambda n: json.loads(re.search(rf'export const {n} = (.*);', g)[1])  # noqa: E731
ANIM, FALAS, SONS, MISTO = le('ANIM'), le('FALAS'), le('SONS'), le('MISTO')
do_jogo = set(re.findall(r'"(froggydude\.[a-z_]+)": \[\[', fonte['som.js']))
pede = set(re.findall(r'"(froggydude\.[a-z_0-9]+)"', js))
textos = {l: dict(x.split('=', 1) for x in (R / f'src/textos/{l}.lang').read_text(encoding='utf-8').splitlines() if '=' in x) for l in ('pt_BR', 'en_US')}
chaves = set(re.findall(r'translate: "([^"]+)"', js)) | set(re.findall(r'diz\([^,]+, (?:s \? )?"([^"]+)"(?: : "([^"]+)")?', js) and [k for t in re.findall(r'diz\([^,]+, (?:s \? )?"([^"]+)"(?: : "([^"]+)")?', js) for k in t if k])
chaves = {k if k.startswith('froggydude.') else 'froggydude.' + k for k in chaves if not k.endswith('.')}  # (ajustes.js põe o prefixo e o idioma)
sons = {n for n in pede if n not in chaves and n not in textos['en_US']}
ruim = []
for n in sorted(sons - set(SONS) - set(MISTO) - do_jogo):
    ruim.append(f'som que não existe: {n}')
poses = set(re.findall(r'pose\([^)]*?"([a-z_0-9]+)"', js)) | set(re.findall(r': "([a-z_0-9]+)"', re.search(r'const POSE = \{(.*?)\};', js, re.S)[1]))
poses |= {x for a in re.findall(r'this\.pose\(([^;]*)\);', js) for x in re.findall(r'"([a-z_0-9]+)"', a)}
ruim += [f'pose que não existe: {n}' for n in sorted(poses - set(ANIM))]
falas = {x for a in re.findall(r'\.fala\(([^;|]*)', js) for x in re.findall(r'"([A-Z_0-9]+)"', a)}
ruim += [f'fala que não existe: {n}' for n in sorted(falas - set(FALAS))]
for l in textos:
    ruim += [f'texto que falta em {l}: {k}' for k in sorted(chaves - set(textos[l]))]
ruim += [f'texto só numa língua: {k}' for k in sorted(set(textos['pt_BR']) ^ set(textos['en_US']))]
part = set(re.findall(r'spawnParticle\("([^"]+)"', js)); tem = {json.loads(p.read_text())['particle_effect']['description']['identifier'] for p in (R / 'src/rp/particles').glob('*.json')}
ruim += [f'partícula que não existe: {n}' for n in sorted(part - tem) if not n.startswith('minecraft:')]
anims = {n for n in re.findall(r'playAnimation\("([^"]+)"', js) if not n.endswith('.')} | {'animation.froggydude.' + n for a in re.findall(r'\bposa\(([^;]*)\);', js) for n in re.findall(r'"(vitima_[a-z_]+)"', a)} | {f'animation.froggydude.{n}' for n in re.findall(r'"((?:vitima|sem)_[a-z_]+)"', js)}; A = set(json.loads((R / 'build/rp/animations/froggydude.animation.json').read_text())['animations'])
ruim += [f'animação de jogador que não existe: {n}' for n in sorted(anims - A)]
# (LM 29/12) o relógio da condição de parada é o da visão de quem joga, não o da pose: o corpo levantou no meio da decapitação
ruim += [f'pose que para pelo relógio errado: {n}' for n in re.findall(r'stopExpression: "([^"]*(?:anim_time|state_time)[^"]*)"', js)]
props = set(re.findall(r'etProperty\("([^"]+)"', js)); E = json.loads((R / 'src/bp/entities/froggydude.json').read_text())['minecraft:entity']
ruim += [f'propriedade que não existe: {n}' for n in sorted(props - {'froggydude:'} - {n for f in (R / 'build/bp/entities').glob('*.json') for n in json.loads(f.read_text())['minecraft:entity']['description'].get('properties', {})})]  # (o pedaço e a corda do renascer saem do build)
print('\n'.join(ruim) or 'nomes: tudo que ele pede existe')
print('poses nunca usadas:', ', '.join(sorted(n for n in ANIM if f'"{n}"' not in js)))
print('falas nunca usadas:', ', '.join(sorted(n for n in FALAS if f'"{n}"' not in js and f'FALAS.{n}' not in js)))
print('sons nunca pedidos:', ', '.join(sorted(n for n in SONS if not n.startswith('froggydude.voice.') and n not in sons and not n.endswith('.voz'))))
sys.exit(bool(ruim))
