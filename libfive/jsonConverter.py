import json


def parse_node(node):
    if "Capsule" in node:
        cap = node["Capsule"]
        pa = cap["point_a"]
        pb = cap["point_b"]
        r = cap["radius"]
        return f"capsule([{pa[0]}, {pa[1]}, {pa[2]}], [{pb[0]}, {pb[1]}, {pb[2]}], {r})"

    if "Union" in node:
        union = node["Union"]
        a = parse_node(union["a"])
        b = parse_node(union["b"])
        return f"union({a}, {b})"

    raise ValueError(f"Unknown node type: {list(node.keys())[0]}")


with open("C:/Users/Dmitrii/Downloads/BlockChain_Floor_Art.asdf.json") as f:
    data = json.load(f)

root = data["root"]
body = parse_node(root)

script = f'''
import libfive.stdlib as stdlib
from stdlib import union
from libfive.shape import Shape
import math

def capsule(a, b, r):
    ax, ay, az = a
    bx, by, bz = b
    
    dx = bx - ax
    dy = by - ay
    dz = bz - az
    length = math.sqrt(dx*dx + dy*dy + dz*dz)
    mx = (ax + bx) / 2.0
    my = (ay + by) / 2.0
    mz = (az + bz) / 2.0
    
    cyl = stdlib.cylinder_z(r, length, [0, 0, -length/2])
    
    if length > 1e-6:
        nx = dx / length
        ny = dy / length
        nz = dz / length
        angle_x = math.asin(-ny)
        angle_y = math.atan2(nx, nz)
        cyl = stdlib.rotate_x(cyl, angle_x, [0, 0, 0])
        cyl = stdlib.rotate_y(cyl, angle_y, [0, 0, 0])
    
    cyl = stdlib.move(cyl, [mx, my, mz])
    
    sa = stdlib.sphere(r, [ax, ay, az])
    sb = stdlib.sphere(r, [bx, by, bz])
    
    return union(union(cyl, sa), sb)

model = {body}

model
'''

with open("mountain05.py", "w") as f:
    f.write(script)

print("Скрипт создан: mountain05.py")