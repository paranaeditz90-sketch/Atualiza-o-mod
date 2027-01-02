#!/bin/bash
# roda.sh <cena> [segundos]: o nosso pacote no servidor oficial do Bedrock (sem tela), com um jogador falso.
#   BDS=<pasta do bedrock_server> (baixar em minecraft.net/download/server/bedrock, a de Linux) e um mundo "teste" com a
#   experiência "gtst" (Beta APIs) ligada. O log vai pra /tmp/froggy-<cena>.log
set -e
AQUI=$(cd "$(dirname "$0")" && pwd); B=$AQUI/../../build; T=${2:-50}; : "${BDS:?diga onde está o servidor: BDS=...}"
# (o main.js que vai é o do teste; os outros scripts vão junto pra cena poder usar)
D=$BDS/development_behavior_packs; mkdir -p "$D/froggy" "$D/teste/scripts"; cp -r "$B/bp/." "$D/froggy/"; cp "$AQUI/manifest.json" "$D/teste/"
rm -f "$D/teste/scripts/"*.js; cp "$B/bp/scripts/"*.js "$D/teste/scripts/"; cp "$AQUI/main.js" "$D/teste/scripts/"; cp "$AQUI/cenas/$1.js" "$D/teste/scripts/cena.js"
# VIRGEM=1: como num mundo que nunca teve ele (a entrada só acontece uma vez por mundo)
[ -z "$VIRGEM" ] || sed -i "s/\"froggydude:\(qual\|entrada\)\"/\"froggydude:\1$RANDOM\"/" "$D/froggy/scripts/"*.js
# TROCA=<sed>: muda uma conta nos scripts desta rodada, pra não esperar a sorte ou o relógio (as cenas que precisam dizem qual)
[ -z "$TROCA" ] || sed -i "$TROCA" "$D/froggy/scripts/"*.js
python3 - "$B/bp/manifest.json" "$AQUI/manifest.json" > "$BDS/worlds/teste/world_behavior_packs.json" <<'P'
import json,sys
print(json.dumps([{'pack_id':h['uuid'],'version':h['version']} for h in (json.load(open(a))['header'] for a in sys.argv[1:])]))
P
cd "$BDS"; (sleep "$T"; echo stop; sleep 3) | LD_LIBRARY_PATH=. timeout $((T + 12)) ./bedrock_server > "/tmp/froggy-${NOME:-$1}.log" 2>&1 || true
grep "\[T\]\|FroggyDude\]\|ERROR" "/tmp/froggy-${NOME:-$1}.log" | sed 's/^\[[0-9-]* [0-9:]* //; s/WARN\] \[Scripting\] //; s/minecraft://' \
  | awk '/==|DANO|MORREU|ERROR|Froggy|teclas|vida do|porco| em -?[0-9]/{print;next}{k=$3; if(k!=u||n++%5==0)print; u=k}'
