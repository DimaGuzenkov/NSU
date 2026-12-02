import mne
import numpy as np
import pandas as pd
import os
from mne.time_frequency import psd_array_welch

# ---------- НАСТРОЙКИ ----------
WINDOW_SEC = 2.0
FMIN, FMAX = 8, 13
MAX_WINDOWS_PER_CLASS = 50  # сколько окон каждого типа брать максимум

file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'

# ---------- ЗАГРУЗКА ----------
raw = mne.io.read_raw_eeglab(file_path, preload=True, verbose=False)
sfreq = raw.info['sfreq']
ch_names = raw.ch_names  # все исходные каналы (128+)

# ---------- СОБЫТИЯ ----------
events, event_id = mne.events_from_annotations(raw)
s1_code = event_id['S 1']  # закрывание глаз (rest)
s2_code = event_id['S 2']  # открывание глаз (see)
bound_code = event_id.get('boundary', None)

# Упорядоченные события S1 и S2
valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
events_valid = events[valid_mask]
event_samples = events_valid[:, 0]
event_codes = events_valid[:, 2]

# Начальное состояние (до первого события)
if event_codes[0] == s1_code:
    initial_state = 'see'  # до первого S1 (закрывания) глаза были открыты
else:
    initial_state = 'rest'

# ---------- ФОРМИРУЕМ ИНТЕРВАЛЫ ----------
intervals = []  # (start_samp, end_samp, state)
intervals.append((0, event_samples[0], initial_state))
for i in range(len(event_samples)):
    start_s = event_samples[i]
    end_s = event_samples[i + 1] if i + 1 < len(event_samples) else len(raw.times)
    state = 'rest' if event_codes[i] == s1_code else 'see'
    intervals.append((start_s, end_s, state))

# ---------- ИЗВЛЕЧЕНИЕ ОКОН С ОГРАНИЧЕНИЕМ ----------
window_samples = int(WINDOW_SEC * sfreq)

# Определим тип стимула по пути
if 'own_face' in file_path.lower() or 'own' in file_path.lower():
    stim_type = 'own'
elif 'other_face' in file_path.lower() or 'other' in file_path.lower():
    stim_type = 'other'
else:
    stim_type = 'fon'

# Собираем отдельно see и rest
X_see, meta_see = [], []
X_rest, meta_rest = [], []

# Идём по интервалам и нарезаем окна, пока не наберём лимит
for start_samp, end_samp, state in intervals:
    length = end_samp - start_samp
    n_windows = length // window_samples
    if n_windows == 0:
        continue

    for w in range(n_windows):
        # Прерываем, если лимит по обоим классам достигнут
        if len(X_see) >= MAX_WINDOWS_PER_CLASS and len(X_rest) >= MAX_WINDOWS_PER_CLASS:
            break

        win_start = start_samp + w * window_samples
        win_end = win_start + window_samples
        epoch = raw.get_data(start=win_start, stop=win_end)  # (n_channels, n_times)
        psd, _ = psd_array_welch(epoch[np.newaxis, :, :], sfreq,
                                 fmin=FMIN, fmax=FMAX, n_fft=int(sfreq),
                                 verbose=False)
        alpha_pow = np.mean(psd[0], axis=-1)  # вектор мощности (n_channels,)

        if state == 'see' and len(X_see) < MAX_WINDOWS_PER_CLASS:
            X_see.append(alpha_pow)
            meta_see.append(f'{stim_type}_see')
        elif state == 'rest' and len(X_rest) < MAX_WINDOWS_PER_CLASS:
            X_rest.append(alpha_pow)
            meta_rest.append(f'{stim_type}_rest')

    if len(X_see) >= MAX_WINDOWS_PER_CLASS and len(X_rest) >= MAX_WINDOWS_PER_CLASS:
        break

# Объединяем
X_list = X_see + X_rest
meta_list = meta_see + meta_rest
X = np.array(X_list)

# ---------- ФОРМИРУЕМ ТАБЛИЦУ ----------
df = pd.DataFrame(X, columns=ch_names)
df['label'] = meta_list
# Извлекаем ID испытуемого
fname = os.path.basename(file_path).split('.')[0]
for suf in ['_own_face', '_other_face', '_fon1', '_fon', '_own', '_other']:
    fname = fname.replace(suf, '')
df['subject'] = fname

print(f'Всего эпох: {len(df)}')
print(df['label'].value_counts())
print(df.head())


import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import cross_val_score, StratifiedKFold

# Допустим, df уже получен из предыдущего скрипта (для Co_sin_001_own_face)
# df содержит столбцы: признаки (каналы), 'label', 'subject'

# Оставляем только бинарную задачу: own_see vs own_rest
df_bin = df[df['label'].isin(['own_see', 'own_rest'])]
X = df_bin.drop(columns=['label', 'subject']).values
y = df_bin['label'].values

# Масштабируем признаки
scaler = StandardScaler()
X_scaled = scaler.fit_transform(X)

# Линейный SVM
svm = LinearSVC(max_iter=10000, dual=False)
# Используем кросс-валидацию (5 фолдов, стратифицированных)
cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
scores = cross_val_score(svm, X_scaled, y, cv=cv, scoring='accuracy')

print(f'Точность по фолдам: {scores}')
print(f'Средняя точность: {np.mean(scores):.3f} ± {np.std(scores):.3f}')