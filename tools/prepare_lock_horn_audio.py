#!/usr/bin/env python3
"""Prepare the Chicago Harbor Lock horn: the supplied recording plus harbor reverb.

Usage: prepare_lock_horn_audio.py PATH/TO/dragon-studio-boat-horn-386178.mp3
Writes assets/audio/lock-horn-v1.wav (mono, 44.1 kHz, 16-bit).
"""

import shutil
import struct
import subprocess
import sys
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RATE = 44100
OUTPUT = ROOT / "assets/audio/lock-horn-v1.wav"
# Comb delays (seconds) and feedback: a medium open space with hard walls.
COMBS = ((0.0297, 0.90), (0.0371, 0.895), (0.0411, 0.89), (0.0437, 0.885))
ALLPASSES = ((0.005, 0.7), (0.0017, 0.7))
# Lock-wall slap-back echoes: delay (seconds), gain.
SLAPS = ((0.19, 0.26), (0.41, 0.15), (0.66, 0.07))
WET, DRY, TAIL, PEAK = 0.55, 1.0, 2.2, 0.78


def decode(path):
    """Decode any ffmpeg-readable file to mono float samples at RATE."""
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise SystemExit("ffmpeg is required to decode the horn recording")
    raw = subprocess.check_output(
        [ffmpeg, "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(RATE)]
        + ["-f", "f32le", "-"]
    )
    return list(struct.unpack("<" + "f" * (len(raw) // 4), raw))


def fade(values):
    """Remove DC and click-free 5 ms fade in, 30 ms fade out."""
    mean = sum(values) / len(values)
    last = len(values) - 1
    return [
        (v - mean) * min(1, i / (RATE * 0.005), (last - i) / (RATE * 0.03))
        for i, v in enumerate(values)
    ]


def comb(values, delay, feedback):
    """Feedback comb filter with a gentle one-pole damping in the loop."""
    size = int(RATE * delay)
    buffer = [0.0] * size
    out = []
    damped = 0.0
    for i, value in enumerate(values):
        held = buffer[i % size]
        damped = held * 0.75 + damped * 0.25
        buffer[i % size] = value + damped * feedback
        out.append(held)
    return out


def allpass(values, delay, gain):
    """Schroeder all-pass diffuser."""
    size = int(RATE * delay)
    buffer = [0.0] * size
    out = []
    for i, value in enumerate(values):
        held = buffer[i % size]
        buffer[i % size] = value + held * gain
        out.append(held - value * gain)
    return out


def reverb(values):
    """Dry horn, a diffuse tail and two slap-backs off the lock walls."""
    padded = values + [0.0] * int(RATE * TAIL)
    wet = [0.0] * len(padded)
    for delay, feedback in COMBS:
        for i, value in enumerate(comb(padded, delay, feedback)):
            wet[i] += value / len(COMBS)
    for delay, gain in ALLPASSES:
        wet = allpass(wet, delay, gain)
    out = [DRY * dry + WET * w for dry, w in zip(padded, wet)]
    for delay, gain in SLAPS:
        shift = int(RATE * delay)
        for i in range(len(out) - 1, shift - 1, -1):
            out[i] += padded[i - shift] * gain
    last = len(out) - 1
    tail = RATE * 0.25
    return [v * min(1, (last - i) / tail) for i, v in enumerate(out)]


def write(values):
    """Normalise to PEAK and write a mono 16-bit WAV."""
    gain = PEAK / max(abs(v) for v in values)
    samples = [round(v * gain * 32767) for v in values]
    with wave.Wave_write(str(OUTPUT)) as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(struct.pack("<" + "h" * len(samples), *samples))
    print(OUTPUT.name, round(len(samples) / RATE, 3), "seconds")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    write(reverb(fade(decode(sys.argv[1]))))
