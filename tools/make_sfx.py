"""Synthesizes every sound and both music loops for Mullet Over.

Run:  python tools/make_sfx.py
Writes 22050 Hz mono 16-bit WAVs into assets/sfx and assets/music.
Drop in your own WAV with the same file name to replace any of them.
"""
import os
import numpy as np
from scipy.io import wavfile

SR = 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
rng = np.random.default_rng(7)


def t(d):
    return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=0.1):
    e = np.ones(n)
    na, nr = int(SR * a), int(SR * r)
    if na: e[:na] = np.linspace(0, 1, na)
    if nr: e[-nr:] *= np.linspace(1, 0, nr)
    return e


def sweep(f0, f1, d, wave="sine"):
    tt = t(d)
    f = np.linspace(f0, f1, len(tt))
    ph = 2 * np.pi * np.cumsum(f) / SR
    if wave == "square": return np.sign(np.sin(ph))
    if wave == "tri": return 2 / np.pi * np.arcsin(np.sin(ph))
    return np.sin(ph)


def noise(d):
    return rng.uniform(-1, 1, int(SR * d))


def lowpass(x, k):
    return np.convolve(x, np.ones(k) / k, mode="same")


def save(folder, name, x, vol=0.8):
    x = np.asarray(x, dtype=float)
    m = np.max(np.abs(x)) or 1
    x = x / m * vol
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    wavfile.write(os.path.join(ROOT, folder, name + ".wav"), SR, (x * 32767).astype(np.int16))


def cat(*parts):
    return np.concatenate(parts)


def tone(f, d, wave="sine", a=0.005, r=0.05):
    s = sweep(f, f, d, wave)
    return s * env(len(s), a, r)


S = "sfx"
# --- fishing ---
save(S, "splash", lowpass(noise(0.35), 6) * np.exp(-t(0.35) * 9) + 0.4 * sweep(500, 150, 0.35) * np.exp(-t(0.35) * 12))
save(S, "bite", sweep(300, 900, 0.08) * env(int(SR * .08), .002, .03))          # fish bites the worm
save(S, "reel", cat(*[tone(1400 + 80 * (i % 2), 0.02, "square", .001, .01) * 0.4 for i in range(6)]), 0.4)
save(S, "bank", cat(tone(988, 0.07, "tri"), tone(1319, 0.18, "tri", r=.15)))      # fish into the bucket
save(S, "chomp", cat(lowpass(noise(0.06), 3), np.zeros(800), lowpass(noise(0.09), 3)) * 1.0)
save(S, "zap", (np.sign(np.sin(2 * np.pi * 60 * t(0.45))) * 0.5 + noise(0.45) * 0.6) * np.exp(-t(0.45) * 4))
save(S, "snip", cat(sweep(3000, 1800, 0.03, "square") * .5, np.zeros(600), sweep(3200, 2000, 0.04, "square") * .5))
save(S, "bonk", sweep(220, 90, 0.18) * np.exp(-t(0.18) * 14) + lowpass(noise(0.18), 4) * 0.3 * np.exp(-t(0.18) * 30))
save(S, "thud", sweep(120, 60, 0.2) * np.exp(-t(0.2) * 12))
save(S, "worms", cat(tone(660, .06), tone(880, .06), tone(1100, .1, r=.08)))
save(S, "powerup", sweep(400, 1600, 0.35, "tri") * env(int(SR * .35), .01, .1) + 0.3 * sweep(800, 3200, .35) * env(int(SR * .35), .01, .1))
save(S, "lose_worm", sweep(500, 200, 0.35, "tri") * env(int(SR * .35), .01, .1))
save(S, "fish_lost", sweep(700, 300, 0.2) * env(int(SR * .2)))
save(S, "mullet", cat(*[tone(f, .12, "tri") for f in [523, 659, 784, 1047]], tone(1047, .5, "tri", r=.4)))
save(S, "mullet_appear", sweep(80, 60, 1.0, "square") * 0.4 * env(SR, .1, .4) + lowpass(noise(1.0), 30) * 0.5)
save(S, "gameover", cat(tone(392, .2, "tri"), tone(330, .2, "tri"), tone(262, .5, "tri", r=.4)))
save(S, "bubble", sweep(400, 1200, 0.06) * env(int(SR * .06), .002, .03), 0.5)
# --- scouting / ice ---
save(S, "step", lowpass(noise(0.07), 8) * np.exp(-t(0.07) * 40), 0.5)
save(S, "ping", tone(1760, 0.35, a=.002, r=.33) + 0.3 * tone(3520, .35, a=.002, r=.33), 0.6)
save(S, "chip", lowpass(noise(0.08), 2) * np.exp(-t(0.08) * 50) + 0.5 * tone(2600, .08, a=.001, r=.07), 0.7)
save(S, "chip_miss", lowpass(noise(0.1), 12) * np.exp(-t(0.1) * 30), 0.5)
save(S, "crack", cat(*[lowpass(noise(0.03), 2) * np.exp(-t(.03) * 80) for _ in range(5)]))
save(S, "break", lowpass(noise(0.6), 3) * np.exp(-t(0.6) * 5) + 0.5 * sweep(300, 80, .6) * np.exp(-t(.6) * 6))
save(S, "click", tone(1200, 0.03, "square", .001, .02), 0.4)
save(S, "coin", cat(tone(1568, .05, "square"), tone(2093, .12, "square", r=.1)), 0.4)

