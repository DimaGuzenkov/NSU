import mne
import numpy as np
import os

# ---------- Файл для проверки ----------
file_path = 'D:/EEG/Russia/own/Co_y6_073_own_face.set'

def load_raw_eeglab(filepath):
    try:
        with open(filepath, 'rb') as f:
            sig = f.read(8)
        is_hdf5 = (sig == b'\x89HDF\r\n\x1a\n')
    except:
        is_hdf5 = False
    if is_hdf5:
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False,
                                      reader='pymatreader')
    else:
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False)

raw = load_raw_eeglab(file_path)
sfreq = raw.info['sfreq']

events, event_id = mne.events_from_annotations(raw)
print('Все аннотации:', list(event_id.keys()))

# Функция поиска кода S1/S2 (универсальная)
def find_code(event_id, target):
    for key, val in event_id.items():
        if key.replace(' ', '') == target:
            return val
    return None

s1_code = find_code(event_id, 'S1')
s2_code = find_code(event_id, 'S2')
if s1_code is None or s2_code is None:
    print('❌ S1 или S2 не найдены — файл не использовался')
    exit()

# Извлекаем только S1 и S2 в порядке появления
valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
events_valid = events[valid_mask]
samples = events_valid[:, 0]
codes = events_valid[:, 2]

# ---------- НОВЫЙ МЕТОД: строгие пары ----------
new_intervals = []
i = 0
while i < len(samples) - 1:
    code1, code2 = codes[i], codes[i+1]
    start_samp, end_samp = samples[i], samples[i+1]
    if code1 == s1_code and code2 == s2_code:
        # S1->S2 : глаза закрыты (rest)
        new_intervals.append((start_samp, end_samp, 'rest'))
        i += 1
    elif code1 == s2_code and code2 == s1_code:
        # S2->S1 : глаза открыты (see)
        new_intervals.append((start_samp, end_samp, 'see'))
        i += 1
    else:
        # Пара S1->S1 или S2->S2 — пропускаем первую метку (она без пары)
        i += 1

# ---------- СТАРЫЙ МЕТОД (для сравнения) ----------
# Определял начальное состояние по первой метке, затем шёл по всем событиям,
# игнорируя boundary.
events_all = events.copy()
# Аналогично коду из collect_experiments.py
valid_mask_old = np.isin(events_all[:, 2], [s1_code, s2_code])
events_old = events_all[valid_mask_old]
old_samples = events_old[:, 0]
old_codes = events_old[:, 2]
if old_codes[0] == s1_code:
    initial_state = 'see'
else:
    initial_state = 'rest'
old_intervals = []
prev_idx = 0
current_state = initial_state
for idx, code in zip(old_samples, old_codes):
    old_intervals.append((prev_idx, idx, current_state))
    if code == s1_code:
        current_state = 'rest'
    elif code == s2_code:
        current_state = 'see'
    prev_idx = idx
# последний кусок
old_intervals.append((prev_idx, len(raw.times), current_state))

# Нарезка окон по 2 сек
WINDOW_SEC = 2.0
window_samples = int(WINDOW_SEC * sfreq)

def count_epochs(intervals):
    counts = {'see': 0, 'rest': 0}
    for start, end, state in intervals:
        length = end - start
        n = length // window_samples
        counts[state] += n
    return counts

new_counts = count_epochs(new_intervals)
old_counts = count_epochs(old_intervals)

print(f'\n--- {os.path.basename(file_path)} ---')
print(f'Новый метод (строгие пары): see={new_counts["see"]}, rest={new_counts["rest"]}')
print(f'Старый метод (начальное состояние): see={old_counts["see"]}, rest={old_counts["rest"]}')