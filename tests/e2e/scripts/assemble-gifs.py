#!/usr/bin/env python3
"""Assemble deterministic documentation GIFs from Playwright PNG frames.

The input frames are captured by generate-assets.mjs at a fixed viewport. No timestamps, random
seeds, or machine-dependent metadata are written, so the same frames produce identical bytes.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError as error:  # pragma: no cover - dependency is installed by CI
    print("Pillow is required to assemble documentation GIFs", file=sys.stderr)
    raise SystemExit(2) from error

COLOR_COUNT = 64
LOOP_FOREVER = 0
DISPOSAL_KEEP = 2


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--frames", type=Path, required=True, help="directory of numbered PNG frames")
    parser.add_argument("--output", type=Path, required=True, help="destination GIF path")
    parser.add_argument("--delay", type=int, default=250, help="frame delay in milliseconds")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    if args.delay < 20 or args.delay > 5000:
        print("delay must be between 20 and 5000 milliseconds", file=sys.stderr)
        return 2
    frames = sorted(args.frames.glob("[0-9][0-9][0-9]-*.png"))
    if len(frames) < 2:
        print("at least two numbered PNG frames are required", file=sys.stderr)
        return 2

    quantized = []
    size = None
    for frame in frames:
        with Image.open(frame) as source:
            image = source.convert("RGB")
            if size is None:
                size = image.size
            elif image.size != size:
                print("all frames must use the same viewport", file=sys.stderr)
                return 2
            quantized.append(
                image.quantize(
                    colors=COLOR_COUNT,
                    method=Image.Quantize.MEDIANCUT,
                    dither=Image.Dither.NONE,
                )
            )

    args.output.parent.mkdir(parents=True, exist_ok=True)
    quantized[0].save(
        args.output,
        format="GIF",
        save_all=True,
        append_images=quantized[1:],
        duration=args.delay,
        loop=LOOP_FOREVER,
        disposal=DISPOSAL_KEEP,
        optimize=False,
    )
    print("assembled {} frames into {}".format(len(frames), args.output))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