# --- music: bouncy two-part loops in the spirit of an early-2000s Flash minigame ---
def note(f, d, wave="tri", vol=1.0):
    if f == 0: return np.zeros(int(SR * d))
    s = sweep(f, f, d, wave)
    return s * env(len(s), .005, min(.08, d * .6)) * vol


def bass(f, d):
    return note(f, d, "sine", 0.9) + note(f * 2, d, "tri", 0.2)


def music(bpm, mel, bas, reps, drums=True):
    b = 60 / bpm / 2  # eighth note
    m = cat(*[note(f, b * l, "square", .22) + note(f, b * l, "tri", .4) for f, l in mel])
    bb = cat(*[bass(f, b * l) for f, l in bas])
    n = min(len(m), len(bb))
    x = m[:n] + bb[:n]
    if drums:
        k = np.zeros(n)
        step = int(SR * b)
        for i in range(0, n - step, step):
            beat = (i // step) % 4
            if beat == 0: k[i:i + 2000] += sweep(150, 50, 2000 / SR) * np.exp(-np.arange(2000) / 400)
            if beat == 2: k[i:i + 1500] += lowpass(noise(1500 / SR), 2) * 0.35 * np.exp(-np.arange(1500) / 250)
            k[i:i + 400] += noise(400 / SR) * 0.08 * np.exp(-np.arange(400) / 80)
        x = x + k
    return np.tile(x, reps)


C4, D4, E4, F4, G4, A4, B4 = 262, 294, 330, 349, 392, 440, 494
C5, D5, E5, F5, G5, A5 = 523, 587, 659, 698, 784, 880
C3, D3, E3, F3, G3, A3, B3 = 131, 147, 165, 175, 196, 220, 247

play_mel = [(E5, 1), (G5, 1), (E5, 1), (C5, 1), (D5, 2), (G4, 2), (C5, 1), (E5, 1), (D5, 1), (C5, 1), (A4, 2), (0, 2),
            (F5, 1), (A5, 1), (F5, 1), (D5, 1), (E5, 2), (C5, 2), (D5, 1), (E5, 1), (F5, 1), (D5, 1), (G5, 3), (0, 1)]
play_bas = [(C3, 2), (G3, 2), (C3, 2), (G3, 2), (A3, 2), (E3, 2), (A3, 2), (E3, 2),
            (F3, 2), (C4, 2), (F3, 2), (C4, 2), (G3, 2), (D3, 2), (G3, 2), (B3, 2)]
save("music", "play", music(132, play_mel, play_bas, 4), 0.55)

menu_mel = [(C5, 2), (E5, 2), (G5, 3), (E5, 1), (F5, 2), (D5, 2), (B4, 4), (A4, 2), (C5, 2), (E5, 3), (D5, 1),
            (C5, 2), (B4, 2), (C5, 4)]
menu_bas = [(C3, 4), (E3, 4), (F3, 4), (G3, 4), (A3, 4), (E3, 4), (F3, 2), (G3, 2), (C3, 4)]
save("music", "menu", music(100, menu_mel, menu_bas, 4, drums=False), 0.5)

scout_mel = [(G4, 2), (0, 1), (C5, 1), (B4, 2), (G4, 2), (A4, 2), (0, 1), (F4, 1), (E4, 4),
             (G4, 2), (0, 1), (D5, 1), (C5, 2), (A4, 2), (B4, 3), (0, 1), (G4, 4)]
scout_bas = [(C3, 4), (E3, 4), (F3, 4), (C3, 4), (A3, 4), (F3, 4), (G3, 4), (G3, 4)]
save("music", "scout", music(112, scout_mel, scout_bas, 4), 0.5)
print("wrote sounds to", os.path.abspath(ROOT))
