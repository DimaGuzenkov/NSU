import numpy as np
import matplotlib.pyplot as plt
from scipy import signal
from scipy.fft import fft, fftshift
from scipy.signal import find_peaks

# ============================================================
# Параметры (старые, но с нормированной частотой)
# ============================================================
N = 64                # Длина окна
N_fft = 8192          # Длина БПФ для АЧХ окна (гладкая)
N_signal_fft = 2048   # Длина БПФ для спектров сигналов
fs = 1000             # Частота дискретизации (Гц) – теперь реальная

# Временная сетка для сигналов (длиной N)
t = np.arange(N) / fs

# Частоты сигналов в Гц
f_single = 137
f_eq1 = 150
f_eq2 = 163
f_strong = 150
f_weak = 160
amp_weak = 0.01      # -40 дБ

# Нормированные частоты (для графиков и расчётов)
f_norm_single = f_single / (fs/2)   # 137/500 = 0.274
f_norm_eq1    = f_eq1 / (fs/2)      # 150/500 = 0.3
f_norm_eq2    = f_eq2 / (fs/2)      # 163/500 = 0.326
f_norm_strong = f_strong / (fs/2)   # 0.3
f_norm_weak   = f_weak / (fs/2)     # 160/500 = 0.32

# ============================================================
# Функция расчёта АЧХ/ФЧХ окна (нормированные частоты от 0 до 1)
# ============================================================
def window_response(window, n_fft):
    padded = np.concatenate((window, np.zeros(n_fft - len(window))))
    centered = fftshift(padded)
    W = fft(centered, n_fft)
    W = fftshift(W)
    n_pos = n_fft // 2 + 1
    W_pos = W[n_fft // 2 - 1 : n_fft // 2 + n_pos]
    W_norm = W_pos / np.max(np.abs(W_pos))
    mag_dB = 20 * np.log10(np.abs(W_norm) + 1e-12)
    phase = np.angle(W_norm)
    freqs = np.linspace(0, 0.5, n_pos)   # нормированная частота (0..0.5)
    return mag_dB, phase, freqs

# ============================================================
# Окна
# ============================================================
windows = {
    'Rectangular': np.ones(N),
    'Hann': signal.windows.hann(N, sym=False),
    'Hamming': signal.windows.hamming(N, sym=False),
    'Blackman': signal.windows.blackman(N, sym=False)
}

# Расчёт АЧХ и ФЧХ для каждого окна
responses = {}
for name, win in windows.items():
    mag, phase, freqs = window_response(win, N_fft)
    responses[name] = (mag, phase, freqs)

# ============================================================
# Построение АЧХ окон (2x2)
# ============================================================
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

# ============================================================
# Построение ФЧХ окон (2x2)
# ============================================================
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, (_, phase, freqs)) in enumerate(responses.items()):
    ax = axes[idx]
    ax.plot(freqs, phase)
    ax.set_title(f'ФЧХ окна {name}')
    ax.set_xlabel('Нормированная частота')
    ax.set_ylabel('Фаза (рад)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-np.pi, np.pi)
plt.tight_layout()
plt.show()

# ============================================================
# Измерение параметров окон (исправленное)
# ============================================================
def main_lobe_width_3dB(mag_dB, freqs):
    peak_idx = np.argmax(mag_dB)
    # Ищем влево
    left = peak_idx
    while left > 0 and mag_dB[left] > -3:
        left -= 1
    # Ищем вправо
    right = peak_idx
    while right < len(mag_dB)-1 and mag_dB[right] > -3:
        right += 1
    if left == 0 or right == len(mag_dB)-1:
        return np.nan
    return freqs[right] - freqs[left]

def max_sidelobe_level(mag_dB, freqs, main_lobe_idx_thresh=15):
    peaks, _ = find_peaks(mag_dB, height=-100)
    main_peak = np.argmax(mag_dB)
    # Отступ от главного пика на несколько индексов, чтобы не захватить пульсации внутри главного лепестка
    offset = main_lobe_idx_thresh
    sidelobe_peaks = [p for p in peaks if p > main_peak + offset]
    if not sidelobe_peaks:
        return -np.inf
    return np.max(mag_dB[sidelobe_peaks])

print("\nПараметры окон (N = {}):".format(N))
print("{:<15} {:<20} {:<25}".format("Окно", "Ширина гл. леп. -3dB", "Макс. ур. бок. леп. (дБ)"))
for name, (mag, _, freqs) in responses.items():
    width = main_lobe_width_3dB(mag, freqs)
    sidelobe = max_sidelobe_level(mag, freqs)
    print("{:<15} {:<20.4f} {:<25.2f}".format(name, width, sidelobe))

# ============================================================
# Сигналы (временная область)
# ============================================================
x_single = np.sin(2 * np.pi * f_single * t)                       # 137 Гц
x_two_eq = np.sin(2 * np.pi * f_eq1 * t) + np.sin(2 * np.pi * f_eq2 * t)  # 150 + 163 Гц
x_weak = np.sin(2 * np.pi * f_strong * t) + amp_weak * np.sin(2 * np.pi * f_weak * t)  # 150 + 160 (-40 дБ)

# ============================================================
# Функция вычисления спектра сигнала с заданным окном
# ============================================================
def compute_signal_spectrum(x, window, n_fft):
    xw = x * window
    padded = np.concatenate((xw, np.zeros(n_fft - len(xw))))
    X = np.fft.fft(padded)               # без fftshift
    X_mag = np.abs(X[:n_fft//2 + 1])      # только положительные частоты
    mag_dB = 20 * np.log10(X_mag + 1e-12)
    mag_dB -= np.max(mag_dB)              # нормировка на 0 дБ
    freqs = np.linspace(0, fs/2, n_fft//2 + 1)   # частоты в Гц
    return freqs, mag_dB

# ============================================================
# 1. Спектр одиночного сигнала 137 Гц
# ============================================================
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    ax = axes[idx]
    freqs_norm, mag = compute_signal_spectrum(x_single, win, N_signal_fft)
    # Переведём нормированную частоту в Гц для удобства (опционально)
    freqs_hz = freqs_norm * (fs/2)
    ax.plot(freqs_hz, mag)
    ax.set_title(f'Окно {name}')
    ax.set_xlabel('Частота (Гц)')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-120, 5)
    ax.set_xlim(0, 300)
    ax.axvline(f_single, color='red', linestyle='--', alpha=0.5, label=f'{f_single} Гц')
    ax.legend()
plt.suptitle('Спектр гармонического сигнала (137 Гц)')
plt.tight_layout()
plt.show()

# ============================================================
# 2. Спектр двух равных синусоид (150 и 163 Гц)
# ============================================================
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    ax = axes[idx]
    freqs_norm, mag = compute_signal_spectrum(x_two_eq, win, N_signal_fft)
    freqs_hz = freqs_norm * (fs/2)
    ax.plot(freqs_hz, mag)
    ax.set_title(f'Окно {name}')
    ax.set_xlabel('Частота (Гц)')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-80, 5)
    ax.set_xlim(100, 220)
    ax.axvline(f_eq1, color='red', linestyle='--', alpha=0.5, label=f'{f_eq1} Гц')
    ax.axvline(f_eq2, color='green', linestyle='--', alpha=0.5, label=f'{f_eq2} Гц')
    ax.legend()
plt.suptitle('Спектр двух близких синусоид (150 и 163 Гц)')
plt.tight_layout()
plt.show()

# ============================================================
# 3. Спектр сильного 150 Гц + слабого 160 Гц (-40 дБ)
# ============================================================
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    ax = axes[idx]
    freqs_norm, mag = compute_signal_spectrum(x_weak, win, N_signal_fft)
    freqs_hz = freqs_norm * (fs/2)
    ax.plot(freqs_hz, mag)
    ax.set_title(f'Окно {name}')
    ax.set_xlabel('Частота (Гц)')
    ax.set_ylabel('Амплитуда (дБ)')
    ax.grid(True, linestyle='--', alpha=0.7)
    ax.set_ylim(-80, 5)
    ax.set_xlim(100, 220)
    ax.axvline(f_strong, color='red', linestyle='--', alpha=0.5, label=f'{f_strong} Гц')
    ax.axvline(f_weak, color='orange', linestyle='--', alpha=0.5, label=f'{f_weak} Гц')
    ax.legend()
plt.suptitle('Сигнал: 150 Гц + 160 Гц (ослабление 40 дБ)')
plt.tight_layout()
plt.show()