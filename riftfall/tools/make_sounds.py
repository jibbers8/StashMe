# Everything the game sounds like, made from nothing: struck wood, wet valves, fibre under load, air, and a little metal.
# Usage: python3 make_sounds.py src/main/resources/assets/riftfall/sounds   (needs numpy and ffmpeg)
import numpy as np,subprocess,sys,os,tempfile,wave
out=sys.argv[1];os.makedirs(out,exist_ok=True);R=44100
def save(n,x,q=4):
    x=x/np.max(np.abs(x))*.89;f=int(.03*R);x[-f:]*=np.linspace(1,0,f)
    p=os.path.join(tempfile.gettempdir(),f'riftfall_{n}.wav')
    with wave.open(p,'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(R);w.writeframes((x*32767).astype('<i2').tobytes())
    subprocess.check_call(['ffmpeg','-y','-loglevel','error','-i',p,'-map_metadata','-1','-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a',str(q),f'{out}/{n}.ogg'])
def hollow(f,dur,dec,breath=.3,seed=1):
    """Struck wood with air in it, which is what the city has for a voice: a marimba's overtones, and a note breathed under them."""
    r=np.random.RandomState(seed);t=np.arange(int(dur*R))/R;x=np.zeros_like(t)
    for k,a,d in[(1,1,1),(2.01,.12,.6),(3.93,.36,.22),(9.24,.14,.07),(16.3,.05,.03)]:x+=a*np.sin(2*np.pi*f*k*t+r.rand()*6.28)*np.exp(-t/(dec*d))
    w=np.sin(2*np.pi*np.cumsum(f*(1+.004*np.sin(2*np.pi*5.2*t)*np.minimum(1,t/.2)))/R)
    x+=breath*(w+.3*np.sin(2*np.pi*f*2.003*t))*np.minimum(1,t/.05)*np.exp(-t/(dec*1.5))
    return x+.18*np.convolve(r.randn(len(t)),np.ones(9)/9,'same')*np.exp(-t/.004)
def knock(f,sec,dec,seed):
    """Something heavy and wet shutting: the pitch falls away under it."""
    r=np.random.RandomState(seed);t=np.arange(int(sec*R))/R;n=np.convolve(r.randn(len(t)),np.ones(60)/60,'same')*8
    return np.sin(2*np.pi*np.cumsum(f*(1+1.1*np.exp(-t/.03)))/R)*np.exp(-t/dec)*np.minimum(1,t/.004)+.3*n*np.exp(-t/.035)
def put(x,y,at):i=int(at*R);n=min(len(y),len(x)-i);x[i:i+n]+=y[:n];return x
def fibres(sec,rate,lo,hi,seed):
    """A handful of fibres stretched until they give, one by one."""
    q=np.random.RandomState(seed);x=np.zeros(int(sec*R));p=0.
    while p<sec-.04:
        k=p/sec;u=np.arange(int(.035*R))/R;f=lo*(hi/lo)**k*(.8+.4*q.rand())
        put(x,(np.sin(2*np.pi*f*u)+.5*np.sin(2*np.pi*f*2.7*u)+.5*q.randn(len(u))*np.exp(-u/.002))*np.exp(-u/.007)*(.35+.65*q.rand()),p)
        p+=(.6+.8*q.rand())/(rate*(.5+k))
    return x
save('chime',put(hollow(523.25,1.5,.42,.34,1),.35*hollow(784,1.2,.3,.3,2),.07))
x=knock(54,1.5,.2,3);save('heart',put(x,.7*knock(47,1.2,.24,4),.27),4)
save('stem',fibres(.5,95,260,900,5)*np.sin(np.pi*np.arange(int(.5*R))/(.5*R))**.6)
# Wood first, then whatever was glass, then the bits.
x=np.zeros(int(1.1*R));put(x,1.3*fibres(.22,260,900,300,6),0);put(x,1.4*knock(120,.3,.05,7),0)
for i,f in enumerate((2790,3560,4410,2210,5230)):u=np.arange(int(.3*R))/R;put(x,.42*np.sin(2*np.pi*f*u)*np.exp(-u/(.05-.005*i)),.05+.055*i)
save('split',x)
r=np.random.RandomState(8);t=np.arange(int(.1*R))/R;n=np.convolve(r.randn(len(t)),np.ones(14)/14,'same')
save('blink',n*2*np.exp(-t/.016)*np.minimum(1,t/.003)+.55*np.sin(2*np.pi*np.cumsum(620*np.exp(-t/.05)+240)/R)*np.exp(-t/.02),3)
t=np.arange(int(.16*R))/R;x=np.sin(2*np.pi*np.cumsum(190*(1+.8*np.exp(-t/.01)))/R)*np.exp(-t/.03)
for d,a in((0,.8),(.055,.4)):u=np.arange(int(.03*R))/R;put(x,a*(np.sin(2*np.pi*1450*u)+.5*np.sin(2*np.pi*3170*u))*np.exp(-u/.005),d)
save('press',x,3)
x=np.zeros(int(1.7*R));put(x,.8*fibres(.9,60,200,1100,9),0)
for i,f in enumerate((392,523.25,659.25,784,1046.5)):put(x,(.5+.1*i)*hollow(f,1.1,.3,.4,10+i),.08+.13*i)
save('grow',x)
t=np.arange(int(.5*R))/R;n=np.convolve(np.random.RandomState(15).randn(len(t)),np.ones(40)/40,'same')*6
save('lid',put(n*np.sin(np.pi*np.minimum(1,t/.26))**2*.5,knock(82,.3,.07,16),.2),3)
# What the rooms sound like when nobody is fighting in them. These are played one at a time, some way off.
def noise(sec,lo,hi,seed):
    n=int(sec*R);f=np.fft.rfft(np.random.RandomState(seed).randn(n));k=np.fft.rfftfreq(n,1/R)
    return np.fft.irfft(f*np.exp(-(np.log(np.maximum(k,1)/np.sqrt(lo*hi))/np.log(hi/lo)*2)**2),n)
def tail(x,sec,dec,amt,seed):
    """A big stone room: an echo made of decaying noise."""
    n=int(sec*R);h=np.random.RandomState(seed).randn(n)*np.exp(-np.arange(n)/R/dec);h=np.convolve(h,np.ones(24)/24,'same');h[0]=0
    y=np.concatenate([x,np.zeros(n)]);w=np.fft.irfft(np.fft.rfft(y,len(y)*2)*np.fft.rfft(h,len(y)*2))[:len(y)]
    return y/np.max(np.abs(y))+w/np.max(np.abs(w))*amt
for i,f in enumerate((980,1240,1510)):
    # A drop: the bubble under it rings upwards.
    t=np.arange(int(.12*R))/R;save(f'drip{i+1}',tail(np.sin(2*np.pi*(f*t+f*2.2*t*t))*np.exp(-t/.022)*np.minimum(1,t/.001),1.1,.25,.22,30+i),3)
# Something very large, a long way below, still pumping.
x=np.zeros(int(3*R));put(x,knock(41,2.4,.5,5),0);put(x,.75*knock(36,2,.6,6),.55);save('fartoll',tail(x,1.8,.7,.5,6),3)
t=np.arange(int(4*R))/R;save('wind',noise(4,180,620,11)*np.sin(np.pi*t/4)**2*(.6+.4*np.sin(2*np.pi*.7*t+1)),2)
# Wood and stone under load: a grain of clicks that quickens and slows.
def strain(sec,f0,f1,body,seed):
    q=np.random.RandomState(seed);n=int(sec*R);x=np.zeros(n);p=0.
    while p<sec-.05:
        i=int(p*R);m=min(n-i,int(.05*R));u=np.arange(m)/R
        for b in body:x[i:i+m]+=np.sin(2*np.pi*b*u+q.rand()*6)*np.exp(-u/.012)*(.4+.6*q.rand())
        p+=1/(f0+(f1-f0)*np.sin(np.pi*p/sec)**2)*(.8+.4*q.rand())
    return x*np.sin(np.pi*np.arange(n)/n)**.7
save('creak1',tail(strain(1.1,26,95,(310,540,890,1300),21),.7,.15,.18,22),3)
save('creak2',tail(strain(.8,30,70,(240,430,760,1120),23),.7,.15,.18,24),3)
save('groan',tail(strain(2.2,18,44,(62,97,151,230),25)+noise(2.2,40,160,26)*.4*np.sin(np.pi*np.arange(int(2.2*R))/(2.2*R))**2,1.4,.5,.3,27),3)
t=np.arange(int(4.2*R))/R;save('roar',(noise(4.2,50,190,31)+noise(4.2,300,1400,32)*.35*(1+.8*np.sign(noise(4.2,3,14,33))))*np.minimum(1,np.minimum(t,4.2-t)/.6),2)
t=np.arange(int(.7*R))/R;x=np.zeros_like(t)
for d in(0,.09,.21,.26):
    i=int(d*R);u=t[:len(t)-i]
    for k,a in((2210,1),(3480,.6),(5130,.4),(1320,.5)):x[i:]+=a*np.sin(2*np.pi*(k+d*900)*u)*np.exp(-u/.05)
save('clink',tail(x,1.,.3,.25,41),3)
# Wings: soft claps of air. And what a pigeon says.
t=np.arange(int(.9*R))/R;save('flutter',noise(.9,500,3200,51)*np.maximum(0,np.sin(2*np.pi*11*t))**3*np.exp(-t/.45),3)
t=np.arange(int(1.3*R))/R;e=np.sin(np.pi*np.clip(t/.45,0,1))**2+1.2*np.sin(np.pi*np.clip((t-.5)/.75,0,1))**2
save('pigeon',np.sin(2*np.pi*np.cumsum(330+55*np.sin(np.pi*np.clip((t-.5)/.75,0,1))+9*np.sin(2*np.pi*24*t))/R)*e*(.6+.4*np.sin(2*np.pi*24*t)),3)
t=np.arange(int(.32*R))/R;x=np.zeros_like(t)
for d in(0,.1,.17):i=int(d*R);u=t[:len(t)-i];x[i:]+=np.sin(2*np.pi*(4100+900*np.sin(u*70))*u)*np.exp(-u/.028)*np.minimum(1,u/.004)
save('rat',x+noise(.32,2500,6000,61)*.05,3)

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
def zap(d,seed,hum=100,dec=.2):
    # Mains hum with its top torn off, let through in shreds.
    t=T(d);gate=np.repeat(np.random.RandomState(seed).rand(int(d*90)+1),R//90+1)[:len(t)]>.35
    return (np.sign(np.sin(2*np.pi*hum*t))*.35+.8*band(noise(len(t),seed),1800,8000))*(.25+.75*gate)*np.minimum(1,t/.002)*np.exp(-t/dec)
save('zap',mixin(.8*thud(.35,120,.05,34,.7),.55*zap(.35,35,100,.09)))
save('discharge',mixin(thud(.9,58,.2,36,.8),zap(1.1,37,50,.32),.6*late(zap(.5,38,100,.12),.22)))
save('burst',mixin(thud(.7,64,.14,39,.8),1.1*band(noise(int(1.3*R),40),500,5200)*np.minimum(1,T(1.3)/.05)*np.exp(-T(1.3)/.38)))
save('slam',mixin(thud(1.1,44,.26,35,1.3),.7*band(noise(int(.9*R),36),90,1400)*np.exp(-T(.9)/.16),.35*late(band(noise(int(.6*R),37)*(np.random.RandomState(38).rand(int(.6*R))>.985),500,4000)*np.exp(-T(.6)/.2)*7,.09)),4)
# A signal arm dropping home: the arm, the lever, and the buzzer behind it.
save('parry',mixin(modes(.5,[(740,1,.06),(1130,.9,.09),(2510,.7,.05),(3890,.4,.04)],41,1.,.003),.8*thud(.4,140,.07,42,.9),.45*late(np.sign(np.sin(2*np.pi*233*T(.16)))*np.exp(-T(.16)/.09)*np.minimum(1,T(.16)/.004),.05),.5*late(np.sign(np.sin(2*np.pi*311*T(.3)))*np.exp(-T(.3)/.12)*np.minimum(1,T(.3)/.004),.16)))
# Two pips, the second higher: go.
def pip(f,d,dec):t=T(d);return (np.sin(2*np.pi*f*t)+.3*np.sin(2*np.pi*2*f*t)+.12*np.sin(2*np.pi*3*f*t))*np.minimum(1,t/.003)*np.exp(-t/dec)
save('true',mixin(.8*pip(880,.12,.04),late(pip(1318,.3,.08),.055)),3)
save('clank',modes(.4,[(512,1,.05),(1190,.8,.06),(1933,.6,.04),(3010,.4,.03)],44,.9,.004))
save('star',mixin(pip(1046.5,.4,.09)*(1+.35*np.sin(2*np.pi*26*T(.4))),.3*late(pip(2093,.25,.05),.03),.12*band(noise(int(.2*R),45),3000,8000)*np.exp(-T(.2)/.04)),3)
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
# Skills: folding doors, a buffer stop, and something plugged in.
save('doors',mixin(.7*band(noise(int(.3*R),71),700,4200)*np.sin(np.pi*T(.3)/.3),late(mixin(thud(.4,95,.07,72,.9),.6*modes(.3,[(410,1,.06),(930,.8,.05),(1720,.5,.04)],73)),.2),.8*late(thud(.35,120,.06,74,.8),.27),.4*late(pip(660,.2,.07),.34)))
save('buffer',mixin(thud(1.5,42,.34,75,.8),.7*modes(1.1,[(196,1,.3),(311,.8,.24),(523,.6,.16),(877,.5,.1),(1490,.3,.06)],76,.8,.004),.45*late(band(noise(R,77),180,900)*np.exp(-T(1.)/.3),.12)))
t=T(.7);save('charge',(np.sin(2*np.pi*np.cumsum(110+90*np.minimum(1,t/.35))/R)*.5+.3*np.sign(np.sin(2*np.pi*100*t))*.4+.15*band(noise(len(t),78),2500,7000)*(np.sin(2*np.pi*17*t)>.4))*np.minimum(1,t/.08)*np.minimum(1,(.7-t)/.2))
