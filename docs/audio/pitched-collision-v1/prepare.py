#!/usr/bin/env python3
"""Extract real impacts; lower pitch by varispeed, without FFT transient smearing."""
import argparse,array,hashlib,json,math,pathlib,subprocess,wave
p=argparse.ArgumentParser();p.add_argument('--source',type=pathlib.Path,default=pathlib.Path.home()/'Downloads/freesound_community-hitting-metal-31859.mp3');p.add_argument('--review',type=pathlib.Path,default=pathlib.Path('/private/tmp/BargeBoss-pitched-collision-review-v1'));args=p.parse_args()
root=pathlib.Path(__file__).resolve().parents[3];args.review.mkdir(parents=True,exist_ok=True)
source_hash=hashlib.sha256(args.source.read_bytes()).hexdigest();rows=[];reel=[]
for label,start,span,semitones in [('a',.607916666667,.42,-3),('b',5.790083333333,.48,-4),('c',14.213375,.52,-5)]:
 # Decode first to a known rate; asetrate changes playback speed and pitch together.
 pitched_rate=round(24000*2**(semitones/12));duration=span*24000/pitched_rate
 filt=f'aresample=24000,asetrate={pitched_rate},aresample=22050,highpass=f=35,lowpass=f=7500,afade=t=in:d=0.001,afade=t=out:st={duration-.085:.9f}:d=0.085'
 raw=subprocess.check_output(['ffmpeg','-v','error','-ss',str(start),'-t',str(span),'-i',str(args.source),'-ac','1','-af',filt,'-ar','22050','-f','f32le','-'])
 a=array.array('f');a.frombytes(raw); gain=10**(-2/20)/max(map(abs,a));pcm=array.array('h',(round(v*gain*32767) for v in a));pcm[0]=0;pcm[-1]=0
 filename=f'collision-hit-low-{label}-v1.wav';out=root/'assets/audio'/filename
 with wave.open(str(out),'wb') as w:w.setparams((1,2,22050,0,'NONE','not compressed'));w.writeframes(pcm.tobytes())
 (args.review/filename).write_bytes(out.read_bytes());reel.extend(pcm);reel.extend([0]*22050)
 rows.append(dict(file=filename,source=args.source.name,source_sha256=source_hash,source_range_seconds=[start,start+span],pitch_semitones_requested=semitones,pitch_semitones_actual=12*math.log2(pitched_rate/24000),duration_seconds=len(pcm)/22050,frames=len(pcm),bytes=out.stat().st_size,peak_dbfs=20*math.log10(max(map(abs,pcm))/32768),rms_dbfs=20*math.log10(math.sqrt(sum((v/32768)**2 for v in pcm)/len(pcm))),processing=filt,sha256=hashlib.sha256(out.read_bytes()).hexdigest()))
with wave.open(str(args.review/'00-pitched-hits-A-B-C.wav'),'wb') as w:w.setparams((1,2,22050,0,'NONE','not compressed'));w.writeframes(array.array('h',reel).tobytes())
(root/'docs/audio/pitched-collision-v1/manifest.json').write_text(json.dumps(rows,indent=2)+'\n')
print(json.dumps(rows,indent=2))
