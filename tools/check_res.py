"""Validate the converted 1.21.1 resource pack. Run from the project root."""
import glob
import json
import os

R = "src/main/resources"
A = R + "/assets/sandevistan"


def load(path):
    with open(path, encoding="utf-8-sig") as f:
        return json.load(f)


errors = []
for path in glob.glob(R + "/**/*.json", recursive=True):
    try:
        load(path)
    except Exception as exc:  # noqa: BLE001 - report every broken resource
        errors.append((path, str(exc)))
print("JSON errors:", errors)

models = glob.glob(A + "/models/**/*.json", recursive=True)
print("models:", len(models))
for path in models:
    model = load(path)
    parent = model.get("parent")
    if isinstance(parent, str) and parent.startswith("sandevistan:"):
        rel = parent.split(":", 1)[1]
        if not os.path.exists(f"{A}/models/{rel}.json"):
            errors.append((path, f"missing parent {parent}"))
    for texture in model.get("textures", {}).values():
        if isinstance(texture, str) and texture.startswith("sandevistan:"):
            rel = texture.split(":", 1)[1]
            if not os.path.exists(f"{A}/textures/{rel}.png"):
                errors.append((path, f"missing texture {texture}"))

item_models = glob.glob(A + "/models/item/*.json")
print("item models:", len(item_models))
print("legacy items/ directory present:", os.path.isdir(A + "/items"))

sounds = load(A + "/sounds.json")
used = set()
for event, entry in sounds.items():
    for sound in entry["sounds"]:
        data = {"name": sound} if isinstance(sound, str) else sound
        if data.get("type") == "event":
            continue
        name = data["name"]
        if name.startswith("sandevistan:"):
            rel = name.split(":", 1)[1]
            used.add(rel)
            if not os.path.exists(f"{A}/sounds/{rel}.ogg"):
                errors.append((event, f"missing ogg {name}"))
ogg = {p[len(A) + len("/sounds/"):-4] for p in glob.glob(A + "/sounds/**/*.ogg", recursive=True)}
print("sound events:", len(sounds), "ogg files:", len(ogg), "unused ogg:", sorted(ogg - used))

en = load(A + "/lang/en_us.json")
ru = load(A + "/lang/ru_ru.json")
print("lang keys:", len(en), len(ru))
for item_model in item_models:
    item_id = os.path.basename(item_model)[:-5]
    if f"item.sandevistan.{item_id}" not in en and f"block.sandevistan.{item_id}" not in en:
        # A few item models are internal parents, not registered item ids.
        if not any(item_id.endswith(suffix) for suffix in ("_geo", "_glow", "_base", "_barrel", "_hatch", "_edge", "_arm")):
            print("  item without translation:", item_id)

print("data json files:", len(glob.glob(R + "/data/**/*.json", recursive=True)))
print("RESULT:", "OK" if not errors else f"{len(errors)} problem(s)")
for problem in errors:
    print("  ", problem)
