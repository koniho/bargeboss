#!/usr/bin/env python3
"""Offline 36s environmental loop compositor; no runtime DSP needed."""
import argparse,hashlib,json,pathlib,subprocess,wave
import numpy as np
from scipy.signal import butter,sosfiltfilt
SR=22050;SECONDS=36;N=SR*SECONDS;X=SR*4
p=argparse.ArgumentParser();p.add_argument('--sources',type=pathlib.Path,default=pathlib.Path('/private/tmp/BargeBoss-level-ambience-sources'));p.add_argument('--review',type=pathlib.Path,default=pathlib.Path('/private/tmp/BargeBoss-level-ambience-review-v1'));args=p.parse_args()
ROOT=pathlib.Path(__file__).resolve().parents[3];args.review.mkdir(parents=True,exist_ok=True)
cache={}
def decode(key):
 if key not in cache:
  raw=subprocess.check_output(['ffmpeg','-v','error','-i',str(args.sources/(key+'.mp3')),'-ac','2','-ar',str(SR),'-f','f32le','-'])
  cache[key]=np.frombuffer(raw,dtype='<f4').reshape(-1,2).astype(float)
 return cache[key]
def rms(x):return float(np.sqrt(np.mean(x*x)))
def db(x):return float(20*np.log10(max(x,1e-12)))
def band(x,lo,hi):return sosfiltfilt(butter(2,[lo,hi],fs=SR,btype='bandpass',output='sos'),x,axis=0)
def seam(x,length,cross):
 # Ending segment blends into the original beginning. Boundary retains adjacent original samples.
 f=(np.arange(cross)+.5)/cross;f=.5-.5*np.cos(np.pi*f)
 return np.concatenate([x[cross:length],x[length:length+cross]*(1-f[:,None])+x[:cross]*f[:,None]])
