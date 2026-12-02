import numpy as np
import matplotlib.pyplot as plt
from scipy.fft import fft, fftshift
from scipy.signal import find_peaks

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
    n = np.arange(N)
    return 0.5 * (1 - np.cos(2 * np.pi * n / (N - 1)))

def hamming_window(N):
    n = np.arange(N)
    return 0.54 - 0.46 * np.cos(2 * np.pi * n / (N - 1))

def blackman_window(N):
    n = np.arange(N)
    a0, a1, a2 = 0.42, 0.5, 0.08
    return a0 - a1 * np.cos(2 * np.pi * n / (N - 1)) + a2 * np.cos(4 * np.pi * n / (N - 1))

windows = {
    'Rectangular': rect_window(N),
    'Hann': hann_window(N),
    'Hamming': hamming_window(N),
    'Blackman': blackman_window(N)
}

# ------------------------------------------------------------
# Функция расчёта АЧХ/ФЧХ окна (через БПФ)
# ------------------------------------------------------------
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
    freqs = np.linspace(0, 0.5, n_pos)
    return mag_dB, phase, freqs

# ------------------------------------------------------------
# Построение АЧХ и ФЧХ (каждое окно на своём подграфике 2x2)
# ------------------------------------------------------------
fig, axes = plt.subplots(4, 2, figsize=(12, 12))

for idx, (name, win) in enumerate(windows.items()):
    mag, phase, freqs = window_response(win, N_fft)

    # АЧХ
    ax1 = axes[idx, 0]
    ax1.plot(freqs, mag, linewidth=1)
    ax1.set_title(f'{name} — АЧХ')
    ax1.set_ylabel('Magnitude (dB)')
    ax1.set_ylim(-140, 5)
    ax1.grid(alpha=0.3)
    if idx == 3:
        ax1.set_xlabel('Normalized frequency')

    # ФЧХ — ИСПРАВЛЕНО: убрана маскировка, добавлен unwrap и ограничение по Y
    phase_unwrapped = np.unwrap(phase)
    ax2 = axes[idx, 1]
    ax2.plot(freqs, phase_unwrapped, linewidth=1)
    ax2.set_title(f'{name} — ФЧХ')
    ax2.set_xlabel('Normalized frequency')
    ax2.set_ylabel('Phase (rad)')
    ax2.set_ylim(-np.pi, np.pi)
    ax2.grid(alpha=0.3)
    ax2.axhline(y=0, color='k', linestyle='--', alpha=0.5)

plt.tight_layout()
plt.show()

# ------------------------------------------------------------
# Измерение параметров окон (ширина -3dB, боковые лепестки)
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
print("{:<15} {:<25} {:<25}".format("Window", "Main lobe width (-3dB)", "Max sidelobe level (dB)"))
for name, (mag, _, freqs) in [(name, window_response(win, N_fft)) for name, win in windows.items()]:
    width = main_lobe_width_3dB(mag, freqs)
    sidelobe = max_sidelobe_level(mag, freqs)
    print("{:<15} {:<25.4f} {:<25.2f}".format(name, width, sidelobe))

# ------------------------------------------------------------
# Сигналы (нормированные частоты)
# ------------------------------------------------------------
t = np.arange(N) / fs
f1, f2 = 0.2, 0.25
x_single = np.sin(2 * np.pi * f1 * t)
x_dual = np.sin(2 * np.pi * f1 * t) + np.sin(2 * np.pi * f2 * t)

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

# Спектр одиночного сигнала
fig, axes = plt.subplots(2, 2, figsize=(12, 8))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_single, win, N_signal_fft)
    axes[idx].plot(freqs, mag, linewidth=0.8)
    axes[idx].set_title(name)
    axes[idx].set_ylabel('Magnitude (dB)')
    axes[idx].set_ylim(-80, 5)
    axes[idx].grid(alpha=0.3)
    axes[idx].set_xlim(0, 0.5)
plt.suptitle('Single sinusoid (f = 0.2)')
plt.tight_layout()
plt.show()

# Спектр двух близких синусоид
fig, axes = plt.subplots(2, 2, figsize=(12, 8))
axes = axes.flatten()
for idx, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_dual, win, N_signal_fft)
    axes[idx].plot(freqs, mag, linewidth=0.8)
    axes[idx].set_title(name)
    axes[idx].set_ylabel('Magnitude (dB)')
    axes[idx].set_ylim(-80, 5)
    axes[idx].grid(alpha=0.3)
    axes[idx].set_xlim(0.1, 0.35)
    axes[idx].axvline(f1, color='red', linestyle='--', alpha=0.5, label=f'f1={f1}')
    axes[idx].axvline(f2, color='green', linestyle='--', alpha=0.5, label=f'f2={f2}')
    axes[idx].legend()
plt.suptitle('Two close sinusoids (0.2 and 0.25)')
plt.tight_layout()
plt.show()