import mne
import matplotlib.pyplot as plt
import numpy as np

file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
raw = mne.io.read_raw_eeglab(file_path, preload=True)
sfreq = raw.info['sfreq']

# Канал, где альфа-ритм виден лучше всего — затылочный (Oz, O1, O2)
if 'Oz' in raw.ch_names:
    ch = 'Oz'
elif 'O1' in raw.ch_names:
    ch = 'O1'
elif 'O2' in raw.ch_names:
    ch = 'O2'
else:
    ch = raw.ch_names[-1]   # если затылочных нет, берём последний (менее информативно)
print(f'Используем канал: {ch}')

# События
events, event_id = mne.events_from_annotations(raw)
s1_code = event_id['S 1']
s2_code = event_id['S 2']

# Времена событий в секундах
s1_sec = events[events[:, 2] == s1_code, 0] / sfreq
s2_sec = events[events[:, 2] == s2_code, 0] / sfreq

# Создадим фигуру с двумя подграфиками
fig, axes = plt.subplots(2, 1, figsize=(12, 6))

# ---------- Верхний график: окрестность первой метки S1 ----------
t_s1 = s1_sec[0]
start1 = max(0, t_s1 - 2)    # 2 сек до
stop1 = min(raw.times[-1], t_s1 + 10)  # 10 сек после
raw1 = raw.copy().crop(tmin=start1, tmax=stop1)
times1 = raw1.times
data1 = raw1.get_data(picks=ch)[0]   # одномерный массив

axes[0].plot(times1, data1, color='black', linewidth=0.8)
axes[0].axvline(x=t_s1, color='green', linestyle='--', linewidth=2, label='S1 (метка)')
axes[0].set_xlabel('Время (с)')
axes[0].set_ylabel('Амплитуда (В)')
axes[0].set_title(f'Окрестность первой метки S1 (на {t_s1:.1f} с)')
axes[0].legend()
axes[0].grid(alpha=0.3)

# ---------- Нижний график: окрестность первой метки S2 ----------
t_s2 = s2_sec[0]
start2 = max(0, t_s2 - 2)    # 2 сек до
stop2 = min(raw.times[-1], t_s2 + 10)  # 10 сек после
raw2 = raw.copy().crop(tmin=start2, tmax=stop2)
times2 = raw2.times
data2 = raw2.get_data(picks=ch)[0]

axes[1].plot(times2, data2, color='black', linewidth=0.8)
axes[1].axvline(x=t_s2, color='red', linestyle='--', linewidth=2, label='S2 (метка)')
axes[1].set_xlabel('Время (с)')
axes[1].set_ylabel('Амплитуда (В)')
axes[1].set_title(f'Окрестность первой метки S2 (на {t_s2:.1f} с)')
axes[1].legend()
axes[1].grid(alpha=0.3)

plt.tight_layout()
plt.show()