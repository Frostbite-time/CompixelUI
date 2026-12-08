#!/usr/bin/env python3
"""
Builds the CompixelModern font shipped by ui-ore:
  - Chakra Petch Medium (SIL OFL 1.1) for Latin, digits, and ASCII symbols
  - IBM Plex Sans SC Medium (SIL OFL 1.1) for CJK and extended Unicode scripts

Usage:
  python tools/build_modern_font.py ChakraPetch-Medium.ttf IBMPlexSansSC-Medium.ttf out.ttf

Requires: fonttools (pip install fonttools)
"""

import sys
from pathlib import Path
from fontTools.merge import Merger
from fontTools.subset import Options as SubsetOptions, Subsetter
from fontTools.ttLib import TTFont


def prepare_primary(path: Path) -> Path:
    font = TTFont(path)
    # Remove signature and optional layout tables that can conflict during merge.
    for tag in ("DSIG", "BASE", "meta", "vhea", "vmtx", "GDEF", "GPOS", "GSUB"):
        if tag in font:
            del font[tag]
    out = path.parent / f".prep_{path.name}"
    font.save(out)
    return out


def prepare_fallback(path: Path, exclude_codepoints: set[int]) -> Path:
    font = TTFont(path)
    cmap = font.getBestCmap() or {}
    keep_unicodes = [cp for cp in cmap.keys() if cp not in exclude_codepoints]

    options = SubsetOptions()
    options.layout_features = []
    options.drop_tables += ["DSIG", "BASE", "meta", "vhea", "vmtx", "GDEF", "GPOS", "GSUB"]
    options.notdef_outline = True
    options.name_IDs = ["*"]

    subsetter = Subsetter(options=options)
    subsetter.populate(unicodes=keep_unicodes)
    subsetter.subset(font)

    out = path.parent / f".prep_{path.name}"
    font.save(out)
    return out


def set_metadata(font: TTFont) -> None:
    # Unified vertical metrics aligned for crisp bilingual Latin + CJK rendering (1000 UPM).
    font["hhea"].ascent = 960
    font["hhea"].descent = -240
    font["hhea"].lineGap = 0

    os2 = font["OS/2"]
    os2.usWeightClass = 500
    os2.sTypoAscender = 940
    os2.sTypoDescender = -260
    os2.sTypoLineGap = 0
    os2.usWinAscent = 1060
    os2.usWinDescent = 320
    # Bit 7 = USE_TYPO_METRICS so Skia/DirectWrite/CoreText agree on vertical rhythm.
    os2.fsSelection = (os2.fsSelection & ~0x0021) | 0x00C0

    # Replace naming records to comply with SIL OFL 1.1 Reserved Font Name rules.
    name_table = font["name"]
    name_table.names = []
    records = {
        0: "Copyright (c) 2018 Cadson Demak (Chakra Petch); Copyright (c) 2017-2024 IBM Corp. (IBM Plex Sans SC).",
        1: "Compixel Modern",
        2: "Regular",
        3: "Compixel Modern 1.0",
        4: "Compixel Modern",
        5: "Version 1.0",
        6: "CompixelModern-Regular",
        13: "This Font Software is licensed under the SIL Open Font License, Version 1.1.",
        14: "https://openfontlicense.org",
    }
    for name_id, value in records.items():
        name_table.setName(value, name_id, 3, 1, 0x0409)
        name_table.setName(value, name_id, 1, 0, 0)


def main() -> None:
    if len(sys.argv) != 4:
        raise SystemExit("usage: build_modern_font.py <ChakraPetch-Medium.ttf> <IBMPlexSansSC-Medium.ttf> <out.ttf>")

    primary_src = Path(sys.argv[1]).resolve()
    fallback_src = Path(sys.argv[2]).resolve()
    out_path = Path(sys.argv[3]).resolve()

    primary_font = TTFont(primary_src)
    primary_cps = set((primary_font.getBestCmap() or {}).keys())
    primary_font.close()

    prep_primary = prepare_primary(primary_src)
    prep_fallback = prepare_fallback(fallback_src, primary_cps)

    try:
        merger = Merger()
        merged = merger.merge([str(prep_primary), str(prep_fallback)])
        set_metadata(merged)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        merged.save(out_path)
        cmap_count = len(merged.getBestCmap() or {})
        glyph_count = len(merged.getGlyphOrder())
        size_mb = out_path.stat().st_size / (1024 * 1024)
        print(f"Built {out_path.name}: {size_mb:.2f} MB, {glyph_count:,} glyphs, {cmap_count:,} codepoints")
    finally:
        for p in (prep_primary, prep_fallback):
            if p.exists():
                p.unlink()


if __name__ == "__main__":
    main()
