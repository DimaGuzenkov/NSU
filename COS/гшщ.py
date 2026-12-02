import numpy as np
import matplotlib.pyplot as plt
from scipy.fft import fft, fftshift
from scipy.signal import find_peaks, freqz

# ------------------------------------------------------------
# Параметры
# ------------------------------------------------------------
N = 64
N_fft = 8192
N_signal_fft = 2048
fs = 1.0

# ------------------------------------------------------------
# Ручная реализация окон
# ------------------------------------------------------------
def rect_window(N):
    return np.ones(N)
def hann_window(N):
    n = np.arange(N);
    return 0.5 * (1 - np.cos(2 * np.pi * n / (N - 1)))
def hamming_window(N):
    n = np.arange(N);
    return 0.54 - 0.46 * np.cos(2 * np.pi * n / (N - 1))
def blackman_window(N):
    n = np.arange(N);
    a0, a1, a2 = 0.42, 0.5, 0.08;
    return a0 - a1 * np.cos(2 * np.pi * n / (N - 1)) + a2 * np.cos(4 * np.pi * n / (N - 1))

windows = {
    'Rectangular': rect_window(N),
    'Hann': hann_window(N),
    'Hamming': hamming_window(N),
    'Blackman': blackman_window(N)
}

# ------------------------------------------------------------
# Расчёт АЧХ/ФЧХ окна с маскировкой фазы
# ------------------------------------------------------------
def window_response(window, n_fft, phase_thresh_dB=-60):
    padded = np.concatenate((window, np.zeros(n_fft - len(window))))
    centered = fftshift(padded)
    W = fft(centered, n_fft)
    W = fftshift(W)
    n_pos = n_fft // 2 + 1
    W_pos = W[n_fft // 2 - 1 : n_fft // 2 + n_pos]
    W_norm = W_pos / np.max(np.abs(W_pos))
    mag_dB = 20 * np.log10(np.abs(W_norm) + 1e-12)
    phase = np.angle(W_norm)
    # Маскировка: показываем фазу только там, где амплитуда выше порога
    phase = np.where(mag_dB > phase_thresh_dB, phase, np.nan)
    phase = np.unwrap(phase, period=2*np.pi)       # убираем скачки ±π
    freqs = np.linspace(0, 0.5, n_pos)
    return mag_dB, phase, freqs

# ------------------------------------------------------------
# Вычисление характеристик
# ------------------------------------------------------------
responses = {}
for name, win in windows.items():
    mag, phase, freqs = window_response(win, N_fft)
    responses[name] = (mag, phase, freqs)

# ------------------------------------------------------------
# Построение АЧХ (подграфики 2x2)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, (mag, _, freqs)) in enumerate(responses.items()):
    axes[idx].plot(freqs, mag)
    axes[idx].set_title(f'АЧХ окна {name}')
    axes[idx].set_xlabel('Нормированная частота')
    axes[idx].set_ylabel('Амплитуда (дБ)')
    axes[idx].grid(True, linestyle='--', alpha=0.7)
    axes[idx].set_ylim(-140, 5)
    axes[idx].set_xlim(0, 0.5)
plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Построение ФЧХ (только где mag > -60 дБ)
# ------------------------------------------------------------
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()

for idx, (name, win) in enumerate(windows.items()):
    w, h = freqz(win, worN=N_fft)
    phase_unwrapped = np.unwrap(np.angle(h))   # разворачиваем фазу
    freqs_norm = w / np.pi
    axes[idx].plot(freqs_norm, phase_unwrapped, '.-', markersize=2)
    axes[idx].set_title(f'ФЧХ окна {name} (развёрнутая)')
    axes[idx].set_xlabel('Нормированная частота (×π рад/отсчёт)')
    axes[idx].set_ylabel('Фаза (радианы)')
    axes[idx].grid(True, linestyle='--', alpha=0.7)
    # Не ограничиваем ylim от -π до π, т.к. фаза уходит далеко вниз
    axes[idx].axhline(y=0, color='r', linestyle=':', alpha=0.5)

plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Измерение параметров окон
# ------------------------------------------------------------
def main_lobe_width_3dB(mag_dB, freqs):
    idx = np.where(mag_dB <= -3)[0]
    if len(idx) > 0:
        return 2 * freqs[idx[0]]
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
    print("{:<15} {:<25.4f} {:<25.2f}".format(name, main_lobe_width_3dB(mag, freqs), max_sidelobe_level(mag, freqs)))

# ------------------------------------------------------------
# Сигналы и их спектры
# ------------------------------------------------------------
t = np.arange(N) / fs
f1, f2 = 0.2, 0.25
x_single = np.sin(2 * np.pi * f1 * t)
x_dual = np.sin(2 * np.pi * f1 * t) + np.sin(2 * np.pi * f2 * t)
x_dual2 = np.sin(2 * np.pi * f1 * t) + 0.01 * np.sin(2 * np.pi * f2 * t)

def compute_signal_spectrum(x, window, n_fft):
    xw = x * window
    padded = np.concatenate((xw, np.zeros(n_fft - len(xw))))
    X = fft(padded)
    X = fftshift(X)
    n_pos = n_fft // 2 + 1
    X_pos = X[n_fft // 2 - 1 : n_fft // 2 + n_pos]
    mag_dB = 20 * np.log10(np.abs(X_pos) + 1e-12)
    mag_dB -= np.max(mag_dB)
    freqs = np.linspace(0, 0.5, n_pos)
    return freqs, mag_dB

# Спектр одной синусоиды (отдельные подграфики)
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_single, win, N_signal_fft)
    axes[idx].plot(freqs, mag)
    axes[idx].set_title(f'Окно {name}')
    axes[idx].set_xlabel('Нормированная частота')
    axes[idx].set_ylabel('Амплитуда (дБ)')
    axes[idx].grid(True, linestyle='--', alpha=0.7)
    axes[idx].set_ylim(-80, 5)
    axes[idx].set_xlim(0, 0.5)
plt.suptitle('Спектр гармонического сигнала (f = 0.2)')
plt.tight_layout()
plt.show()

# Спектр двух синусоид
fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_dual, win, N_signal_fft)
    axes[idx].plot(freqs, mag)
    axes[idx].set_title(f'Окно {name}')
    axes[idx].set_xlabel('Нормированная частота')
    axes[idx].set_ylabel('Амплитуда (дБ)')
    axes[idx].grid(True, linestyle='--', alpha=0.7)
    axes[idx].set_ylim(-80, 5)
    axes[idx].set_xlim(0.1, 0.35)
    axes[idx].axvline(f1, color='red', linestyle='--', alpha=0.5, label=f'f1={f1}')
    axes[idx].axvline(f2, color='green', linestyle='--', alpha=0.5, label=f'f2={f2}')
    axes[idx].legend()
plt.suptitle('Спектр сигнала из двух близких синусоид (0.2 и 0.25)')
plt.tight_layout()
plt.show()


fig, axes = plt.subplots(2, 2, figsize=(12, 10))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_dual2, win, N_signal_fft)
    axes[idx].plot(freqs, mag)
    axes[idx].set_title(f'Окно {name}')
    axes[idx].set_xlabel('Нормированная частота')
    axes[idx].set_ylabel('Амплитуда (дБ)')
    axes[idx].grid(True, linestyle='--', alpha=0.7)
    axes[idx].set_ylim(-80, 5)
    axes[idx].set_xlim(0.1, 0.35)
    axes[idx].axvline(f1, color='red', linestyle='--', alpha=0.5, label=f'f1={f1}')
    axes[idx].axvline(f2, color='green', linestyle='--', alpha=0.5, label=f'f2={f2}')
    axes[idx].legend()
plt.suptitle('Спектр сигнала из двух близких синусоид (0.2 и 0.25)')
plt.tight_layout()
plt.show()
