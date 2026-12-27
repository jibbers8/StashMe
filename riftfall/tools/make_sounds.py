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
