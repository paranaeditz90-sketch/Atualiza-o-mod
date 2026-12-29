#!/bin/bash
# leitor.sh: o servidor oficial lê as nossas animações (com o mesmo leitor do jogo) e diz o que recusa; depois passa por todas
# as poses e confere se o controlador troca. Nasceu do 0.1.0: um "bones" vazio fez o jogo recusar o arquivo inteiro e o sapo
# andava duro no celular.   BDS=<pasta do bedrock_server> bash tools/teste/leitor.sh
set -e
AQUI=$(cd "$(dirname "$0")" && pwd); B=$AQUI/../../build; : "${BDS:?diga onde está o servidor: BDS=...}"; N=leitor_$(date +%s)
P=$BDS/development_behavior_packs/$N; mkdir -p "$P/scripts" "$BDS/worlds/$N"; cp -r "$B/bp/entities" "$B/rp/animations" "$B/rp/animation_controllers" "$P/"; cp "$BDS/server.properties" "/tmp/$N.properties"
python3 - "$P" "$B" "$BDS/worlds/$N/world_behavior_packs.json" <<'P'
import json,sys,uuid
P,B,W=sys.argv[1:]; le=lambda p:json.load(open(p)); grava=lambda p,d:json.dump(d,open(p,'w'))
e=le(P+'/entities/froggydude.json'); d=e['minecraft:entity']['description']; c=le(B+'/rp/entity/froggydude.entity.json')['minecraft:client_entity']['description']
d['animations']=c['animations']; d['animations']['conta']='controller.animation.froggydude.conta'; d['scripts']={'animate':c['scripts']['animate']+['conta']}; grava(P+'/entities/froggydude.json',e)
f=P+'/animation_controllers/froggydude.animation_controllers.json'; a=le(f)
for n,s in a['animation_controllers']['controller.animation.froggydude.corpo']['states'].items(): s['on_entry']=[f'/tag @s add pose_{n}']
# as contas da fita (pre_animation só roda no celular): aqui o motor do jogo executa elas e confere o resultado
import math
sys.path.insert(0,B+'/../tools'); import fita
def java(t,longe=5.0,sobe=4.0,base=0.0):
    # TongueCapture.capturePath + CaptureRender.draw, feitos de novo aqui (não usam o texto das contas)
    if t<=20: k=1-(1-(t-6)/14)**2.2; df,dy=longe+(2.4-longe)*k,base+sobe*k
    elif t<=58: s=math.sin((t-20)*math.pi*2/26); df,dy=2.4+0.05*s,base+sobe+0.1*s
    else: k=min(1,(t-58)/8)**2; df,dy=2.4-1.5*k,base+sobe+(0.4-base-sobe)*k
    ang=max(-35,min(50,math.degrees(math.atan2(dy+1.17-1.7,max(0.3,df))))); c,n=math.cos(math.radians(ang)),math.sin(math.radians(ang))
    mf,my=fita.PESCOCO[0]+(c*4-n*2)/fita.PX,fita.PESCOCO[1]+(n*4+c*2)/fita.PX; (ef,ey,el),(uf,uy,ul)=fita.ponta(); d=math.sqrt((df+ef-mf)**2+(dy+ey-my)**2+el*el)
    return {'df':df,'dy':dy,'mf':mf,'my':my,'d':d,'pf':mf+0.3*d,'py':my+0.036*d,'qf':df+ef+0.35*uf*d,'qy':dy+ey+0.35*uy*d}
T=[10,30,62]; E={'espera':{'transitions':[{'t0':"q.property('froggydude:fita')>0"}]},'errado':{'on_entry':['/tag @s add conta_errada']},'certo':{'on_entry':['/tag @s add conta_certa']}}
for n,t in enumerate(T):
    ok='&&'.join(f'math.abs(v.{k}-({v:.4f}))<0.01' for k,v in java(t).items())
    E[f't{n}']={'on_entry':[f'v.t={t};']+c['scripts']['pre_animation'][1:],'transitions':[{f't{n+1}' if n+1<len(T) else 'certo':ok},{'errado':'q.anim_time>=0'}]}
