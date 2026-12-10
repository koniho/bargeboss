#!/usr/bin/env python3
"""Original deterministic layered water Foley; no sampled recordings."""

import math
import random
import struct
import wave
from pathlib import Path

RATE = 44100
ROOT = Path(__file__).resolve().parents[1] / "assets/audio"


def save(name, samples, peak):
    """Write samples as a normalized mono 16-bit WAV with clean edges."""
    # DC removal, tiny edge fades and headroom prevent clicks or digital clipping.
    mean = sum(samples) / len(samples)
    samples = [
        (v - mean) * min(1, i / 132, (len(samples) - 1 - i) / 882)
        for i, v in enumerate(samples)
    ]
    gain = peak / max(abs(v) for v in samples)
    pcm = [round(v * gain * 32767) for v in samples]
    with wave.open(str(ROOT / (name + ".wav")), "wb") as wav_file:
        wav_file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        wav_file.writeframes(struct.pack("<" + "h" * len(pcm), *pcm))
    print(name, len(pcm) / RATE, "seconds; peak", peak)


def splash_body(rng, large, duration):
    """Broad water body, breaking sheet, then a quieter granular wash."""
    samples = []
    low = mid = fast = 0
    for i in range(int(RATE * duration)):
        time_s = i / RATE
        white = rng.uniform(-1, 1)
        low += 0.018 * (white - low)
        mid += 0.14 * (white - mid)
        fast += 0.58 * (white - fast)
        body = (low * 0.9 + (mid - low) * 0.48) * math.exp(
            -time_s * (7 if large else 11)
        )
        sheet = (
            (fast - mid)
            * 0.18
            * math.exp(-time_s * 13)
            * (1 + 0.35 * math.sin(time_s * 71) + 0.17 * math.sin(time_s * 113))
        )
        wash = (mid - low) * 0.16 * math.exp(-(((time_s - 0.15) / 0.17) ** 2))
        samples.append((body + sheet + wash) * min(1, time_s / 0.009))
    return samples


def add_bubbles(rng, samples, large, duration):
    """Nonuniform damped bubble modes and returning droplets through the tail."""
    for _ in range(46 if large else 29):
        start = rng.uniform(0.012, duration * 0.83)
        span = rng.uniform(0.025, 0.095)
        hz = rng.uniform(360, 2200)
        amp = rng.uniform(0.015, 0.065) * math.exp(-start * 2.8)
        phase = 0
        for j in range(int(span * RATE)):
            at = int(start * RATE) + j
            if at >= len(samples):
                break
            offset_s = j / RATE
            phase += 2 * math.pi * hz * (1 + 0.22 * offset_s / span) / RATE
            env = min(1, offset_s / 0.0015) * math.exp(-offset_s / (span * 0.18))
            samples[at] += amp * math.sin(phase) * env


def splash(name, large, seed):
    """Synthesize and save one splash."""
    rng = random.Random(seed)
    duration = 0.92 if large else 0.63
    samples = splash_body(rng, large, duration)
    add_bubbles(rng, samples, large, duration)
    save(name, samples, 0.49 if large else 0.34)


if __name__ == "__main__":
    ROOT.mkdir(parents=True, exist_ok=True)
    splash("water-splash-small-v1", False, 3802)
    splash("water-splash-large-v1", True, 3803)
