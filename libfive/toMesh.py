import alice_sdf
import json

# Load an SDF asset
with open("collections/pm-momuspark/Bench_01_Art.asdf.json") as f:
    data = json.load(f)

node = alice_sdf.from_json(json.dumps(data))

# Generate mesh at any resolution
vertices, indices = alice_sdf.to_mesh(node, (-5,-5,-5), (5,5,5), resolution=128)

# Export to GLB for use in any engine
alice_sdf.export_glb(vertices, indices, "bench.glb")