a['animation_controllers']['controller.animation.froggydude.conta']={'initial_state':'espera','states':E}
# o mesmo pros pedaços e pra língua do renascer: valores sorteados, o motor do jogo faz a conta e compara com a feita aqui à parte
import random, golpe_final as gf
random.seed(7); casos={'pedaco':[],'corda':[]}
def rope(e,th,sp,g,fr,wv,lf,N=24,R=0.34*1.05):
    # ReviveScene.rope + cut, com a corda em pontinhos (como no Java)
    pts=[e,(R*math.cos(th),e[1],R*math.sin(th))]; n=400
    pts+=[(R*math.cos(th+sp*i/n),e[1],R*math.sin(th+sp*i/n)) for i in range(1,n+1)] if sp else []
    pts.append(g); cum=[0]
    for p,q in zip(pts,pts[1:]): cum.append(cum[-1]+math.dist(p,q))
    L=cum[-1]*fr; r=[]
    for k in range(N+1):
        s=L*k/N; j=0
        while j<len(pts)-2 and cum[j+1]<s: j+=1
        f=min(1,max(0,(s-cum[j])/max(1e-9,cum[j+1]-cum[j]))); p,q=pts[j],pts[j+1]; x,y,z=(u+(w-u)*f for u,w in zip(p,q))
        dx,dz=q[0]-p[0],q[2]-p[2]; dl=math.hypot(dx,dz) or 1; v=k/N; w=wv*math.sin(v*math.pi*3-L*9)*v
        r.append((x-dz/dl*w,y+lf*math.sin(math.pi*v),z+dx/dl*w))
    return r
for i in range(3):
    q=[random.gauss(0,1) for _ in range(4)]; n=math.sqrt(sum(v*v for v in q)); x,y,z,w=(v/n for v in q); pos=[random.uniform(-3,3) for _ in range(3)]
    m=[[1-2*(y*y+z*z),2*(x*y-w*z),2*(x*z+w*y),0],[2*(x*y+w*z),1-2*(x*x+z*z),2*(y*z-w*x),0],[2*(x*z-w*y),2*(y*z+w*x),1-2*(x*x+y*y),0],[0,0,0,1]]
    b=math.degrees(math.asin(-m[2][0])); certo,_,_=gf.desmonta(m,(0,0,0),None,(-math.degrees(math.atan2(m[2][1],m[2][2])),-b,math.degrees(math.atan2(m[1][0],m[0][0]))))
    casos['pedaco'].append((dict(zip(['x','y','z','qx','qy','qz','qw'],pos+[x,y,z,w])),certo))
for sp,fr,wv,lf in ((0,1,0.03,0),(150,1,0.006,0),(-220,0.7,0.09,0.18)):
    th=40; T=math.radians(th+sp); g=(0.357*math.cos(T)-(1 if sp>=0 else -1)*1.6*math.sin(T),0.3,0.357*math.sin(T)+(1 if sp>=0 else -1)*1.6*math.cos(T)) if sp else (1.7,0.3,1.2)
    e=(0.21*math.cos(math.radians(th)),0.05,0.21*math.sin(math.radians(th))); v=dict(ex=e[0],ey=e[1],ez=e[2],th=th,sp=sp,gx=g[0],gy=g[1],gz=g[2],fr=fr,wv=wv,lf=lf)
    casos['corda'].append((v,rope(e,math.radians(th),math.radians(sp),g,fr,wv,lf)))
an=le(B+'/rp/animations/froggydude.animation.json')['animations']; pede={}
for nome,lista in casos.items():
    cl=le(f'{B}/rp/entity/{nome}.entity.json')['minecraft:client_entity']['description']['scripts']; e=le(f'{P}/entities/{nome}.json'); ds=e['minecraft:entity']['description']
    ds['animations']={'conta':f'controller.animation.froggydude.conta_{nome}'}; ds['scripts']={'animate':['conta']}; grava(f'{P}/entities/{nome}.json',e); pede[nome]=[v for v,_ in lista]
    E={'espera':{'transitions':[{'t0':"q.property('froggydude:vez')==1"}]}}
    for n,(v,certo) in enumerate(lista):
        if nome=='pedaco': r=an['animation.froggydude.peca']['bones']['peca']['rotation']; ok='&&'.join(f'math.abs({x}-({y:.4f}))<0.05' for x,y in zip(r,certo))
        else: ok='&&'.join(f'math.abs(v.{c}{k}-({p[i]:.4f}))<0.012' for k,p in enumerate(certo) for i,c in enumerate('xyz'))
        E[f't{n}']={'on_entry':cl['initialize']+cl['pre_animation'],'transitions':[{f'fim{n}':ok},{f'errado{n}':'q.anim_time>=0'}]}
        E[f'fim{n}']={'on_entry':[f'/tag @s add certo{n}'],'transitions':[{f't{n+1}':f"q.property('froggydude:vez')=={n+2}"}] if n<2 else []}; E[f'errado{n}']={'on_entry':[f'/tag @s add errado{n}'],'transitions':[{f't{n+1}':f"q.property('froggydude:vez')=={n+2}"}] if n<2 else []}
    a['animation_controllers'][f'controller.animation.froggydude.conta_{nome}']={'initial_state':'espera','states':E}
