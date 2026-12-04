"""Render the original level scores to the game's mono PCM format."""
import argparse
from array import array
from dataclasses import dataclass
import json
import math
from pathlib import Path
import random
import re
import sys
import wave

RATE = 22050
ROOT = Path(__file__).resolve().parents[2]
TAU = 2 * math.pi


@dataclass(frozen=True)
class Voice:
    partials: tuple
    attack: float
    release: float
    decay: float = 0.0
    vibrato: float = 0.0
    noise: float = 0.0
    bend: float = 0.0


VOICES = {
    "ranat": Voice(((1, .75), (3.0, .18), (5.42, .10)), .004, .08, 6.5),
    "ching": Voice(((1, .21), (1.47, .28), (2.17, .17)), .002, .045, 16, noise=.25),
    "gong": Voice(((1, .74), (1.47, .14), (2.07, .12)), .008, .17, 3.3),
    "koto": Voice(((1, .65), (2, .23), (3, .10), (5, .065)), .003, .11, 4.0, bend=.004),
    "shakuhachi": Voice(((1, .73), (2, .12), (3, .13)), .09, .12, .28, .004, .14, -.024),
    "hardingfele": Voice(((1, .63), (2.005, .19), (3, .16), (4.018, .10)), .043, .09, .23, .003, .036),
    "langspil": Voice(((1, .64), (2, .18), (3.013, .12), (5.027, .09)), .10, .22, .22, .0015, .043),
    "brass": Voice(((1, .58), (2, .27), (3, .17), (4, .06)), .033, .085, .46, .002, .008, -.006),
    "tuba": Voice(((1, .76), (2, .23), (3, .05)), .052, .09, .33),
    "street-organ": Voice(((1, .53), (2.002, .26), (3, .21), (4, .045)), .021, .047, .06, .0008),
    "organ-bass": Voice(((1, .8), (2, .15), (4.01, .07)), .035, .065, .05),
    "bansuri": Voice(((1, .8), (2, .11), (3, .075)), .066, .115, .17, .007, .09, -.026),
    "tanpura": Voice(((1, .53), (2, .23), (3, .17), (5.015, .11)), .005, .29, 1.6, .002),
    "bayan": Voice(((1, .78), (1.55, .12), (2.53, .07)), .004, .10, 9.3, bend=.15),
    "dayan": Voice(((1, .55), (2.03, .23), (3.08, .19)), .003, .055, 13, noise=.15),
    "darbuka": Voice(((1, .83), (1.83, .14), (2.54, .09)), .002, .067, 12.5, noise=.16, bend=.096),
    "oud": Voice(((1, .68), (2, .233), (3, .10), (4, .06)), .005, .085, 4.4, bend=.004),
    "riq": Voice(((1, .23), (1.41, .18), (2.38, .11)), .002, .044, 15, noise=.5),
    "mandolin": Voice(((1, .64), (1.003, .22), (2, .19), (3, .13), (5, .035)), .003, .09, 6.5),
    "guitar": Voice(((1, .75), (2, .19), (3, .09), (4, .03)), .006, .09, 4.3),
    "gayageum": Voice(((1, .63), (2.002, .23), (3.02, .16), (4.01, .06)), .007, .13, 3.3, .004, .015, -.021),
    "janggu-low": Voice(((1, .80), (1.57, .16), (2.3, .06)), .003, .08, 9.4, noise=.11, bend=.08),
    "janggu-high": Voice(((1, .42), (1.6, .23), (2.5, .17)), .003, .05, 13, noise=.30),
    "nyckelharpa": Voice(((1, .67), (2, .21), (3.007, .14), (5, .045)), .055, .125, .16, .0045, .025),
    "cavaquinho": Voice(((1, .58), (2.009, .26), (3, .18), (5, .07)), .003, .058, 7.0),
    "surdo": Voice(((1, .89), (1.5, .078), (2.31, .048)), .006, .14, 8.7, bend=.13),
    "pandeiro": Voice(((1, .35), (1.53, .24), (2.31, .085)), .002, .052, 14, noise=.36),
    "koauau": Voice(((1, .80), (2, .06), (3, .07)), .108, .17, .32, .007, .17, -.020),
    "alphorn": Voice(((1, .77), (2, .19), (3, .09), (4, .05)), .092, .15, .19, .002, .015, -.009),
    "accordion": Voice(((1, .60), (2.006, .19), (3, .13), (5, .075)), .042, .077, .15, .001, .012),
    "violin": Voice(((1, .63), (2, .19), (3.003, .17), (4, .07)), .055, .117, .24, .006, .025, -.009),
    "rebana": Voice(((1, .75), (1.58, .16), (2.24, .12)), .004, .061, 12, noise=.16, bend=.07),
}


