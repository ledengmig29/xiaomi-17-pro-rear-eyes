"""Render the native-video-wallpaper alternative from the bundled eye sprites."""
import math
from pathlib import Path
import subprocess
import tempfile

import imageio_ffmpeg
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent
WIDTH, HEIGHT, FPS, FRAMES = 904, 572, 25, 144
PERIOD = FRAMES / FPS
CENTERS = [(462.8, 128.5), (669.5, 108.5), (471.8, 292.6), (685.1, 277.1)]


def pulse(t, center, half_width):
    distance = abs(t - center) / half_width
    return (1 + math.cos(math.pi * distance)) / 2 if distance < 1 else 0


def frame(t, background, sprites):
    phase = 2 * math.pi * t / PERIOD
    glance = pulse(t, 1.38, .85) - .85 * pulse(t, 3.9, .82)
    blink = pulse(t, 2.1, .145)
    wink = pulse(t, 4.25, .255)
    lift = pulse(t, 1.36, .65)
    result = background.copy()
    for i, (sprite, (x, y)) in enumerate(zip(sprites, CENTERS)):
        brow = i < 2
        left = i % 2 == 0
        dy = 1.3 * math.sin(phase) + .55 * math.sin(2 * phase)
        dx = glance * (4 if brow else 8)
        angle = glance * (2.2 if left else 1.6)
        height = 1 + .012 * math.sin(phase)
        side_wink = 0 if left else wink
        if brow:
            dy += -lift * (12 if left else 4) + 3 * blink + 7 * side_wink
            angle += lift * (4 if left else -1.5)
        else:
            height *= 1 - .94 * max(blink, side_wink)
            dy += 2 * (blink + side_wink)
        size = (round(sprite.width * (1 + .009 * math.sin(phase))), max(1, round(sprite.height * height)))
        part = sprite.resize(size, Image.Resampling.LANCZOS)
        if abs(angle) > .05:
            part = part.rotate(angle, Image.Resampling.BICUBIC, expand=True)
        result.alpha_composite(part, (round(x + dx - part.width / 2), round(y + dy - part.height / 2)))
    return result.convert("RGB")


def render():
    sprites = []
    for i in range(4):
        with Image.open(ROOT / "assets" / f"face{i}.png") as image:
            sprites.append(image.convert("RGBA"))
    yy, xx = np.ogrid[:HEIGHT, :WIDTH]
    glow = np.exp(-1.18 * (((xx - WIDTH * .637) / (WIDTH * .145)) ** 2 +
                           ((yy - HEIGHT * .502) / (HEIGHT * .33)) ** 2))
    background = Image.fromarray(np.uint8(glow[:, :, None] * np.array([23, 26, 28]))).convert("RGBA")
    start = frame(0, background, sprites).tobytes()
    assert frame(PERIOD, background, sprites).tobytes() == start
    assert frame(2.1, background, sprites).tobytes() != start
    output = ROOT / "build" / "RearEyes-17Pro.mp4"
    output.parent.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        video = Path(tmp) / output.name
        command = [imageio_ffmpeg.get_ffmpeg_exe(), "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24",
                   "-s", f"{WIDTH}x{HEIGHT}", "-r", str(FPS), "-i", "-", "-an", "-c:v", "libx264",
                   "-preset", "fast", "-crf", "16", "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(video)]
        with subprocess.Popen(command, stdin=subprocess.PIPE) as process:
            with process.stdin as pipe:
                for n in range(FRAMES):
                    pipe.write(frame(n / FPS, background, sprites).tobytes())
            if process.wait():
                raise RuntimeError("FFmpeg could not encode the wallpaper.")
        video.replace(output)
    print(output)


if __name__ == "__main__":
    render()
