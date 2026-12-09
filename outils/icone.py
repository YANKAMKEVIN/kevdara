#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Dara, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Kalo, le calao mascotte, en gros plan (mêmes couleurs que dans le jeu, voir
ui/components/Mascot.kt) : tête noire, œil cerclé de bleu, grand bec jaune et son casque orange, un
pion de terre cuite au bout du bec. Pas de texte, lisible à 48 px. La variante de saison le coiffe
d'un bonnet de fin d'année.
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

INK = "#3B2414"
FEATHER = "#2B2A30"
BELLY = "#F6F1E6"
BEAK = "#F2C230"
BEAK_LINE = "#B8860B"
CASQUE = "#E0632A"
EYE_RING = "#7FB6E0"
US = "#A63E17"
US_LIGHT = "#E08A5E"
ACTION = "#0F7173"
ACTION_LIGHT = "#3A9A9C"
SAND = "#FAF0DC"


def kalo(saison: bool = False) -> str:
    """Le visage de Kalo dans un repère de 100 x 100 : tête, œil, bec, casque et pion tenu au bout du bec."""
    bonnet = ""
    if saison:
        bonnet = (
            '<path d="M10 40Q22 4 60 28L54 38Q34 24 16 46Z" fill="#AE1D24"/>'
            f'<path d="M14 44Q34 24 56 36" stroke="{BELLY}" stroke-width="6" fill="none" stroke-linecap="round"/>'
            f'<circle cx="10" cy="38" r="6" fill="{BELLY}"/>'
        )
    return (
        f'<ellipse cx="40" cy="84" rx="16" ry="8" fill="{BELLY}"/>'
        f'<path d="M48 38Q88 34 97 72Q82 68 50 74Z" fill="{BEAK}"/>'
        f'<path d="M64 56Q82 56 91 66" stroke="{BEAK_LINE}" stroke-width="1.800" fill="none" stroke-linecap="round"/>'
        f'<path d="M46 36Q66 14 90 36Q72 35 52 44Z" fill="{CASQUE}"/>'
        f'<circle cx="38" cy="56" r="30" fill="{FEATHER}"/>'
        f'<circle cx="40" cy="47" r="10" fill="{EYE_RING}"/><circle cx="40" cy="47" r="7" fill="#fff"/>'
        f'<circle cx="41.500" cy="47" r="4" fill="{INK}"/><circle cx="39.500" cy="45" r="1.600" fill="#fff"/>'
        f'<circle cx="90" cy="74" r="8" fill="{US}"/>'
        f'<circle cx="90" cy="74" r="4.600" fill="none" stroke="{US_LIGHT}" stroke-width="1.600"/>'
        + bonnet
    )


def fond(shape: str) -> str:
    """Fond bleu-vert en dégradé, avec un halo clair derrière Kalo."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Kalo centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{kalo(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Kalo dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Kalo seul, dans le disque central du canevas."""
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

LOGO = ROOT / "outils/icone-vitrine.webp"


def logo_vitrine() -> None:
    """L'icône du lanceur (Android, iOS, vitrine) : le logo peint choisi pour la vitrine, en pleine icône.

    Sur Android, il remplit tout le premier plan adaptatif (108 dp) : le lanceur n'en montre que le centre.
    """
    logo = Image.open(LOGO).convert("RGB")
    for name, k in DENSITIES.items():
        out = RES / f"mipmap-{name}/ic_launcher_foreground.webp"
        logo.resize((round(108 * k),) * 2, Image.LANCZOS).save(out, "WEBP", quality=92, method=6)
    logo.resize((1024, 1024), Image.LANCZOS).save(IOS / "AppIcon.appiconset/AppIcon-512@2x.png", "PNG", optimize=True)
    for size in (512, 48):
        logo.resize((size, size), Image.LANCZOS).save(VITRINE / f"icone-{size}.png", "PNG", optimize=True)


if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    rendre(jobs)
    logo_vitrine()
    print(f"{len(jobs)} images écrites")
