"""O modelo da escopeta do Lookout3D, medido dos prints do LM (28/12): geometria nossa, sem arquivo de ninguém.

uso: python3 tools/shotgun/modelo.py [saida.json]   (padrão: src/main/resources/assets/froggydude/gun/shotgun.json)
"""
# A shotgun do Lookout3D (medida dos 3 prints do LM). x pra frente, y pra cima, z pra direita; 2 = altura do cano.
import numpy as np
COR=dict(cano=(40,39,38),cano2=(46,45,44),aro=(62,62,61),furo=(16,16,16),tubo=(38,38,38),tampa=(66,68,70),madA=(122,69,34),madB=(88,48,24),madC=(150,84,38),fita=(58,57,58),gat=(30,30,30))
Q=[]  # (cor, 4 pontos no sentido anti-horario visto de fora)
PUMP=[]  # os lados do guarda-mao, que desliza
MOVE=[False]
def q(c,*v):
    if MOVE[0]: PUMP.append(len(Q))
    Q.append((c,np.array(v,float)))
def caixa(x0,x1,y0,y1,z0,z1,c,faces='FBUDRL',cf=None):
    cf=cf or {}
    f=dict(F=[(x1,y0,z1),(x1,y0,z0),(x1,y1,z0),(x1,y1,z1)][::-1],B=[(x0,y0,z0),(x0,y0,z1),(x0,y1,z1),(x0,y1,z0)][::-1],
           U=[(x0,y1,z0),(x0,y1,z1),(x1,y1,z1),(x1,y1,z0)],D=[(x0,y0,z1),(x0,y0,z0),(x1,y0,z0),(x1,y0,z1)],
           R=[(x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)],L=[(x1,y0,z0),(x0,y0,z0),(x0,y1,z0),(x1,y1,z0)])
    for k in faces: q(cf.get(k,c),*f[k])
L=25.9
# cano: duas caixas cruzadas (cantos recortados), aro na boca e o furo fundo
caixa(0,L-.4,-1,1,-.67,.67,'cano','BUDRL'); caixa(0,L-.4,-.64,.64,-1,1,'cano','BUDRL')
for (y0,y1,z0,z1) in [(.68,1,-.67,.67),(-1,-.68,-.67,.67),(-.64,.64,-1,-.8),(-.64,.64,.8,1)]: caixa(L-.4,L,y0,y1,z0,z1,'aro')
for s1 in(-1,1):
    for s2 in(-1,1): caixa(L-.4,L-.02,min(s1*.64,s1*.68),max(s1*.64,s1*.68),min(s2*.5,s2*.8),max(s2*.5,s2*.8),'aro','F')
caixa(L-.45,L-.3,-.68,.68,-.8,.8,'furo','F')
caixa(L-.7,L-.12,1,1.36,-.2,.2,'cano','FBURL')
# tubo do carregador, os dois apoios e a tampa
caixa(0,7,-3.0,-1.69,-.78,.78,'tubo','UDRL'); caixa(1.1,2.3,-1.69,-1,-.35,.35,'tampa','FBRL')
caixa(17.45,18.25,-1.75,-1,-.35,.35,'tampa','FBRL'); caixa(17.3,18.5,-3.1,-1.75,-.74,.74,'tubo','FBUDRL',{'F':'tampa'})
# guarda-mao (o que desliza): dois tons do lado, frente e topo claros, fundo mais estreito
MOVE[0]=True
caixa(7,17.2,-2.4,-1.36,-1.32,1.32,'madA','FBURL',{'U':'madC','F':'madC','B':'madC'}); caixa(7,17.2,-3.41,-2.4,-1.32,1.32,'madB','FBDRL',{'F':'madC','B':'madA'})
caixa(6.3,17.2,-4.13,-3.41,-.57,.57,'madB','FBUDRL',{'F':'madA'})
MOVE[0]=False
# caixa e coronha: contorno tirado das fotos (x, em cima, embaixo)
P=[(0,1,-3.0),(-2.2,.85,-3.0),(-3.7,.55,-3.0),(-4.9,.03,-3.03),(-6.2,-.62,-3.1),(-7.9,-1.27,-3.3),(-9.3,-1.54,-3.5),(-11.2,-1.68,-3.95),(-13.6,-1.42,-5.1),(-15,-1.25,-5.55),(-18.9,-.8,-5.8)]
W=.99
for (xa,ta,ba),(xb,tb,bb) in zip(P,P[1:]):
    q('fita' if xa>-11 else 'madC',(xb,tb,-W),(xb,tb,W),(xa,ta,W),(xa,ta,-W))
    q('madB',(xb,bb,W),(xb,bb,-W),(xa,ba,-W),(xa,ba,W))
    q('madA',(xb,bb,W),(xa,ba,W),(xa,ta,W),(xb,tb,W)); q('madA',(xa,ba,-W),(xb,bb,-W),(xb,tb,-W),(xa,ta,-W))
q('madC',(0,-3.0,W),(0,-3.0,-W),(0,1,-W),(0,1,W)); x,t,b=P[-1]; q('madB',(x,b,-W),(x,b,W),(x,t,W),(x,t,-W))
# gatilho e guarda (os dedos tapam nos prints: palpite)
caixa(-6.6,-2.6,-4.45,-4.2,-.25,.25,'gat'); caixa(-2.85,-2.6,-4.2,-3.0,-.25,.25,'gat','FBRL'); caixa(-6.6,-6.35,-4.2,-3.1,-.25,.25,'gat','FBRL'); caixa(-4.9,-4.6,-3.95,-3.0,-.15,.15,'fita','FBDRL')
def n(v):
    a=np.cross(v[1]-v[0],v[2]-v[0]);return a/np.linalg.norm(a)

def exporta(arq):
    import json
    json.dump(dict(faces=[dict(c=list(COR[c]),p=int(i in PUMP),v=[round(float(k),3) for k in v.ravel()]) for i,(c,v) in enumerate(Q)]),open(arq,'w'),separators=(',',':'))
if __name__=='__main__':
    import sys
    if len(sys.argv)>1: exporta(sys.argv[1])
    # as faces olham pra fora? (o centro da peca fica atras delas)
    print(len(Q),'faces',len(PUMP),'do guarda-mao')
