#!/usr/bin/env python3
"""
產生 app 用的提示音 WAV（44.1 kHz / 16-bit / 單聲道），以及修正前後的比較檔。

用法（在專案根目錄執行）：
    python tools/gen_sounds.py

輸出：
    app/src/main/assets/sounds/<音效組>/{tick,work,rest,finish}.wav   app 實際使用的音效
    tools/sound_compare/{before,after}_{tick,work,rest,finish}.wav     修正前後比較（不會打包進 app）

  tick   每段最後 3 秒的倒數嗶
  work   換到運動
  rest   換到休息
  finish 全部完成

只用 Python 標準函式庫，不需要另外安裝套件。輸出是固定的（雜訊用固定亂數種子），
重跑會得到一模一樣的檔案。

新增音效組：在 PACKS 加一組，再到 model/SoundPack.kt 加一行、strings.xml 加名稱和說明。
"""
import math
import os
import random
import struct
import wave

SR = 44100
NYQ = SR / 2
# Partials above this are dropped. Anything past Nyquist would fold back into the
# audible range as inharmonic noise (aliasing), which is what made the old beeps gritty.
PARTIAL_LIMIT = NYQ * 0.9
TWO_PI = 2 * math.pi

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets", "sounds")
COMPARE = os.path.join(ROOT, "tools", "sound_compare")

# The loudest 50 ms of every sound is normalized to this RMS level. The old beeps were
# square waves at 0.22 of full scale, so packs keep the same loudness as before and each
# timer's volume slider still means what it meant.
TARGET_RMS = 0.22
PEAK_LIMIT = 0.95


# ---------------------------------------------------------------- building blocks

def ramp(x):
    """Raised-cosine 0..1, smoother than a straight line (no corner, no click)."""
    return 0.5 - 0.5 * math.cos(math.pi * min(1.0, max(0.0, x)))


def gate(attack, release):
    """Envelope: smooth attack, hold, smooth release."""
    def env(n):
        a = max(1, int(SR * attack))
        r = max(1, int(SR * release))
        out = []
        for i in range(n):
            g = 1.0
            if i < a:
                g *= ramp(i / a)
            k = n - 1 - i
            if k < r:
                g *= ramp(k / r)
            out.append(g)
        return out
    return env


def synth(dur, partials, env=None):
    """
    Sum of sine partials. partials: (freq_hz, amplitude, decay_tau_seconds or None).
    Every partial starts at phase 0 (sin), so the sound starts at exactly zero.
    """
    n = int(round(SR * dur))
    out = [0.0] * n
    for f, amp, tau in partials:
        if f >= PARTIAL_LIMIT or amp == 0:
            continue
        w = TWO_PI * f / SR
        if tau:
            d = math.exp(-1.0 / (tau * SR))
            g = amp
            for i in range(n):
                out[i] += g * math.sin(w * i)
                g *= d
        else:
            for i in range(n):
                out[i] += amp * math.sin(w * i)
    if env:
        out = [x * e for x, e in zip(out, env(n))]
    return out


def seq(*events):
    """events: (start_sec, samples). Mixes them onto one timeline."""
    end = max(int(round(t * SR)) + len(s) for t, s in events)
    out = [0.0] * end
    for t, s in events:
        off = int(round(t * SR))
        for i, v in enumerate(s):
            out[off + i] += v
    return out


def normalize(x, trim=1.0):
    """Scale so the loudest 50 ms window hits TARGET_RMS * trim, never above PEAK_LIMIT."""
    win = int(SR * 0.05)
    hop = int(SR * 0.005)
    best = 0.0
    for start in range(0, max(1, len(x) - win + 1), hop):
        seg = x[start:start + win]
        best = max(best, math.sqrt(sum(v * v for v in seg) / len(seg)))
    gain = TARGET_RMS * trim / best if best > 0 else 1.0
    peak = max(abs(v) for v in x) * gain
    if peak > PEAK_LIMIT:
        gain *= PEAK_LIMIT / peak
    return [v * gain for v in x]


