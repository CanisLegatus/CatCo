#!/usr/bin/env python3
"""Render CatCo's bundled UK English clips using local eSpeak NG and FFmpeg."""

import re
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "android/app/src/main"
SOURCE = MAIN / "java/com/catco/app/learning/Academia.kt"
OUTPUT = MAIN / "assets/academy_audio"


def main():
    text = SOURCE.read_text()
    units = re.findall(r'UnitLesson\("([a-z]+)", [^\n]+listOf\((.*?)\n        \)\)', text, re.S)
    if not units:
        raise ValueError("No lesson units found")
    OUTPUT.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory() as temporary:
        wave = Path(temporary) / "clip.wav"
        for unit, body in units:
            entries = re.findall(r'LessonWord\("([^"]+)", "[^"]+", "[^"]+", "([^"]+)", "[^"]+"\)', body)
            if len(entries) != body.count("LessonWord("):
                raise ValueError(f"Incomplete lesson content: {unit}")
            for index, (word, sentence) in enumerate(entries):
                for kind, phrase in (("word", word), ("sentence", sentence)):
                    path = OUTPUT / f"{unit}_{index}_{kind}.mp3"
                    subprocess.run(["espeak-ng", "-v", "en-gb", "-s", "145", "-w", wave, phrase], check=True)
                    subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", wave,
                                    "-q:a", "5", path], check=True)


if __name__ == "__main__":
    main()
