# Six pictures of a burst of fire, and four of a billow of flame: hard pixels, few colours, hot in the middle, torn at the edge.
import math,random,sys
from PIL import Image
out=sys.argv[1]
RAMP=[(255,252,226),(255,236,150),(255,200,78),(255,150,40),(240,96,26),(190,54,24),(122,34,26),(70,30,32)]
def noise(seed):
    r=random.Random(seed); g=[[r.random() for _ in range(33)] for _ in range(33)]
    def at(x,y):
        x%=32;y%=32;i,j=int(x),int(y);a,b=x-i,y-j;a=a*a*(3-2*a);b=b*b*(3-2*b)
        p=lambda u,v:g[v%32][u%32]
        return (p(i,j)*(1-a)+p(i+1,j)*a)*(1-b)+(p(i,j+1)*(1-a)+p(i+1,j+1)*a)*b
    return lambda x,y:at(x,y)*.6+at(x*2.1+7,y*2.1+3)*.28+at(x*4.3+1,y*4.3+9)*.12
def pic(name,n,f):
    im=Image.new('RGBA',(n,n))
    for y in range(n):
        for x in range(n):
            c=f((x+.5)/n*2-1,(y+.5)/n*2-1)
            if c is not None: im.putpixel((x,y),RAMP[max(0,min(7,int(c)))]+(255,))
    im.save(f'{out}/{name}.png')
N=noise(5);M=noise(11)
for i in range(6):
    k=i/5; R=[.42,.72,.88,.94,.96,.97][i]; cold=[0,.9,2.1,3.4,4.7,5.8][i]; hole=[0,0,.12,.34,.52,.68][i]
    def f(x,y,k=k,R=R,cold=cold,hole=hole,i=i):
        r=math.hypot(x,y);a=math.atan2(y,x);n=N(x*4.2+i*.35+9,y*4.2-i*.5+9);m=M(math.cos(a)*3+12,math.sin(a)*3+12+i*.2)
        edge=R*(.66+.52*m)
        if r>edge: return None
        if n<hole*(.55+.6*r/edge): return None
        return cold+(r/edge)**1.7*4.2+(.5-n)*4.4
    pic(f'blast_{i}',32,f)
for i in range(4):
    def f(x,y,i=i):
        # A tongue: round below, drawn out to a tip that leans
        t=(1-y)/2; lean=(.34*math.sin(t*3.2+i*1.6))*t; n=N(x*2.6+i*4.7,y*2.6+i*2.3+20)
        w=.74*(1-t)**.75*min(1,(t+.10)*4)*(.62+.8*n)
        if w<.06 or abs(x-lean)>w: return None
        q=abs(x-lean)/w
        return .2+q*q*3+t*3.4+(.5-n)*2.2
    pic(f'fire_{i}',16,f)
