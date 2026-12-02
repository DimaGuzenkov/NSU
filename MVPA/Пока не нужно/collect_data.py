import mne
import numpy as np
import pandas as pd
import os
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore')

# ---------- НАСТРОЙКИ ----------
RAW_BASE = 'D:/EEG/'                     # где лежат сырые .set файлы
OUT_BASE = 'D:/EEG_processed/'           # куда сохраняем обработанные CSV
WINDOW_SEC = 2.0
FMIN, FMAX = 8, 13
MAX_PER_CLASS = 50                        # ограничение на число окон (поставь None, если хочешь все)

STIM_MAP = {'own_face':'own', 'own':'own',
            'other_face':'other', 'other':'other',
            'fon':'fon', 'fon1':'fon'}


def find_event_code(event_id, number):
    """
    Ищет в event_id ключ, который после удаления пробелов равен 'S' + number.
    number: 1 или 2.
    Возвращает код события или None.
    """
    target = f'S{number}'          # 'S1' или 'S2'
    for key, val in event_id.items():
        cleaned = key.replace(' ', '')   # 'S   1' -> 'S1'
        if cleaned == target:
            return val
    return None

import pathlib

def is_hdf5_file(filepath):
    """Возвращает True, если файл является HDF5 (MATLAB v7.3)."""
    try:
        with open(filepath, 'rb') as f:
            signature = f.read(8)
        return signature == b'\x89HDF\r\n\x1a\n'
    except Exception:
        return False

def load_raw_eeglab(filepath):
    if is_hdf5_file(filepath):
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False,
                                       reader='pymatreader')
    else:
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False)

# Функция обработки одного файла
def process_and_save(filepath, stim_type, out_dir):
    """
    Загружает .set, извлекает окна, сохраняет CSV в out_dir
    с именем <subject_id>.csv
    """
    # raw = mne.io.read_raw_eeglab(filepath, preload=True, verbose=False)
    raw = load_raw_eeglab(filepath)
    sfreq = raw.info['sfreq']
    ch_names = raw.ch_names

    events, event_id = mne.events_from_annotations(raw)

    s1_code = find_event_code(event_id, 1)
    s2_code = find_event_code(event_id, 2)
    if s1_code is None or s2_code is None:
        print(f'Пропуск {filepath}: нет меток S1/S2')
        return None

    # s1_code = event_id['S 1']  # закрывание → rest
    # s2_code = event_id['S 2']  # открывание → see
    bound_code = event_id.get('boundary', None)

    valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
    events_valid = events[valid_mask]
    if len(events_valid) == 0:
        return

    event_samples = events_valid[:, 0]
    event_codes = events_valid[:, 2]

    # Определение начального состояния
    if event_codes[0] == s1_code:
        initial_state = 'see'
    else:
        initial_state = 'rest'

    # Строим интервалы
    intervals = [(0, event_samples[0], initial_state)]
    for i in range(len(event_samples)):
        start_s = event_samples[i]
        end_s = event_samples[i+1] if i+1 < len(event_samples) else len(raw.times)
        state = 'rest' if event_codes[i] == s1_code else 'see'
        intervals.append((start_s, end_s, state))

    window_samples = int(WINDOW_SEC * sfreq)
    X_see, X_rest = [], []

    for start_samp, end_samp, state in intervals:
        length = end_samp - start_samp
        n_windows = length // window_samples
        if n_windows == 0:
            continue
        for w in range(n_windows):
            if MAX_PER_CLASS is not None:
                if len(X_see) >= MAX_PER_CLASS and len(X_rest) >= MAX_PER_CLASS:
                    break
            win_start = start_samp + w * window_samples
            win_end = win_start + window_samples
            epoch = raw.get_data(start=win_start, stop=win_end)
            psd, _ = psd_array_welch(epoch[np.newaxis, :, :], sfreq,
                                     fmin=FMIN, fmax=FMAX, n_fft=int(sfreq),
                                     verbose=False)
            alpha_pow = np.mean(psd[0], axis=-1)
            if state == 'see':
                if MAX_PER_CLASS is None or len(X_see) < MAX_PER_CLASS:
                    X_see.append(alpha_pow)
            else:  # rest
                if MAX_PER_CLASS is None or len(X_rest) < MAX_PER_CLASS:
                    X_rest.append(alpha_pow)
        if MAX_PER_CLASS is not None and len(X_see) >= MAX_PER_CLASS and len(X_rest) >= MAX_PER_CLASS:
            break

    # Извлекаем ID испытуемого
    fname = os.path.basename(filepath).split('.')[0]
    # Удаляем суффиксы
    for suf in ['_fon1','_fon','_other_face','_own_face','_other','_own',
                '_other-face','_otherface','_own-face','_ownface','_Fon1',
                '_Other_face','_Own_face','_clean','_str']:
        if suf in fname:
            fname = fname.replace(suf, '')
    subject_id = fname

    # Сохраняем see
    if X_see:
        df_see = pd.DataFrame(np.array(X_see), columns=ch_names)
        df_see['subject'] = subject_id
        see_dir = os.path.join(out_dir, f'{stim_type}_see')
        os.makedirs(see_dir, exist_ok=True)
        df_see.to_csv(os.path.join(see_dir, f'{subject_id}.csv'), index=False)

    # Сохраняем rest
    if X_rest:
        df_rest = pd.DataFrame(np.array(X_rest), columns=ch_names)
        df_rest['subject'] = subject_id
        rest_dir = os.path.join(out_dir, f'{stim_type}_rest')
        os.makedirs(rest_dir, exist_ok=True)
        df_rest.to_csv(os.path.join(rest_dir, f'{subject_id}.csv'), index=False)

    print(f'Готово: {subject_id} ({stim_type}), see={len(X_see)}, rest={len(X_rest)}')


def process_and_save_safe(filepath, stim_type, out_dir):
    # Пропускаем, если есть .fdt (временный обход)
    if os.path.exists(filepath.replace('.set', '.fdt')):
        print(f'Пропущен файл с .fdt: {os.path.basename(filepath)}')
        return
    try:
        process_and_save(filepath, stim_type, out_dir)
    except NotImplementedError:
        print(f'Пропущен HDF5: {os.path.basename(filepath)}')
    except Exception as e:
        print(f'Ошибка {os.path.basename(filepath)}: {e}')
        # При желании можно вывести traceback, но не обязательно

# ---------- ГЛАВНЫЙ ЦИКЛ ----------
for group in ['China', 'Russia']:
    group_raw_path = os.path.join(RAW_BASE, group)
    if not os.path.isdir(group_raw_path):
        continue
    for cond_folder in os.listdir(group_raw_path):
        cond_path = os.path.join(group_raw_path, cond_folder)
        if not os.path.isdir(cond_path):
            continue
        stim_label = STIM_MAP.get(cond_folder.lower())
        if stim_label is None:
            continue
        for fname in os.listdir(cond_path):
            if fname.endswith('.set'):
                fpath = os.path.join(cond_path, fname)
                # Определяем выходную папку: D:/EEG_processed/<China/Russia>
                out_group_dir = os.path.join(OUT_BASE, group)
                process_and_save(fpath, stim_label, out_group_dir)

print('Сбор данных завершён!')