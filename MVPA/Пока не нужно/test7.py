import mne
import numpy as np
import pandas as pd
import os
from mne.time_frequency import psd_array_welch

# ---------- НАСТРОЙКИ ----------
WINDOW_SEC = 2.0
FMIN, FMAX = 8, 13
PICKS = ['Fp1','Fp2','F3','F4','C3','C4','P3','P4','O1','O2',
         'Fz','Cz','Pz','Oz','F7','F8','T7','T8','P7','P8',
         'FC1','FC2','CP1','CP2','FC5','FC6','CP5','CP6',
         'FT9','FT10','TP9','TP10']

file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'

# ---------- ЗАГРУЗКА ----------
raw = mne.io.read_raw_eeglab(file_path, preload=True, verbose=False)
sfreq = raw.info['sfreq']

# Выбираем нужные каналы
avail = [ch for ch in PICKS if ch in raw.ch_names]
raw.pick(avail)
ch_names = raw.ch_names

# ---------- РАБОТА С СОБЫТИЯМИ ----------
events, event_id = mne.events_from_annotations(raw)
# Коды меток
s1_code = event_id['S 1']   # закрывание глаз (rest)
s2_code = event_id['S 2']   # открывание глаз (see)
bound_code = event_id.get('boundary', None)

# Отбираем только значимые события (S1 и S2) и сортируем по времени
# events уже отсортированы, но для надёжности.
valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
events_valid = events[valid_mask]
event_samples = events_valid[:, 0]  # отсчёты начала каждого интервала
event_codes = events_valid[:, 2]

# ---------- ОПРЕДЕЛЕНИЕ НАЧАЛЬНОГО СОСТОЯНИЯ ----------
# Первое событие: если S1 (закрывание), то ДО него были открыты, ПОСЛЕ него закрыты.
# Значит, самый первый интервал (от начала записи до первого события) имеет
# состояние, противоположное состоянию после первого события.
if event_codes[0] == s1_code:
    # После первого S1 глаза закрыты -> начальный интервал (до S1) - открыты
    initial_state = 'see'   # открытые
else:
    initial_state = 'rest'  # закрытые

# ---------- ФОРМИРОВАНИЕ ИНТЕРВАЛОВ ----------
intervals = [(0, event_samples[0], initial_state)]  # список: (start_sample, end_sample, state)

# 1. Начальный интервал (от 0 до первого события)

# 2. Интервалы между последовательными событиями
# После S1 - rest (закрыты), после S2 - see (открыты)
for i in range(len(event_samples)):
    start_samp = event_samples[i]
    # Конец интервала: следующее событие или конец записи
    if i + 1 < len(event_samples):
        end_samp = event_samples[i+1]
    else:
        end_samp = len(raw.times)
    # Определяем состояние ПОСЛЕ текущего события
    if event_codes[i] == s1_code:
        state = 'rest'
    else:
        state = 'see'
    intervals.append((start_samp, end_samp, state))

# ---------- НАРЕЗКА ОКОН ВНУТРИ ИНТЕРВАЛОВ ----------
window_samples = int(WINDOW_SEC * sfreq)
X_list = []
meta_list = []

# Определяем тип стимула по имени файла/папки
if 'own_face' in file_path.lower() or 'own' in file_path.lower():
    stim_type = 'own'
elif 'other_face' in file_path.lower() or 'other' in file_path.lower():
    stim_type = 'other'
else:
    stim_type = 'fon'

for start_samp, end_samp, state in intervals:
    # Длина интервала в отсчётах
    length = end_samp - start_samp
    # Сколько полных окон помещается
    n_windows = length // window_samples
    if n_windows == 0:
        continue
    for w in range(n_windows):
        win_start = start_samp + w * window_samples
        win_end = win_start + window_samples
        # Извлекаем данные окна
        epoch = raw.get_data(start=win_start, stop=win_end)  # (n_channels, n_times)
        # Альфа-мощность
        psd, _ = psd_array_welch(epoch[np.newaxis, :, :], sfreq,
                                 fmin=FMIN, fmax=FMAX, n_fft=int(sfreq),
                                 verbose=False)
        alpha_pow = np.mean(psd[0], axis=-1)
        X_list.append(alpha_pow)
        meta_list.append(f'{stim_type}_{state}')

# ---------- ФОРМИРУЕМ ТАБЛИЦУ ----------
X = np.array(X_list)
df = pd.DataFrame(X, columns=ch_names)
df['label'] = meta_list
# ID испытуемого
fname = os.path.basename(file_path).split('.')[0]
# Отрезаем суффикс условия
for suf in ['_own_face', '_other_face', '_fon1', '_fon', '_own', '_other']:
    fname = fname.replace(suf, '')
df['subject'] = fname

print(f'Всего эпох: {len(df)}')
print(df['label'].value_counts())
print(df.head())