def add_note(samples, offset, duration, pitch, strength, voice, rng):
    start = round(offset * RATE)
    frames = round(duration * RATE)
    release = max(1, round(voice.release * RATE))
    attack = max(1, round(voice.attack * RATE))
    frequency = 440 * 2 ** ((pitch - 69) / 12)
    phase = 0.0
    breath = 0.0
    for index in range(frames + release):
        time = index / RATE
        taper = min(1.0, index / attack, (frames + release - index - 1) / release)
        envelope = taper * math.exp(-voice.decay * time)
        phase += TAU * frequency / RATE * (
            1 + voice.vibrato * math.sin(TAU * 5.4 * time) + voice.bend * math.exp(-time * 22))
        signal = sum(gain * math.sin(phase * multiplier) for multiplier, gain in voice.partials)
        if voice.noise:
            breath = breath * .57 + rng.uniform(-1, 1) * .43
            signal += breath * voice.noise
        samples[(start + index) % len(samples)] += signal * envelope * strength


def render(score, seed):
    beat = 60.0 / score["bpm"]
    meter = score["beats_per_bar"]
    bars = score["bars"]
    samples = [0.0] * round(RATE * beat * meter * bars)
    if not samples:
        raise ValueError("The score needs at least one frame")
    rng = random.Random(seed)
    for layer in score["layers"]:
        voice = VOICES[layer["voice"]]
        phrases = layer["phrases"]
        if not phrases or bars % len(phrases):
            raise ValueError("Each layer's phrases must tile the loop")
        for bar in range(bars):
            for event in phrases[bar % len(phrases)].split():
                position, pitch, duration, accent = map(float, event.split(":"))
                if not (0 <= position < meter and 15 <= pitch <= 110 and duration > 0 and 0 < accent <= 1):
                    raise ValueError(f"Invalid score event: {event}")
                add_note(samples, (bar * meter + position) * beat, duration * beat,
                         pitch, layer["gain"] * accent, voice, rng)

    # Circular short reflections keep the loop boundary continuous.
    dry = samples[:]
    reflection_a, reflection_b = round(.053 * RATE), round(.109 * RATE)
    for index, value in enumerate(dry):
        samples[index] = value + .16 * dry[(index - reflection_a) % len(dry)] + .075 * dry[(index - reflection_b) % len(dry)]

    peak = max(abs(value) for value in samples)
    if peak == 0:
        raise ValueError("The score renders to silence")
    rms = math.sqrt(sum(value * value for value in samples) / len(samples))
    scale = min(.46 / peak, .105 / rms)
    pcm = array("h", (round(value * scale * 32767) for value in samples))
    if sys.byteorder != "little":
        pcm.byteswap()
    return pcm


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("levels", nargs="*", help="Level IDs such as L01. Default: render every score.")
    args = parser.parse_args()
    scores = Path(__file__).with_name("scores")
    output = ROOT / "resources" / "sounds" / "levels"
    output.mkdir(parents=True, exist_ok=True)
    levels = args.levels or [file.stem for file in sorted(scores.glob("L*.json"))]
    for level in levels:
        if not re.fullmatch(r"L(?:0[1-9]|1[0-5])", level):
            parser.error(f"Invalid level ID: {level}")
        score = json.loads((scores / (level + ".json")).read_text(encoding="utf-8"))
        pcm = render(score, int(level[1:]))
        destination = output / (level.lower() + ".wav")
        with wave.open(str(destination), "wb") as wav:
            wav.setparams((1, 2, RATE, 0, "NONE", ""))
            wav.writeframes(pcm.tobytes())
        print(f"{level}: {len(pcm) / RATE:.2f}s | {score['title']}")


if __name__ == "__main__":
    main()