def field(key,offset,lo,hi,width):
 a=decode(key);start=int(offset*SR)
 if start+N+X<=len(a):x=band(a[start:start+N+X],lo,hi);x=seam(x,N,X)
 else:
  # Short source uses an internal 2-second overlap, not silence-padding.
  x=band(a,lo,hi);k=min(SR*2,len(x)//5);x=seam(x,len(x)-k,k);x=np.roll(x,-start%len(x),axis=0);x=np.tile(x,(int(np.ceil((N+X)/len(x))),1))[:N+X];x=seam(x,N,X)
 m=x.mean(axis=1,keepdims=True);x=m+(x-m)*width;x-=x.mean(axis=0);return x/max(rms(x),1e-10)
def air(seed,hi=1500):
 rng=np.random.default_rng(seed);f=np.fft.rfftfreq(N,1/SR)
 z=rng.normal(size=(len(f),2))+1j*rng.normal(size=(len(f),2));shape=(np.maximum(f,30)**-.68)*np.exp(-(f/hi)**2)*(1-np.exp(-(f/60)**4));shape[0]=0
 x=np.fft.irfft(z*shape[:,None],n=N,axis=0);t=np.arange(N)/N
 mod=.8+.13*np.sin(2*np.pi*3*t+.5)+.07*np.sin(2*np.pi*7*t+1.7);x*=mod[:,None];return x/rms(x)
# Entries: source, excerpt offset seconds, bandpass Hz, stereo width, relative RMS dB.
CONFIG={
 'training':dict(seed=101,air=-15,db=-25,layers=[('lake',8,100,2600,.45,0),('machine',3,70,600,.25,-14),('industrial',50,90,900,.45,-20)]),
 'calumet':dict(seed=102,air=-12,db=-23,layers=[('lake',32,65,3000,.65,0),('industrial',95,65,1300,.70,-9),('machine',7,60,450,.30,-19)]),
 'montrose':dict(seed=103,air=-11,db=-23,layers=[('lake',67,100,5200,1.05,0),('islands',9,600,3400,1.,-21),('traffic',2,100,1100,.60,-22)]),
 'indiana':dict(seed=104,air=-14,db=-23,layers=[('lake',42,65,2200,.70,0),('machine',4,55,750,.35,-6),('industrial',168,100,1700,.70,-12)]),
 'chicago':dict(seed=105,air=-15,db=-23,layers=[('lake',79,90,4100,.90,0),('traffic',6,90,2000,1.,-7),('industrial',234,160,1400,.60,-22)]),
 'canal':dict(seed=106,air=-18,db=-24,layers=[('lake',17,120,2100,.32,0),('machine',6,90,550,.20,-12),('industrial',310,90,1000,.40,-16)]),
 'islands':dict(seed=107,air=-17,db=-24,layers=[('islands',18,70,6000,1.,0),('lake',55,170,3600,.85,-9)]),
 'montrose-storm':dict(seed=108,air=-2,db=-22,layers=[('lake',2,60,6200,1.1,0),('lake',71,120,4800,.9,-8)])}
rows=[];reel=[]
for key,c in CONFIG.items():
 x=sum(field(src,off,lo,hi,width)*10**(gain/20) for src,off,lo,hi,width,gain in c['layers'])
 x+=air(c['seed'],2700 if key=='montrose-storm' else 1400)*10**(c['air']/20)
 if key=='montrose-storm':x+=air(8108,7500)*.35 # Soft continuous rain-like wash, original procedural texture.
 # Smooth crest control prevents a rare close splash/bird from setting the whole bed level.
 ceiling=10**(-8/20)
 for _ in range(5):
  x*=10**(c['db']/20)/rms(x)
  x=ceiling*np.tanh(x/ceiling)
 x*=min(1,ceiling/np.max(np.abs(x)))
 pcm=np.clip(np.rint(x*32767),-32767,32767).astype('<i2');out=ROOT/'assets/audio'/f'ambience-{key}-v1.wav'
 with wave.open(str(out),'wb') as w:w.setparams((2,2,SR,0,'NONE','not compressed'));w.writeframes(pcm.tobytes())
 y=pcm.astype(float)/32768;neighbor=np.max(np.abs(np.diff(y,axis=0)),axis=1);jump=float(np.max(np.abs(y[0]-y[-1])));win=SR//10
 row=dict(level=key,file=out.name,duration_seconds=SECONDS,bytes=out.stat().st_size,peak_dbfs=db(np.max(np.abs(y))),rms_dbfs=db(rms(y)),seam_jump=jump,seam_jump_dbfs=db(jump),ordinary_sample_delta_p99=float(np.quantile(neighbor,.99)),seam_delta_to_p99=jump/max(np.quantile(neighbor,.99),1e-10),seam_window_rms_change_db=db(rms(y[:win]))-db(rms(y[-win:])),minimum_100ms_rms_dbfs=min(db(rms(z)) for z in np.array_split(y,SECONDS*10)),config=c,sha256=hashlib.sha256(out.read_bytes()).hexdigest())
 rows.append(row);print(key,row['rms_dbfs'],row['peak_dbfs'],row['seam_delta_to_p99'],flush=True)
 # 7 seconds normal level + 1s silence per location; separate louder reel for quiet audition.
 reel.append(pcm[SR*9:SR*16]);reel.append(np.zeros((SR,2),dtype='<i2'))
 boundary=np.concatenate([pcm[-3*SR:],pcm[:3*SR]])
 with wave.open(str(args.review/(key+'-wrap-check.wav')),'wb') as w:w.setparams((2,2,SR,0,'NONE','not compressed'));w.writeframes(boundary.tobytes())
reel=np.concatenate(reel)
for name,gain in [('00-location-comparison.wav',1),('01-location-comparison-plus6dB.wav',10**(6/20))]:
 with wave.open(str(args.review/name),'wb') as w:w.setparams((2,2,SR,0,'NONE','not compressed'));w.writeframes(np.clip(reel.astype(float)*gain,-32767,32767).astype('<i2').tobytes())
(ROOT/'docs/audio/level-ambience-v1/manifest.json').write_text(json.dumps(rows,indent=2)+'\n')
sources=json.loads((args.sources/'sources.json').read_text())
for s in sources:s['sha256']=hashlib.sha256((args.sources/(s['key']+'.mp3')).read_bytes()).hexdigest()
(ROOT/'docs/audio/level-ambience-v1/sources.json').write_text(json.dumps(sources,indent=2)+'\n')
