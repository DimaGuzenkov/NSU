import mne
import matplotlib.pyplot as plt
import numpy as np

file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
raw = mne.io.read_raw_eeglab(file_path, preload=True)

# Выбираем затылочный канал (O1, Oz, O2), если нет – берём последний из списка
if 'Oz' in raw.ch_names:
    ch_name = 'Oz'
elif 'O1' in raw.ch_names:
    ch_name = 'O1'
else:
    ch_name = raw.ch_names[-1]
print(f'Используем канал: {ch_name}')

events, event_id = mne.events_from_annotations(raw)
s1_code = event_id['S 1']
s2_code = event_id['S 2']

sfreq = raw.info['sfreq']
s1_times = events[events[:,2] == s1_code, 0] / sfreq
s2_times = events[events[:,2] == s2_code, 0] / sfreq

# Возьмём интервал от первой S1 до второй S2 (или чуть шире)
# Окно вокруг первой S2
t0 = s2_times[0]
start = max(0, t0 - 5)
stop = min(raw.times[-1], t0 + 10)
raw_cut = raw.copy().crop(tmin=start, tmax=stop)
data, times = raw_cut[raw_cut.ch_names.index(ch_name)]
plt.figure(figsize=(12,4))
plt.plot(times, data.T)
for t in s2_times:
    if start <= t <= stop:
        plt.axvline(x=t, color='red', linestyle='--', label='S2 (глаза закрыты)')
for t in s1_times:
    if start <= t <= stop:
        plt.axvline(x=t, color='green', linestyle='--', label='S1 (глаза открыты)')
plt.xlabel('Время (с)')
plt.ylabel('Амплитуда (В)')
plt.title(f'Канал {ch_name} — момент закрытия глаз')
plt.legend()
plt.show()