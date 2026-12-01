#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Coffre à cadrans, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est Bako, le scarabée serrurier (le même dessin que dans le jeu, voir
ui/components/Mascot.kt), en laiton sur le bleu roi du jeu : pas de texte, lisible à 48 px.
La variante de saison (fin d'année) lui met un bonnet et fait tomber la neige.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#3B2314"
INK_SOFT = "#66493A"
PAPER = "#FFFCF6"
BRASS = "#D9A441"
BRASS_DEEP = "#9A6A18"
GOLD = "#FFD45C"
ACTION = "#2F5BD3"
ACTION_LIGHT = "#5B82EB"
RED = "#C63D2F"


def bako(saison: bool = False) -> str:
    """Bako dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse)."""
    legs = ""
    for side in (-1, 1):
        def x(v: float) -> float:
            return 50 + side * v
        legs += (
            f'<path d="M{x(16)} 52L{x(30)} 48L{x(36)} 56M{x(20)} 64L{x(34)} 66L{x(38)} 74M{x(18)} 76L{x(30)} 84" '
            f'stroke="{INK}" stroke-width="3.4" fill="none" stroke-linecap="round" stroke-linejoin="round"/>'
        )
    rivets = "".join(
        f'<circle cx="{cx}" cy="{cy}" r="2.8" fill="{BRASS_DEEP}"/><circle cx="{cx - 0.6}" cy="{cy - 0.6}" r="1.2" fill="{GOLD}"/>'
        for cx, cy in ((39, 60), (61, 60), (41, 75), (59, 75))
    )
    antennae = "" if saison else "".join(
        f'<path d="M{50 + side * 5} 22Q{50 + side * 6} 8 {50 + side * 16} 6" stroke="{INK}" stroke-width="2.6" fill="none" '
        f'stroke-linecap="round"/><circle cx="{50 + side * 16}" cy="6" r="3.4" fill="{BRASS}"/>'
        for side in (-1, 1)
    )
    eyes = "".join(
        f'<circle cx="{x}" cy="32" r="5.8" fill="{PAPER}"/><circle cx="{x}" cy="32.5" r="2.8" fill="{INK}"/>'
        f'<circle cx="{x - 1}" cy="31.2" r="1" fill="#fff"/>'
        for x in (43, 57)
    )
    hat = ""
    if saison:
        hat = (
            f'<path d="M35 25Q42 4 68 9Q61 15 64 25Z" fill="{RED}"/>'
            f'<rect x="33" y="21" width="34" height="7" rx="3.5" fill="{PAPER}"/>'
            f'<circle cx="68" cy="9" r="4.2" fill="{PAPER}"/>'
        )
    return (
        '<ellipse cx="50" cy="92" rx="32" ry="4" fill="#120A30" opacity=".25"/>'
        + legs
        + f'<ellipse cx="50" cy="64" rx="25" ry="26" fill="{BRASS_DEEP}"/>'
        f'<ellipse cx="50" cy="64" rx="22.5" ry="23.5" fill="{BRASS}"/>'
        f'<ellipse cx="37.5" cy="49" rx="5.5" ry="3" fill="{GOLD}" opacity=".7"/>'
        f'<path d="M50 44V87" stroke="{BRASS_DEEP}" stroke-width="2.2" stroke-linecap="round"/>'
        + rivets
        + antennae
        + f'<circle cx="50" cy="34" r="17" fill="{INK}"/><ellipse cx="45" cy="23.5" rx="5" ry="2.5" fill="{INK_SOFT}"/>'
        + eyes
        + f'<path d="M44 40Q50 46 56 40" stroke="{PAPER}" stroke-width="2.4" fill="none" stroke-linecap="round"/>'
        + hat
    )


def neige() -> str:
    """Flocons de la variante de saison, sur le fond."""
    flakes = ((14, 18, 2.2), (84, 30, 1.8), (22, 62, 1.6), (86, 70, 2.4), (12, 86, 1.8), (76, 12, 1.5), (30, 8, 1.4))
    return "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" opacity=".85"/>' for x, y, r in flakes)


def fond(shape: str) -> str:
    """Fond bleu roi en dégradé, avec un halo plus clair derrière Bako."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Bako centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{bako(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + (neige() if saison else "") + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Bako dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Bako seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
