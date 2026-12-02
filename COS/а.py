import numpy as np
import matplotlib.pyplot as plt

# Функции для каждого набора
def func1(x):
    # точки: (0,0.63), (1.5,0.52), (3,0.51)
    a = 0.121
    b = -np.log(11) / 1.5   # ≈ -1.5986
    c = 0.509
    return a * np.exp(b * x) + c

def func2(x):
    # точки: (0,8.75), (1.5,10.09), (3,15.05)
    a = 4489 / 9050          # ≈ 0.496022
    b = np.log(248/67) / 1.5 # ≈ 0.87222
    c = 149397 / 18100       # ≈ 8.25398
    return 2.1*x + 8.75

def func3(x):
    # точки: (0,1.3), (1.5,0.76), (3,0.63)
    a = 729 / 1025           # ≈ 0.71122
    b = np.log(13/54) / 1.5  # ≈ -0.9487
    c = 1207 / 2050          # ≈ 0.58878
    return a * np.exp(b * x) + c

def func4(x):
    # парабола через (0,9.2), (1.5,8.73), (3,9.61)
    # y = 0.3*x^2 - 0.763333...*x + 9.2
    A = 0.3
    B = -229 / 300           # = -0.763333...
    C = 9.2
    return 0.136*x+9.2

# Точки
points = [
    ([0, 1.5, 3], [0.63, 0.52, 0.51]),
    ([0, 1.5, 3], [8.75, 10.09, 15.05]),
    ([0, 1.5, 3], [1.3, 0.76, 0.63]),
    ([0, 1.5, 3], [9.2, 8.73, 9.61])
]
funcs = [func1, func2, func3, func4]
titles = [
    'К1',
    'Ти1',
    'К2',
    'Ти2'
]

# Построение
fig, axes = plt.subplots(2, 2, figsize=(10, 8))
axes = axes.flatten()

for i, ax in enumerate(axes):
    x_vals = np.linspace(-0.5, 3.5, 200)
    y_vals = funcs[i](x_vals)
    ax.plot(x_vals, y_vals, 'b-', label='Аппроксимация')
    ax.plot(points[i][0], points[i][1], 'ro', label='Исходные точки')
    ax.set_title(titles[i])
    ax.grid(True)
    ax.legend()

plt.tight_layout()
plt.show()