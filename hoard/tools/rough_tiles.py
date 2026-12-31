# Stand-ins: any tile that Vox names and nobody has drawn yet gets one flat noisy colour, guessed from its name.
import random, re, os
from PIL import Image
D='src/main/resources/assets/hoard/tiles/'
C=[('spring',(110,165,70)),('blossom',(240,190,210)),('waterfall',(150,190,215)),('water',(60,90,130)),('meadow',(160,150,70)),('seed',(200,170,90)),('grass',(165,120,50)),('sedge',(120,120,70)),('heath',(120,80,100)),('alp',(150,140,90)),
('down',(170,165,90)),('chalk',(215,210,195)),('litter',(180,95,40)),('copper',(165,90,55)),('needles',(110,80,50)),('moss',(90,110,50)),('roots',(95,68,48)),('mud',(70,60,50)),('peat',(55,45,42)),('dirt',(110,78,52)),('rut',(120,98,70)),
('path',(150,125,85)),('gravel',(140,134,128)),('shingle',(130,130,135)),('sand',(200,175,125)),('snowrock',(200,208,225)),('snow',(232,238,248)),('ice',(160,200,230)),('granite',(125,130,145)),('slate',(85,92,112)),('basalt',(58,55,66)),
('stone',(120,114,106)),('cliff',(92,86,92)),('oak_top',(160,120,75)),('heartwood',(170,120,70)),('dead_wood',(150,142,132)),('birch_bark',(215,208,195)),('beech_bark',(140,135,128)),('pine_bark',(96,66,50)),('willow_bark',(90,84,72)),
('apple_bark',(100,80,66)),('bark',(82,60,44)),('leaf_pine_snow',(210,220,230)),('leaf_pine',(45,75,65)),('leaf_coast',(70,90,60)),('leaf_willow',(120,125,80)),('leaf_gold',(215,150,45)),('leaf_copper',(185,100,50)),('leaf_birch',(225,185,70)),
('leaf_red',(170,45,35)),('leaf_vale',(160,140,50)),('leaf_apple',(130,125,55)),('leaf_sorrow',(200,75,30)),('leaf',(196,96,36)),('ivy',(70,90,45)),('frost',(220,235,250)),('fern',(120,120,50)),('bracken',(175,95,40)),('bramble',(100,60,50)),
('heather',(150,80,130)),('gorse',(220,180,50)),('thrift',(220,130,160)),('marram',(170,165,110)),('reed',(165,140,80)),('cattail',(110,75,45)),('glowcap',(120,220,220)),('mushroom',(190,160,130)),('toadstool',(190,50,40)),('daisy',(235,235,220)),
('poppy',(210,60,40)),('bellflower',(110,110,200)),('foxglove',(190,90,160)),('thistle',(140,90,160)),('willow',(120,125,80)),('icicle',(190,220,245)),('leaves',(190,100,40)),('petals',(240,190,210)),('lily',(80,120,70)),('pebbles',(140,135,130)),
('twigs',(100,75,55)),('clover',(90,125,60))]
v=open('src/main/java/com/hoard/engine/land/Vox.java').read(); v=v[:v.index('public enum Look')]
plants=set(re.findall(r'Look\.(?:PLANT|FLAT|CLING), "(\w+)"\)?(?:\.spring\("(\w+)")?',v)); plants={a for p in plants for a in p if a}
for n in sorted(set(re.findall(r'"(\w+)"',v))):
    if os.path.exists(D+n+'.png'): continue
    c=next((c for k,c in C if k in n),(255,0,255)); random.seed(n); i=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            k=random.choice([-14,-6,0,0,6,12]); a=255
            if n.startswith('leaf') and random.random()<.22: a=0
            if n in plants and (random.random()<.5 or random.random()*16>y+6): a=0
            i.putpixel((x,y),tuple(max(0,min(255,q+k)) for q in c)+(a,))
    i.save(D+n+'.png'); print(n,end=' ')
