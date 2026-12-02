import numpy as np
import matplotlib.pyplot as plt
from scipy import signal
from scipy.fft import fft, fftshift
from scipy.signal import find_peaks

# ------------------------------------------------------------
# Параметры
# ------------------------------------------------------------
N = 64  # Длина оконной функции
N_fft = 8192  # Длина БПФ для гладкой АЧХ окна
N_signal_fft = 2048  # Длина БПФ для спектров сигналов
fs = 1.0  # Нормированная частота дискретизации


# ------------------------------------------------------------
# Функция для расчёта АЧХ и ФЧХ окна
# ------------------------------------------------------------
def window_response(window, n_fft):
    """
    window : array (N,) - отсчёты окна
    n_fft  : int - длина БПФ (дополнение нулями)
    возвращает (mag_dB, phase, freqs) для положительных частот (включая 0)
    """
    # Дополнение нулями и центрирование окна относительно t=0
    padded = np.concatenate((window, np.zeros(n_fft - len(window))))
    centered = fftshift(padded)
    # БПФ и сдвиг для упорядочивания частот
    W = fft(centered, n_fft)
    W = fftshift(W)

    # Берём только положительные частоты (включая нулевую)
    n_pos = n_fft // 2 + 1  # для чётного n_fft
    W_pos = W[n_fft // 2 - 1: n_fft // 2 + n_pos]  # аккуратный срез

    # Нормировка по максимуму
    W_norm = W_pos / np.max(np.abs(W_pos))
    mag_dB = 20 * np.log10(np.abs(W_norm) + 1e-12)
    phase = np.angle(W_norm)
    freqs = np.linspace(0, 0.5, n_pos)
    return mag_dB, phase, freqs


# ------------------------------------------------------------
# Расчёт окон
# ------------------------------------------------------------
windows = {
    'Rectangular': np.ones(N),
    'Hann': signal.windows.hann(N, sym=False),
    'Hamming': signal.windows.hamming(N, sym=False),
    'Blackman': signal.windows.blackman(N, sym=False)
}

# Хранение АЧХ и ФЧХ для каждого окна
responses = {}
for name, win in windows.items():
    mag, phase, freqs = window_response(win, N_fft)
    responses[name] = (mag, phase, freqs)

# ------------------------------------------------------------
# Построение АЧХ и ФЧХ окон
# ------------------------------------------------------------
plt.figure(figsize=(12, 5))
for name, (mag, _, freqs) in responses.items():
    plt.plot(freqs, mag, label=name)
plt.xlabel('Нормированная частота (циклов/отсчёт)')
plt.ylabel('Амплитуда (дБ)')
plt.title('АЧХ оконных функций')
plt.grid(True, linestyle='--', alpha=0.7)
plt.ylim(-140, 5)
plt.xlim(0, 0.5)
plt.legend()
plt.tight_layout()
plt.show()

plt.figure(figsize=(12, 5))
for name, (_, phase, freqs) in responses.items():
    plt.plot(freqs, phase, label=name)
plt.xlabel('Нормированная частота')
plt.ylabel('Фаза (радианы)')
plt.title('ФЧХ оконных функций (центрированные окна)')
plt.grid(True, linestyle='--', alpha=0.7)
plt.ylim(-np.pi, np.pi)
plt.legend()
plt.tight_layout()
plt.show()


# ------------------------------------------------------------
# Измерение параметров окон
# ------------------------------------------------------------
def main_lobe_width_3dB(mag_dB, freqs):
    """Ширина главного лепестка по уровню -3 дБ (нормированная частота)"""
    idx = np.where(mag_dB <= -3)[0]
    if len(idx) > 0:
        f_cross = freqs[idx[0]]
        return 2 * f_cross
    return np.nan


def max_sidelobe_level(mag_dB, freqs, main_lobe_idx_thresh=15):
    """Максимальный уровень боковых лепестков (дБ)"""
    peaks, _ = find_peaks(mag_dB, height=-100)
    main_peak = np.argmax(mag_dB)
    # Отбрасываем пики, слишком близкие к главному лепестку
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

x_single = np.sin(2 * np.pi * f1 * t)  # Одна синусоида
x_dual = np.sin(2 * np.pi * f1 * t) + np.sin(2 * np.pi * f2 * t)  # Две близкие


def compute_signal_spectrum(x, window, n_fft):
    """БПФ сигнала x, умноженного на окно (с дополнением нулями)"""
    xw = x * window
    padded = np.concatenate((xw, np.zeros(n_fft - len(xw))))
    X = fft(padded)
    X = fftshift(X)
    n_pos = n_fft // 2 + 1
    X_pos = X[n_fft // 2 - 1: n_fft // 2 + n_pos]
    mag_dB = 20 * np.log10(np.abs(X_pos) + 1e-12)
    # Нормировка на максимум (для сравнения формы)
    mag_dB -= np.max(mag_dB)
    freqs = np.linspace(0, 0.5, n_pos)
    return freqs, mag_dB


# Спектры для однотонального сигнала (каждое окно – отдельный график)
plt.figure(figsize=(12, 10))
for i, (name, win) in enumerate(windows.items()):
    freqs, mag = compute_signal_spectrum(x_single, win, N_signal_fft)
    plt.subplot(2, 2, i + 1)
    plt.plot(freqs, mag)
    plt.title(f'Окно {name}')
    plt.xlabel('Нормированная частота')
    plt.ylabel('Амплитуда (дБ)')
    plt.grid(True, linestyle='--', alpha=0.7)
    plt.ylim(-80, 5)
    plt.xlim(0, 0.5)
plt.suptitle('Спектр гармонического сигнала (f = 0.2)')
plt.tight_layout()
plt.show()

# Спектры для двухтонального сигнала (все окна на одном графике)
plt.figure(figsize=(12, 6))
for name, win in windows.items():
    freqs, mag = compute_signal_spectrum(x_dual, win, N_signal_fft)
    plt.plot(freqs, mag, label=name)
plt.xlabel('Нормированная частота')
plt.ylabel('Амплитуда (дБ)')
plt.title('Спектр сигнала из двух близких синусоид (0.2 и 0.25)')
plt.grid(True, linestyle='--', alpha=0.7)
plt.ylim(-80, 5)
plt.xlim(0.1, 0.35)  # Область, где находятся оба пика
plt.legend()
plt.tight_layout()
plt.show()