import mne
import numpy as np
import pandas as pd
import os
from mne.time_frequency import psd_array_welch

# ---------------------------- НАСТРОЙКИ ----------------------------
file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
window_sec = 2.0                     # длина эпохи в секундах
fmin, fmax = 8, 13                   # альфа-диапазон

# ---------------------------- ЗАГРУЗКА ----------------------------
raw = mne.io.read_raw_eeglab(file_path, preload=True)
sfreq = raw.info['sfreq']            # частота дискретизации
n_samples = len(raw.times)           # общее число отсчётов

# ---------------------------- СОБЫТИЯ ----------------------------
events, event_id = mne.events_from_annotations(raw)
# НОВАЯ ИНТЕРПРЕТАЦИЯ (подтверждена визуально):
s1_code = event_id['S 1']            # закрывание глаз → покой (rest)
s2_code = event_id['S 2']            # открывание глаз → просмотр (see)
bound_code = event_id.get('boundary', None)

# ---------------------------- МАССА СОСТОЯНИЙ ----------------------------
# 1 = закрыты глаза (rest), 0 = открыты (see)
state = np.zeros(n_samples, dtype=int)

# Расставляем метки по интервалам
event_indices = events[:, 0]         # в сэмплах
event_codes = events[:, 2]

# Определяем начальное состояние по первому событию:
# если первый код S1 (закрывание), то начинаем с закрытых (1); иначе с открытых (0).
current_state = 1 if event_codes[0] == s1_code else 0
prev_idx = 0

for idx, code in zip(event_indices, event_codes):
    if code == bound_code:
        continue                     # игнорируем технические разрывы
    # Всем отсчётам от предыдущего индекса до текущего присваиваем текущее состояние
    state[prev_idx:idx] = current_state
    # Переключаем состояние в зависимости от кода
    if code == s1_code:
        current_state = 1            # закрылись → rest
    elif code == s2_code:
        current_state = 0            # открылись → see
    prev_idx = idx
# Последний кусок после последнего события
state[prev_idx:] = current_state

# ---------------------------- НАРЕЗКА ЭПОХ ----------------------------
window_samples = int(window_sec * sfreq)

# Определяем тип стимула по пути к файлу
if 'own_face' in file_path.lower() or 'own' in file_path.lower():
    stim_type = 'own'
elif 'other_face' in file_path.lower() or 'other' in file_path.lower():
    stim_type = 'other'
elif 'fon' in file_path.lower():
    stim_type = 'fon'
else:
    stim_type = 'unknown'

X_list = []          # матрица признаков (мощности альфа)
meta_list = []       # метки классов

for start in range(0, n_samples - window_samples + 1, window_samples):
    end = start + window_samples
    # Берём только окна, целиком лежащие внутри одной фазы
    if np.all(state[start:end] == state[start]):
        # Определяем фазу: 1 → rest (закрыты), 0 → see (открыты)
        if state[start] == 1:
            phase = 'rest'
        else:
            phase = 'see'
        # Извлекаем данные окна: каналы × время
        epoch = raw.get_data(start=start, stop=end)
        # Считаем спектральную плотность в альфа-диапазоне
        psd, freqs = psd_array_welch(epoch[np.newaxis, :, :], sfreq,
                                     fmin=fmin, fmax=fmax, n_fft=int(sfreq*2))
        alpha_power = np.mean(psd[0], axis=-1)   # усредняем по частотам → (n_channels,)
        X_list.append(alpha_power)
        meta_list.append(f'{stim_type}_{phase}')

# ---------------------------- ФОРМИРУЕМ ТАБЛИЦУ ----------------------------
X = np.array(X_list)
ch_names = raw.ch_names
df = pd.DataFrame(X, columns=ch_names)
df['label'] = meta_list

# Добавляем ID испытуемого (например, Co_sin_001)
basename = os.path.basename(file_path)
subject_id = basename.split('_')[0] + '_' + basename.split('_')[1]
df['subject'] = subject_id

# Выводим результат
print(f'Всего эпох: {len(df)}')
print('Распределение меток:')
print(df['label'].value_counts())
print('Пример первых 5 строк:')
print(df.head())