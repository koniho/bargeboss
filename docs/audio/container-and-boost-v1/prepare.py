#!/usr/bin/env python3
"""Prepare approved game cues; keep downloaded originals outside this repository."""
import argparse,array,hashlib,json,math,pathlib,subprocess,wave
parser=argparse.ArgumentParser(); parser.add_argument('--sources',type=pathlib.Path,default=pathlib.Path.home()/'Downloads'); parser.add_argument('--review',type=pathlib.Path,default=pathlib.Path('/private/tmp/BargeBoss-diesel-rev-review-v1'));args=parser.parse_args()
root=pathlib.Path(__file__).resolve().parents[3]; dest=root/'assets/audio'; args.review.mkdir(parents=True,exist_ok=True)
container2='jonathanslattermusic-heavy-industrial-steel-container-skips-2-warning-loud-547606.mp3'
container3='jonathanslattermusic-heavy-industrial-steel-container-skips-3-being-shunted-547607.mp3'
diesel='freesound_community-truck-diesel-10dodge-rev-43784.mp3'
rows=[]
def make(filename,source,start,duration,fade,review=False,semitones=0):
 p=args.sources/source; out=(args.review if review else dest)/filename
 lowpass=10500 if source!=diesel else 8000
 pitched_rate=round(24000*2**(semitones/12))
 output_duration=duration*24000/pitched_rate if semitones else duration
 pitch_filter=f'aresample=24000,asetrate={pitched_rate},aresample=22050,' if semitones else ''
 filt=pitch_filter+f'highpass=f=35,lowpass=f={lowpass},afade=t=in:d=0.004,afade=t=out:st={output_duration-fade:.6f}:d={fade}'
 cmd=['ffmpeg','-v','error','-ss',str(start),'-t',str(duration),'-i',str(p),'-af',filt,'-ac','1','-ar','22050','-f','f32le','-']
 a=array.array('f');a.frombytes(subprocess.check_output(cmd)); gain=10**(-2/20)/max(map(abs,a)); pcm=array.array('h',(round(v*gain*32767) for v in a))
 with wave.open(str(out),'wb') as w:w.setparams((1,2,22050,0,'NONE','not compressed'));w.writeframes(pcm.tobytes())
 rows.append(dict(file=filename,review_only=review,pitch_semitones_requested=semitones,pitch_semitones_actual=12*math.log2(pitched_rate/24000),source=source,source_sha256=hashlib.sha256(p.read_bytes()).hexdigest(),source_range_seconds=[start,round(start+duration,6)],duration_seconds=len(pcm)/22050,frames=len(pcm),bytes=out.stat().st_size,peak_dbfs=20*math.log10(max(map(abs,pcm))/32768),rms_dbfs=20*math.log10(math.sqrt(sum((v/32768)**2 for v in pcm)/len(pcm))),processing=filt,sha256=hashlib.sha256(out.read_bytes()).hexdigest()))
 return pcm
make('container-impact-short-v1.wav',container2,1.445,.78,.16)
make('container-shunt-heavy-v1.wav',container3,72.105,1.12,.24)
make('container-steel-clang-v1.wav',container3,43.695,.95,.16)
make('boost-diesel-rev-v1.wav',diesel,.32,1.60,.19,semitones=-3)
a=make('01-brief-rev-full.wav',diesel,.28,2.12,.18,True)
b=make('02-long-rev-full.wav',diesel,3.30,2.65,.22,True)
c=make('03-selected-boost-trim.wav',diesel,.32,1.60,.19,True)
d=make('04-selected-boost-low.wav',diesel,.32,1.60,.19,True,semitones=-3)
with wave.open(str(args.review/'00-revs-and-selected-boost.wav'),'wb') as w:
 w.setparams((1,2,22050,0,'NONE','not compressed'))
 for x in [a,b,c,d]:w.writeframes(x.tobytes());w.writeframes(bytes(22050*2))
(root/'docs/audio/container-and-boost-v1/manifest.json').write_text(json.dumps(rows,indent=2)+'\n')
print(json.dumps(rows,indent=2))