open(P+'/scripts/pede.js','w').write('export const PEDE='+json.dumps(pede)+';')
grava(f,a); ids=[str(uuid.uuid4()) for _ in range(3)]; v=le(B+'/bp/manifest.json')
grava(P+'/manifest.json',{'format_version':2,'header':{'name':'leitor','description':'leitor','uuid':ids[0],'version':[1,0,0],'min_engine_version':v['header']['min_engine_version']},'modules':[{'type':'data','uuid':ids[1],'version':[1,0,0]},{'type':'script','language':'javascript','entry':'scripts/main.js','uuid':ids[2],'version':[1,0,0]}],'dependencies':[x for x in v['dependencies'] if 'module_name' in x]})
grava(W,[{'pack_id':ids[0],'version':[1,0,0]}])
P
cat "$B/bp/scripts/gerado.js" > "$P/scripts/gerado.js"; cat > "$P/scripts/main.js" <<'J'
import { world, system } from "@minecraft/server";
import { ANIM } from "./gerado.js";
import { PEDE } from "./pede.js";
function contas(d, l) {
  for (const nome in PEDE) {
    const e = d.spawnEntity("froggydude:" + nome, l); let n = 0;
    const id = system.runInterval(() => {
      if (n < 3) { for (const k in PEDE[nome][n]) e.setProperty("froggydude:" + k, PEDE[nome][n][k]); return e.setProperty("froggydude:vez", ++n); }
      system.clearRun(id); console.warn(`[LEITOR] contas do ${nome}: ` + (["certo0", "certo1", "certo2"].every((t) => e.hasTag(t)) ? "certas" : "ERRADAS " + e.getTags())); e.remove();
    }, 6);
  }
}
world.afterEvents.entitySpawn.subscribe(({ entity: e }) => {
  if (e.typeId !== "froggydude:froggydude") return;
  contas(e.dimension, e.location);
  const l = Object.entries(ANIM); let i = 0;
  const id = system.runInterval(() => {
    if (i < l.length) return e.setProperty("froggydude:anim", l[i++][1]);
    if (i++ === l.length) return e.setProperty("froggydude:fita", 1);
    if (i < l.length + 5) return;
    system.clearRun(id); const t = new Set(e.getTags()); console.warn("[LEITOR] contas da fita: " + (t.has("conta_certa") ? "certas" : t.has("conta_errada") ? "ERRADAS" : "NAO RODARAM")); const falta = l.filter(([n]) => !t.has("pose_" + n)).map(([n]) => n);
    console.warn(`[LEITOR] ${l.length - falta.length} de ${l.length} poses trocaram` + (falta.length ? "; NAO: " + falta : ""));
  }, 4);
});
J
sed -i "s/^level-name=.*/level-name=$N/; s/^level-seed=.*/level-seed=1/" "$BDS/server.properties"  # semente fixa: com ela sorteada, às vezes ele caía num lugar ruim e as poses paravam de contar
(cd "$BDS"; (sleep 14; echo "tickingarea add 0 0 0 16 0 16 a true"; sleep 2; echo "summon froggydude:froggydude 5 100 5"; sleep 14; echo stop; sleep 2) | LD_LIBRARY_PATH=. timeout 50 ./bedrock_server > "/tmp/$N.log" 2>&1) || true
cp "/tmp/$N.properties" "$BDS/server.properties"; mv "$P" "/tmp/$N.pacote"
grep "LEITOR\]\|ERROR" "/tmp/$N.log" | cut -c1-300 | sort | uniq -c | sort -rn | head -20
