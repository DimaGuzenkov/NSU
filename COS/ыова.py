import numpy as np

N_fft = 4096

print("=== БАЗОВАЯ ПРОВЕРКА АРИФМЕТИКИ ===")
a = 0.01
print(f"0.01 = {a}")
b = a * 10
print(f"0.01 * 10 = {b}")
arr = np.array([1.0, 2.0, 3.0])
c = a * arr
print(f"0.01 * [1,2,3] = {c}")
print(f"Ожидается: [0.01, 0.02, 0.03]")
t = np.arange(64) / 1000
x_weak   = np.sin(2*np.pi*150*t) + 0.01 * np.sin(2*np.pi*160*t)
print(x_weak)
X_check = np.fft.fft(x_weak, n=N_fft)
mag_check = np.abs(X_check[:N_fft//2])
print("np.max(mag_check): ", np.max(mag_check), " mag_check: ", mag_check)
mag_db_check = 20 * np.log10(mag_check / np.max(mag_check) + 1e-15)
f_check = np.linspace(0, 1000/2, N_fft//2)
i150c = np.argmin(np.abs(f_check-150))
i160c = np.argmin(np.abs(f_check-160))
print(f"Уровень на 160 Гц: {mag_db_check[i160c]:.2f} дБ (ожидается ~ -40 дБ)")
ratio = 10**(mag_db_check[i160c]/20)
print(f"Фактическое отношение амплитуд: {ratio:.4f} (должно быть 0.0100)")