import json

with open("C:/Users/Dmitrii/Downloads/BlockChain_Floor_Art.asdf.json") as f:
    data = json.load(f)

root = data["root"]
counts = {}
all_points = []

def walk(node):
    if isinstance(node, dict):
        if len(node) == 1:
            t = list(node.keys())[0]
            counts[t] = counts.get(t, 0) + 1
            body = node[t]
            if t == "Capsule":
                all_points.append(body["point_a"])
                all_points.append(body["point_b"])
            elif t == "Union":
                walk(body["a"])
                walk(body["b"])
            else:
                for v in body.values():
                    walk(v)
        else:
            for v in node.values():
                walk(v)

walk(root)

import numpy as np
pts = np.array(all_points)
print("Типы узлов:", counts)
print(f"Bounding box:")
print(f"  min = {pts.min(axis=0)}")
print(f"  max = {pts.max(axis=0)}")
print(f"  размер = {pts.max(axis=0) - pts.min(axis=0)}")
# print(f"Радиус капсул: {root['Union']['b']['Union']['b']['Union']['b']['Union']['b']['Union']['a']['Capsule']['radius']}")