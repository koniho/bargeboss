#!/usr/bin/env python3
"""Original short, warm two-note selection chime; no sampled recordings."""
import math, pathlib, struct, wave
root=pathlib.Path(__file__).resolve().parent.parent
rate=32000
samples=[]
for i in range(int(rate*.23)):
    t=i/rate
    sample=0
    for start,freq,gain in [(0,783.99,.38),(.055,1174.66,.28)]:
        u=t-start
        if u>=0:
            env=min(1,u/.004)*math.exp(-u*28)*min(1,(.23-t)/.025)
            sample+=gain*env*(math.sin(2*math.pi*freq*u)+.13*math.sin(2*math.pi*freq*2*u))
    samples.append(struct.pack('<h',round(max(-1,min(1,sample))*32767)))
with wave.open(str(root/'assets/audio/tug-select-chime-v1.wav'),'wb') as out:
    out.setnchannels(1);out.setsampwidth(2);out.setframerate(rate);out.writeframes(b''.join(samples))
