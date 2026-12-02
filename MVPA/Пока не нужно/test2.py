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
start_t = max(0, s1_times[0] - 5)
end_t = min(raw.times[-1], s2_times[1] if len(s2_times) > 1 else s2_times[0] + 30)
# Если хотим строго от первой S1 до второй S2, берём s2_times[0]
end_t = s2_times[0] + 10  # 10 секунд после первой S2

raw_cut = raw.copy().crop(tmin=start_t, tmax=end_t)
data, times = raw_cut[raw_cut.ch_names.index(ch_name)]
plt.figure(figsize=(14,5))
plt.plot(times, data.T)
# Отмечаем все S1 и S2 внутри отрезка
for t in s1_times:
    if start_t <= t <= end_t:
        plt.axvline(x=t, color='green', linestyle='--', label='S1 (open eyes)' if t==s1_times[0] else "")
for t in s2_times:
    if start_t <= t <= end_t:
        plt.axvline(x=t, color='red', linestyle='--', label='S2 (close eyes)' if t==s2_times[0] else "")
plt.xlabel('Время (с)')
plt.ylabel('Амплитуда (В)')
plt.title(f'Канал {ch_name} — переход открытые → закрытые глаза')
plt.legend()
plt.show()