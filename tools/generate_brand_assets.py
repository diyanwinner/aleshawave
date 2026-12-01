"""Extract the official ALESHA symbol and size Android icons without redrawing it."""

from hashlib import sha256
from pathlib import Path
import sys

from PIL import Image, ImageChops, ImageDraw


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "ALESHA_Stacked_09_Royal_Purple.png"
SOURCE_SHA256 = "8133d417194de96d6fe3987484af2681488fb3bceef7a8762470d7498c330d24"
SYMBOL_BOUNDS = (430, 100, 1370, 863)
OBSIDIAN = (11, 14, 20, 255)
RES = ROOT / "app/src/main/res"
APP = ROOT / "app/src/main"


def fit_symbol(symbol: Image.Image, size: int, fraction: float) -> Image.Image:
    extent = round(size * fraction)
    image = symbol.copy()
    image.thumbnail((extent, extent), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (size, size))
    canvas.alpha_composite(image, ((size - image.width) // 2, (size - image.height) // 2))
    return canvas


def legacy_icon(symbol: Image.Image, *, round_icon: bool) -> Image.Image:
    size = 512
    background = Image.new("RGBA", (size, size), OBSIDIAN)
    if round_icon:
        mask = Image.new("L", (size * 4, size * 4))
        ImageDraw.Draw(mask).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
        background.putalpha(mask.resize((size, size), Image.Resampling.LANCZOS))
    background.alpha_composite(fit_symbol(symbol, size, 0.64))
    return background


def main(source_path: Path) -> None:
    source_bytes = source_path.read_bytes()
    actual_sha = sha256(source_bytes).hexdigest()
    if actual_sha != SOURCE_SHA256:
        raise ValueError(f"Unexpected official logo SHA-256: {actual_sha}")

    with Image.open(source_path) as image:
        if image.format != "PNG" or image.mode != "RGBA" or image.size != (1800, 1420):
            raise ValueError("Expected the original 1800x1420 RGBA PNG")
        source = image.copy()

    alpha = source.getchannel("A")
    if alpha.crop((0, 0, source.width, 900)).getbbox() != SYMBOL_BOUNDS:
        raise ValueError("Symbol bounds differ from the inspected official source")
    if alpha.crop((0, SYMBOL_BOUNDS[3], source.width, 940)).getbbox() is not None:
        raise ValueError("The symbol and wordmark are not separated by transparency")

    symbol = source.crop(SYMBOL_BOUNDS)
    if ImageChops.difference(symbol, source.crop(SYMBOL_BOUNDS)).getbbox() is not None:
        raise ValueError("Symbol crop differs from source pixels")

    nodpi = RES / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)
    symbol.save(nodpi / "alesha_symbol.png", format="PNG")

    foreground = fit_symbol(symbol, 432, 0.61)
    foreground.save(nodpi / "ic_launcher_foreground.png", format="PNG")
    monochrome = Image.new("RGBA", foreground.size, (255, 255, 255, 0))
    monochrome.putalpha(foreground.getchannel("A"))
    monochrome.save(nodpi / "ic_launcher_monochrome.png", format="PNG")

    notification = fit_symbol(symbol, 96, 0.78)
    notification_mask = Image.new("RGBA", notification.size, (255, 255, 255, 0))
    notification_mask.putalpha(notification.getchannel("A"))
    notification_mask.save(nodpi / "app_icon.png", format="PNG")

    square = legacy_icon(symbol, round_icon=False)
    circle = legacy_icon(symbol, round_icon=True)
    square.save(APP / "ic_launcher-playstore.png", format="PNG")
    banner = Image.new("RGBA", (320, 180), OBSIDIAN)
    banner_symbol = symbol.copy()
    banner_symbol.thumbnail((160, 140), Image.Resampling.LANCZOS)
    banner.alpha_composite(
        banner_symbol,
        ((banner.width - banner_symbol.width) // 2, (banner.height - banner_symbol.height) // 2)
    )
    banner.save(RES / "mipmap-xhdpi/ic_banner.webp", format="WEBP", lossless=True)
    for density, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                          ("xxhdpi", 144), ("xxxhdpi", 192)]:
        target = RES / f"mipmap-{density}"
        square.resize((size, size), Image.Resampling.LANCZOS).save(
            target / "ic_launcher.webp", format="WEBP", lossless=True
        )
        circle.resize((size, size), Image.Resampling.LANCZOS).save(
            target / "ic_launcher_round.webp", format="WEBP", lossless=True
        )

    print(f"Official source SHA-256: {actual_sha}")
    print(f"Unmodified symbol crop: {SYMBOL_BOUNDS}, {symbol.size}")
    print("Generated adaptive, monochrome, legacy, banner, Play Store, and notification assets")


if __name__ == "__main__":
    main(Path(sys.argv[1]) if len(sys.argv) > 1 else SOURCE)
