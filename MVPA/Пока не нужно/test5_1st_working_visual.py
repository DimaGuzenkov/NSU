import mne
import matplotlib.pyplot as plt
import numpy as np

# file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
file_path = 'D:/EEG/Russia/other/Co_y6_014_otherface.set'
raw = mne.io.read_raw_eeglab(file_path, preload=True)
sfreq = raw.info['sfreq']

# Выбираем затылочный канал, где альфа-ритм максимален
if 'Oz' in raw.ch_names:
    ch = 'Oz'
elif 'O1' in raw.ch_names:
    ch = 'O1'
elif 'O2' in raw.ch_names:
    ch = 'O2'
else:
    ch = raw.ch_names[-1]   # запасной вариант
print(f'Канал: {ch}')

# События и времена в секундах
events, event_id = mne.events_from_annotations(raw)
s1_code = event_id['S  1']
s2_code = event_id['S  2']
bound_code = event_id.get('boundary', None)

s1_sec = events[events[:, 2] == s1_code, 0] / sfreq
s2_sec = events[events[:, 2] == s2_code, 0] / sfreq
b_sec = events[events[:, 2] == bound_code, 0] / sfreq

# Берём первые 300 секунд (или всю запись, если короче)
plot_duration = min(300, raw.times[-1])
raw_segment = raw.copy().crop(tmin=0, tmax=plot_duration)

times = raw_segment.times
data = raw_segment.get_data(picks=ch)[0]   # сигнал выбранного канала

plt.figure(figsize=(16, 5))
plt.plot(times, data, linewidth=0.8, color='black')

# Отмечаем S1 (зелёным) и S2 (красным), попадающие в этот интервал
for t in s1_sec:
    if t <= plot_duration:
        plt.axvline(x=t, color='green', linestyle='--', linewidth=1.2, alpha=0.8)
for t in s2_sec:
    if t <= plot_duration:
        plt.axvline(x=t, color='red', linestyle='--', linewidth=1.2, alpha=0.8)
for t in b_sec:
    if t <= plot_duration:
        plt.axvline(x=t, color='blue', linestyle='--', linewidth=1.2, alpha=0.8)

# Добавим легенду (только один раз)
from matplotlib.lines import Line2D
legend_elements = [Line2D([0], [0], color='green', linestyle='--', label='S1 (предположительно открывание)'),
                   Line2D([0], [0], color='red', linestyle='--', label='S2 (предположительно закрывание)')]
plt.legend(handles=legend_elements)

plt.xlabel('Время (с)')
plt.ylabel('Амплитуда (В)')
plt.title(f'Первые {plot_duration} секунд, канал {ch}')
plt.grid(alpha=0.3)
plt.tight_layout()
plt.show()