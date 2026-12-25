"""Fetch the pinned development mods from their publishers on Modrinth (Python 3.9+)."""
import hashlib
from pathlib import Path
import urllib.request

DESTINATION = Path(__file__).resolve().parents[1] / "libs"
BASE = "https://cdn.modrinth.com/data/"
MODS = {
    "gu7yAYhd/versions/1ewzHZYg/cc-tweaked-1.21.1-forge-1.120.2.jar":
        "e8651fe24b384e925e563c9ad077644744474e2e7c0adb8e6d5b4757598dce9f",
    "LNytGWDc/versions/UjX6dr61/create-1.21.1-6.0.10.jar":
        "ef87fe5709f1ba1f5b8bb20a2925b5afb4669e178fd6d8bf10c167759eefe37a",
    "T9PomCSv/versions/fg9dTRz9/sable-neoforge-1.21.1-2.0.6.jar":
        "9c199157843bf953a47dff625fc5bb41c01a90538d35ad18e6996bbcb8a617c2",
    "hNGBYvQN/versions/hwxjOCxE/sable-photomancy-1.0.1.jar":
        "1d0805f537f27ce3160488331755497417514a3dfb30d5ca3fdca1b000e7e920",
    "B1CBVXHX/versions/GxTKOEhs/ldlib2-neoforge-1.21.1-2.2.38.a-all.jar":
        "8aa7d5e6de7960214eb6457c6c9744ad09a3395b62e6bdd87a4e1657086c3163",
}


def main():
    DESTINATION.mkdir(exist_ok=True)
    for path, expected in MODS.items():
        target = DESTINATION / Path(path).name
        if target.exists():
            data = target.read_bytes()
        else:
            request = urllib.request.Request(BASE + path, headers={
                "User-Agent": "xiaolinwqiang/CC-Blueprint-Programs (GitHub build)"
            })
            with urllib.request.urlopen(request, timeout=90) as response:
                data = response.read(64 * 1024 * 1024)
        if hashlib.sha256(data).hexdigest() != expected:
            raise SystemExit(f"Unexpected SHA-256 for {target.name}. Check the local file or upstream download.")
        if not target.exists():
            with target.open("xb") as output:
                output.write(data)
        print(f"Verified {target.name}")


if __name__ == "__main__":
    main()
