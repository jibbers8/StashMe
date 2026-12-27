# Additive synthesis of real bell partials (hum, prime, minor tierce, quint, nominal ...).
# Usage: python3 make_sounds.py src/main/resources/assets/riftfall/sounds   (needs numpy and ffmpeg)
import numpy as np,subprocess,sys,os,tempfile,wave
out=sys.argv[1];os.makedirs(out,exist_ok=True);R=44100
def save(n,x,q=4):
    x=x/np.max(np.abs(x))*.89;f=int(.03*R);x[-f:]*=np.linspace(1,0,f)
    p=os.path.join(tempfile.gettempdir(),f'riftfall_{n}.wav')
    with wave.open(p,'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(R);w.writeframes((x*32767).astype('<i2').tobytes())
    subprocess.check_call(['ffmpeg','-y','-loglevel','error','-i',p,'-map_metadata','-1','-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a',str(q),f'{out}/{n}.ogg'])
def bell(f,dur,dec,bright=1.,seed=1,warble=.6):
    r=np.random.RandomState(seed);t=np.arange(int(dur*R))/R;x=np.zeros_like(t)
    #      ratio to strike note, level, decay share
    for k,a,d in [(.5,.55,1.),(1,.8,.62),(1.2,.62,.55),(1.5,.28,.38),(2,1.,.34),(2.5,.3,.2),(2.67,.25,.19),(3,.42,.17),(4,.36,.12),(5.33,.24,.08),(6.67,.16,.055),(8.1,.1,.04)]:
        a*=bright**np.log2(max(k,.5)*2)
        for s in(-1,1):x+=.5*a*np.sin(2*np.pi*(f*k+s*warble*k*.5)*t+r.rand()*6.28)*np.exp(-t/(dec*d))
    n=r.randn(len(t))*np.exp(-t/.006);x+=.25*np.convolve(n,np.ones(4)/4,'same')
    return x*np.minimum(1,t/.0012)
save('bell',bell(523.25,2.6,1.1,.85))
save('toll',bell(98,7,3.6,.95,3,.35),5)
# A cracked bell: detuned partials, dead decay, rattle.
t=np.arange(int(1.6*R))/R;r=np.random.RandomState(9);x=np.zeros_like(t)
for k in(1,1.13,1.41,1.9,2.31,2.97,3.6,4.7):x+=np.sin(2*np.pi*233*k*t+r.rand()*6)*np.exp(-t/(.28/k**.5))*(1+.6*np.sign(np.sin(2*np.pi*61*t)))/k**.5
x+=r.randn(len(t))*np.exp(-t/.05)*1.4
for d in(.18,.27,.41,.5):i=int(d*R);x[i:]+=.5*np.sin(2*np.pi*(900+d*2300)*t[:-i])*np.exp(-t[:-i]/.05)
save('crack',x)
t=np.arange(int(.5*R))/R;n=np.cumsum(r.randn(len(t)));n-=np.convolve(n,np.ones(400)/400,'same')
save('rope',n*np.sin(np.pi*t/.5)**2*(1+.8*np.sin(2*np.pi*38*t)))

# ---- weapons: air, wood, stone and small bronze, all short so that eleven of them can overlap
def T(d):return np.arange(int(d*R))/R
def noise(n,s):return np.random.RandomState(s).randn(n)
def band(x,lo,hi):
    # Band pass in the spectrum, with soft shoulders so nothing rings.
    X=np.fft.rfft(x);f=np.fft.rfftfreq(len(x),1/R);X*=1/(1+(lo/np.maximum(f,1))**4)/(1+(f/hi)**4);return np.fft.irfft(X,len(x))
def sweep(d,f0,f1,peak,seed,wide=.5):
    # Air: noise through a moving band, loudest as the weapon passes.
    t=T(d);n=noise(len(t),seed);x=np.zeros_like(t);K=9
    for i in range(K):
        u=(i+.5)/K;f=f0*(f1/f0)**(1-abs(u-peak)/max(peak,1-peak));x+=band(n,f*(1-wide*.6),f*(1+wide))*np.exp(-((t/d-u)*K*.75)**2)
    return x*np.sin(np.pi*np.minimum(1,t/d))**.7*np.where(t<peak*d,(t/(peak*d))**1.6,1)
def modes(d,fs,seed,noise_amt=.3,click=.003):
    t=T(d);r=np.random.RandomState(seed);x=np.zeros_like(t)
    for f,a,dec in fs:x+=a*np.sin(2*np.pi*f*t+r.rand()*6.28)*np.exp(-t/dec)
    return x+noise_amt*r.randn(len(t))*np.exp(-t/click)
def thud(d,f,dec,seed,bite=.4):
    t=T(d);p=2*np.pi*np.cumsum(f*(1+1.6*np.exp(-t/.018)))/R
    return np.sin(p)*np.exp(-t/dec)+bite*band(noise(len(t),seed),200,2600)*np.exp(-t/.03)
def mixin(*l):
    n=max(len(a) for a in l);o=np.zeros(n)
    for a in l:o[:len(a)]+=a
    return o
def late(x,s):return np.concatenate([np.zeros(int(s*R)),x])
save('swing_light',sweep(.16,900,4200,.5,21))
save('swing',sweep(.26,420,2300,.55,22))
save('swing_heavy',mixin(sweep(.42,130,900,.6,23),.5*sweep(.42,60,240,.6,24)))
save('reap',mixin(sweep(.5,500,3000,.55,25,.35),.16*modes(.5,[(2210,1,.14),(3340,.7,.1),(5120,.4,.07)],25,0)*np.sin(np.pi*T(.5)/.5)**2))
save('hit',mixin(thud(.22,120,.05,31,.9),.12*modes(.22,[(1870,1,.05),(2930,.6,.04)],31)))
save('hit_heavy',mixin(thud(.4,66,.12,32,1.1),.5*late(band(noise(int(.2*R),33),300,1800)*np.exp(-T(.2)/.04),.012)))
save('hit_bronze',mixin(.7*thud(.5,100,.06,34,.6),.5*modes(.7,[(392,1,.25),(470,.7,.2),(784,.8,.16),(1176,.4,.1),(1568,.3,.07)],34)))
save('slam',mixin(thud(1.1,44,.26,35,1.3),.7*band(noise(int(.9*R),36),90,1400)*np.exp(-T(.9)/.16),.35*late(band(noise(int(.6*R),37)*(np.random.RandomState(38).rand(int(.6*R))>.985),500,4000)*np.exp(-T(.6)/.2)*7,.09)),4)
save('parry',mixin(modes(1.1,[(1318,1,.34),(1980,.8,.28),(2637,.7,.2),(3951,.45,.12),(5400,.3,.06)],41,.8,.002),.5*bell(1318,.9,.35,.9,42)))
save('true',bell(1568,.55,.2,.7,43),3)
save('clank',modes(.4,[(512,1,.05),(1190,.8,.06),(1933,.6,.04),(3010,.4,.03)],44,.9,.004))
save('star',bell(1046.5,1.2,.42,.55,45,1.4),3)
t=T(.5);save('flame',band(noise(len(t),51),140,1500)*np.minimum(1,t/.02)*np.exp(-t/.13)*(1+.4*np.sin(2*np.pi*27*t)))
t=T(1.);save('gout',(band(noise(len(t),52),70,900)+.35*band(noise(len(t),53),900,4200))*np.minimum(1,t/.05)*np.exp(-t/.28)*(1+.35*np.sin(2*np.pi*19*t+np.sin(2*np.pi*7*t))))
t=T(.45);save('snuff',band(noise(len(t),54),2600,9000)*np.minimum(1,t/.008)*np.exp(-t/.1))
t=T(.4);save('kindle',mixin(band(noise(len(t),55),1200,6000)*np.exp(-t/.03),.8*late(band(noise(int(.3*R),56),200,1300)*np.sin(np.pi*T(.3)/.3)**2,.05)))
t=T(1.4);save('hush',(np.sin(2*np.pi*np.cumsum(180*np.exp(-t/.7)+38)/R)+.3*band(noise(len(t),57),80,420))*np.minimum(1,t/.12)*np.exp(-t/.4))
save('nail',mixin(modes(.6,[(1480,1,.05),(2360,.9,.06),(3890,.5,.04)],61,1.,.003),.6*thud(.4,80,.08,62),*[.45*late(modes(.25,[(2900+i*410,1,.03),(5200+i*300,.6,.02)],63+i,.6,.004),.05+i*.045) for i in range(6)]))
save('throw',mixin(sweep(.5,200,1200,.35,64),*[.5*late(sweep(.13,300,1500,.5,65+i),.12+i*.1) for i in range(3)]))
save('catch',mixin(thud(.2,150,.04,66,1.),.3*modes(.2,[(640,1,.05),(1410,.5,.03)],66)))
t=T(.75);g=(np.random.RandomState(67).rand(len(t))>1-.0035*(1+3*t))*1.;save('draw',band(np.convolve(g,np.exp(-T(.006)/.0012),'same'),350,2400)*np.minimum(1,t/.05)*(1-t/.75*.5)+.05*band(noise(len(t),68),300,900)*t)
save('loose',mixin(.8*modes(.35,[(150,1,.07),(301,.6,.05),(455,.4,.03)],69,.5,.004),.6*sweep(.2,1500,5000,.2,70)))
