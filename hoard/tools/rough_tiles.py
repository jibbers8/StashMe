# Stand-ins, until the real tiles are drawn.
import random
from PIL import Image
T={'water':(60,90,130),'grass_top':(150,120,50),'grass_side':(130,100,55),'dirt':(110,78,52),'grass_spring_top':(96,150,60),'grass_spring_side':(100,120,60),'path_top':(150,125,85),'stone':(120,118,120),'cliff':(105,98,98),'sand':(200,175,125),'snow':(232,238,248),'cobble':(118,112,110),'brick':(140,130,122),'plank':(150,108,66),'roof':(130,62,50),'oak_top':(160,120,75),'oak_bark':(82,60,44),'leaf_rust':(196,96,36),'leaf_spring':(110,170,70),'tall_grass':(180,145,60),'tall_grass_spring':(110,170,70),'lantern':(255,214,130)}
for n,c in T.items():
    random.seed(n); i=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            k=random.choice([-14,-6,0,0,6,12]); a=255
            if n.startswith('leaf') and random.random()<.22: a=0
            if n.startswith('tall') and (random.random()<.45 or random.random()*16>y+5): a=0
            if n in('brick','cobble') and (y%8==0 or (x+(y//8)*4)%8==0): k-=28
            i.putpixel((x,y),tuple(max(0,min(255,v+k)) for v in c)+(a,))
    i.save('src/main/resources/assets/hoard/tiles/'+n+'.png')