def write_wav(path, samples):
    """samples: floats in -1..1, or ints already in int16 range."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    frames = bytearray()
    for v in samples:
        if isinstance(v, float):
            v = int(round(max(-1.0, min(1.0, v)) * 32767))
        frames += struct.pack("<h", v)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(bytes(frames))


# ---------------------------------------------------------------- the old beeper

def old_beep(freq, dur, vol=1.0):
    """Exact port of the previous Beeper.kt: naive square wave, so it aliases."""
    n = max(1, int(SR * dur))
    peak = 0.22 * vol * 32767
    attack = max(1, int(SR * 0.006))
    release = max(1, int(SR * 0.03))
    period = SR / freq
    out = []
    for i in range(n):
        phase = (i % period) / period
        square = 1.0 if phase < 0.5 else -1.0
        amp = peak
        if i < attack:
            amp *= i / attack
        from_end = n - i
        if from_end < release:
            amp *= from_end / release
        out.append(int(square * amp))  # Kotlin's toInt() also truncates toward zero
    return out


def old_set():
    def finish():
        parts = [(0.0, old_beep(1175, 0.15)), (0.22, old_beep(1175, 0.15)), (0.44, old_beep(1568, 0.8))]
        end = max(int(round(t * SR)) + len(s) for t, s in parts)
        out = [0] * end
        for t, s in parts:
            off = int(round(t * SR))
            for i, v in enumerate(s):
                out[off + i] += v
        return out
    return {
        "tick": old_beep(880, 0.12),
        "work": old_beep(1175, 0.5),
        "rest": old_beep(587, 0.7),
        "finish": finish(),
    }


# ---------------------------------------------------------------- packs

def classic():
    """Same pitches and timing as before, but a band-limited square wave: no aliasing."""
    def beep(f, dur):
        partials = [(f * k, 4 / (math.pi * k), None) for k in range(1, 200, 2)]
        return synth(dur, partials, gate(0.006, 0.03))
    return {
        "tick": beep(880, 0.12),
        "work": beep(1175, 0.5),
        "rest": beep(587, 0.7),
        "finish": seq((0.0, beep(1175, 0.15)), (0.22, beep(1175, 0.15)), (0.44, beep(1568, 0.8))),
    }


def soft():
    """Rounded sine tones. Work rises, rest falls, so you can tell them apart by ear."""
    def tone(f, dur, tau):
        partials = [(f, 1.0, tau), (2 * f, 0.12, tau * 0.6), (3 * f, 0.04, tau * 0.4)]
        return synth(dur, partials, gate(0.012, 0.06))
    C5, E5, G5, C6 = 523.25, 659.25, 783.99, 1046.5
    return {
        "tick": tone(880, 0.16, 0.12),
        "work": seq((0.0, tone(G5, 0.18, 0.5)), (0.16, tone(C6, 0.5, 0.45))),
        "rest": seq((0.0, tone(G5, 0.18, 0.5)), (0.16, tone(C5, 0.65, 0.55))),
        "finish": seq(
            (0.00, tone(C5, 0.2, 0.5)),
            (0.15, tone(E5, 0.2, 0.5)),
            (0.30, tone(G5, 0.2, 0.5)),
            (0.45, tone(C6, 0.95, 0.6)),
        ),
    }


def bell():
    """Struck metal bar: the overtones of a free bar are not whole multiples, hence the shimmer."""
    bar = [(1.0, 1.0, 1.0), (2.756, 0.30, 0.35), (5.404, 0.12, 0.18), (8.933, 0.05, 0.10)]

    def strike(f, dur, tau):
        partials = [(f * r, a, tau * t) for r, a, t in bar]
        return synth(dur, partials, gate(0.002, 0.08))
    A5, Cs6, E6, A6 = 880.0, 1108.73, 1318.51, 1760.0
    return {
        "tick": strike(E6, 0.28, 0.07),
        "work": strike(A6, 1.0, 0.35),
        "rest": strike(A5, 1.2, 0.45),
        "finish": seq(
            (0.00, strike(A5, 0.6, 0.35)),
            (0.13, strike(Cs6, 0.6, 0.35)),
            (0.26, strike(E6, 0.6, 0.35)),
            (0.39, strike(A6, 1.4, 0.5)),
        ),
    }


def digital():
    """Short high pips. Only the first few square-wave harmonics, so they cut through without hiss."""
    def pip(f, dur):
        partials = [(f, 1.0, None), (3 * f, 1 / 3, None), (5 * f, 1 / 5, None)]
        return synth(dur, partials, gate(0.003, 0.008))
    hi, mid, lo = 3200, 2200, 1650
    return {
        "tick": pip(2730, 0.06),
        "work": seq((0.0, pip(hi, 0.07)), (0.12, pip(hi, 0.07))),
        "rest": seq((0.0, pip(mid, 0.07)), (0.12, pip(lo, 0.16))),
        "finish": seq(*[(t, pip(hi, 0.06)) for t in (0.0, 0.1, 0.2, 0.3, 0.55, 0.65, 0.75, 0.85)]),
    }


def wood():
    """Woodblock knock: a few fast-decaying modes plus a tiny burst of filtered noise for the attack."""
    rng = random.Random(7)

    def knock(f, dur=0.25):
        body = synth(dur, [(f, 1.0, 0.045), (f * 2.57, 0.5, 0.02), (f * 4.1, 0.25, 0.012)], gate(0.0008, 0.02))
        # click: one-pole low-passed noise, a few milliseconds long
        lp, y = 0.35, 0.0
        n = len(body)
        for i in range(min(n, int(SR * 0.012))):
            y += lp * (rng.uniform(-1, 1) - y)
            body[i] += 0.5 * y * math.exp(-i / (SR * 0.0025))
        return body
    return {
        "tick": knock(1100),
        "work": seq((0.0, knock(1300)), (0.11, knock(1300))),
        "rest": seq((0.0, knock(800)), (0.14, knock(560, 0.3))),
        "finish": seq((0.0, knock(700)), (0.12, knock(880)), (0.24, knock(1050)), (0.36, knock(1300)), (0.6, knock(1300, 0.3))),
    }


# id -> (builder, loudness trim). Sines and short decaying sounds read quieter than a
# held square wave at the same RMS, so they get a little extra.
PACKS = {
    "classic": (classic, 1.0),
    "soft": (soft, 1.3),
    "bell": (bell, 1.4),
    "digital": (digital, 1.0),
    "wood": (wood, 1.6),
}


def main():
    for pack_id, (build, trim) in PACKS.items():
        sounds = build()
        for name, samples in sounds.items():
            out = normalize(samples, trim)
            write_wav(os.path.join(ASSETS, pack_id, name + ".wav"), out)
            print(f"{pack_id:8s} {name:7s} {len(out) / SR:5.2f}s  peak {max(abs(v) for v in out):.2f}")

    # before / after comparison, same loudness, so only the quality differs
    before = old_set()
    after = classic()
    for name in before:
        write_wav(os.path.join(COMPARE, f"before_{name}.wav"), before[name])
        write_wav(os.path.join(COMPARE, f"after_{name}.wav"), normalize(after[name]))
    print("comparison files ->", COMPARE)


if __name__ == "__main__":
    main()
