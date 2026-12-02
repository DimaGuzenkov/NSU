import numpy as np
import matplotlib.pyplot as plt
from scipy.fft import fft, fftshift
from scipy.signal import find_peaks

# ------------------------------------------------------------
# Параметры
# ------------------------------------------------------------
N = 64                # Длина оконной функции
N_fft = 8192          # Длина БПФ для гладкой АЧХ окна
N_signal_fft = 2048   # Длина БПФ для спектров сигналов
fs = 1.0              # Нормированная частота дискретизации

# ------------------------------------------------------------
# Реализация оконных функций (вручную)
# ------------------------------------------------------------
def rect_window(N):
    """Прямоугольное окно"""
    return np.ones(N)

def hann_window(N):
    """Окно Ханна (Hanning)"""
    n = np.arange(N)
    return 0.5 * (1 - np.cos(2 * np.pi * n / (N - 1)))

def hamming_window(N):
    """Окно Хэмминга"""
    n = np.arange(N)
    return 0.54 - 0.46 * np.cos(2 * np.pi * n / (N - 1))

def blackman_window(N):
    """Окно Блэкмана (трёхчленное)"""
    n = np.arange(N)
    a0 = 0.42
    a1 = 0.5
    a2 = 0.08
    return a0 - a1 * np.cos(2 * np.pi * n / (N - 1)) + a2 * np.cos(4 * np.pi * n / (N - 1))

# Словарь окон
windows = {
    'Rectangular': rect_window(N),
    'Hann': hann_window(N),
    'Hamming': hamming_window(N),
    'Blackman': blackman_window(N)
}

# ------------------------------------------------------------
# Функция для расчёта АЧХ и ФЧХ окна
# ------------------------------------------------------------
def window_response(window, n_fft):
    """Возвращает (mag_dB, phase, freqs) для положительных частот"""
    padded = np.concatenate((window, np.zeros(n_fft - len(window))))
    centered = fftshift(padded)           # центрируем окно для нулевой фазы
    W = fft(centered, n_fft)
    W = fftshift(W)
    n_pos = n_fft // 2 + 1
    W_pos = W[n_fft // 2 - 1 : n_fft // 2 + n_pos]
    W_norm = W_pos / np.max(np.abs(W_pos))
    mag_dB = 20 * np.log10(np.abs(W_norm) + 1e-12)
    phase = np.angle(W_norm)
    freqs = np.linspace(0, 0.5, n_pos)
    return mag_dB, phase, freqs

# Хранение АЧХ и ФЧХ для каждого окна
responses = {}
for name, win in windows.items():
    mag, phase, freqs = window_response(win, N_fft)
    responses[name] = (mag, phase, freqs)

# ------------------------------------------------------------
# Построение АЧХ окон (каждое окно на своём подграфике 2x2)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()

for idx, (name, (mag, _, freqs)) in enumerate(responses.items()):
    ax = axes[idx]
    ax.plot(freqs, mag)
    ax.set_title(f'АЧХ окна {name}')
    ax.set_xlabel('Нормированная частота')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-140, 5)
    ax.set_xlim(0, 0.5)

plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Построение ФЧХ окон (каждое окно на своём подграфике)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()

for idx, (name, (_, phase, freqs)) in enumerate(responses.items()):
    ax = axes[idx]
    ax.plot(freqs, phase)
    ax.set_title(f'ФЧХ окна {name}')
    ax.set_xlabel('Нормированная частота')
    ax.set_ylabel('Фаза (радианы)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-np.pi, np.pi)

plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Измерение параметров окон
# ------------------------------------------------------------
def main_lobe_width_3dB(mag_dB, freqs):
    idx = np.where(mag_dB <= -3)[0]
    if len(idx) > 0:
        f_cross = freqs[idx[0]]
        return 2 * f_cross
    return np.nan

def max_sidelobe_level(mag_dB, freqs, main_lobe_idx_thresh=15):
    peaks, _ = find_peaks(mag_dB, height=-100)
    main_peak = np.argmax(mag_dB)
    sidelobe_peaks = [p for p in peaks if p > main_peak + main_lobe_idx_thresh]
    if not sidelobe_peaks:
        return -np.inf
    return np.max(mag_dB[sidelobe_peaks])

print("\nПараметры окон (N = {}):".format(N))
print("{:<15} {:<25} {:<25}".format("Окно", "Ширина гл. леп. -3dB", "Макс. ур. бок. леп. (дБ)"))
for name, (mag, _, freqs) in responses.items():
    width = main_lobe_width_3dB(mag, freqs)
    sidelobe = max_sidelobe_level(mag, freqs)
    print("{:<15} {:<25.4f} {:<25.2f}".format(name, width, sidelobe))

# ------------------------------------------------------------
# Моделирование сигналов
# ------------------------------------------------------------
t = np.arange(N) / fs
f1 = 0.2
f2 = 0.25

x_single = np.sin(2 * np.pi * f1 * t)          # Одна синусоида
x_dual = np.sin(2 * np.pi * f1 * t) + 0.01 * np.sin(2 * np.pi * f2 * t)  # Две близкие

def compute_signal_spectrum(x, window, n_fft):
    xw = x * window
    padded = np.concatenate((xw, np.zeros(n_fft - len(xw))))
    X = fft(padded)
    X = fftshift(X)
    n_pos = n_fft // 2 + 1
    X_pos = X[n_fft // 2 - 1 : n_fft // 2 + n_pos]
    mag_dB = 20 * np.log10(np.abs(X_pos) + 1e-12)
    mag_dB -= np.max(mag_dB)  # нормировка
    freqs = np.linspace(0, 0.5, n_pos)
    return freqs, mag_dB

# ------------------------------------------------------------
# Спектры для однотонального сигнала (отдельные подграфики)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()

for idx, (name, win) in enumerate(windows.items()):
    ax = axes[idx]
    freqs, mag = compute_signal_spectrum(x_single, win, N_signal_fft)
    ax.plot(freqs, mag)
    ax.set_title(f'Окно {name}')
    ax.set_xlabel('Нормированная частота')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-80, 5)
    ax.set_xlim(0, 0.5)

plt.suptitle('Спектр гармонического сигнала (f = 0.2)')
plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Спектры для двухтонального сигнала (отдельные подграфики)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()

for idx, (name, win) in enumerate(windows.items()):
    ax = axes[idx]
    freqs, mag = compute_signal_spectrum(x_dual, win, N_signal_fft)
    ax.plot(freqs, mag)
    ax.set_title(f'Окно {name}')
    ax.set_xlabel('Нормированная частота')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-80, 5)
    ax.set_xlim(0.1, 0.35)   # фокус на область двух пиков
    ax.axvline(f1, color='red', linestyle='--', alpha=0.5, label=f'f1={f1}')
    ax.axvline(f2, color='green', linestyle='--', alpha=0.5, label=f'f2={f2}')
    ax.legend()

plt.suptitle('Спектр сигнала из двух близких синусоид (0.2 и 0.25)')
plt.tight_layout()
plt.show()