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
x=bell(98,6,3,.5,5,.35);X=np.fft.rfft(x);X*=1/(1+(np.fft.rfftfreq(len(x),1/R)/420)**4);save('fartoll',tail(np.fft.irfft(X,len(x)),1.5,.6,.35,6),3)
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
