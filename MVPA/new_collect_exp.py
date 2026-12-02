import mne
import numpy as np
import pandas as pd
import os

from joblib import Parallel, delayed
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore')

import logging

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s',
    handlers=[
        logging.FileHandler('collect_experiments.log', mode='a'),  # дописывать в файл
        logging.StreamHandler()  # и на консоль
    ]
)
logger = logging.getLogger(__name__)

# ---------- БАЗОВЫЕ НАСТРОЙКИ ----------
RAW_BASE = 'D:/EEG/'
WINDOW_SEC = 2.0
OVERLAP = 0.0   # неперекрывающиеся окна

STIM_MAP = {'own_face':'own', 'own':'own',
            'other_face':'other', 'other':'other',
            'fon':'fon', 'fon1':'fon'}

VALID_CHANNELS = ['AF3','AF4','AF7','AF8','AFF1h','AFF2h','AFF5h','AFF6h',
                  'AFp1','AFp2','C1','C2','C3','C4','C5','C6','CCP1h','CCP2h',
                  'CCP3h','CCP4h','CCP5h','CCP6h','CP1','CP2','CP3','CP4','CP5',
                  'CP6','CPP1h','CPP2h','CPP3h','CPP4h','CPP5h','CPP6h','CPz',
                  'F1','F10','F2','F3','F4','F5','F6','F7','F8','F9','FC1','FC2',
                  'FC3','FC4','FC5','FC6','FCC1h','FCC2h','FCC3h','FCC4h','FCC5h',
                  'FCC6h','FCz','FFC1h','FFC2h','FFC3h','FFC4h','FFC5h','FFC6h',
                  'FFT10h','FFT7h','FFT8h','FFT9h','FT10','FT7','FT8','FT9',
                  'FTT10h','FTT7h','FTT8h','FTT9h','Fp1','Fp2','O1','O2','OI1h',
                  'OI2h','Oz','P1','P10','P2','P3','P4','P5','P6','P7','P8','P9',
                  'PO10','PO3','PO4','PO7','PO8','PO9','POO1','POO10h','POO2',
                  'POO9h','POz','PPO10h','PPO1h','PPO2h','PPO5h','PPO6h','PPO9h',
                  'Pz','T7','T8','TP10','TP7','TP8','TP9','TPP10h','TPP7h','TPP8h',
                  'TPP9h','TTP7h','TTP8h']

import re

def normalize_subject_id(filename):
    """
    Извлекает чистый ID субъекта из имени файла.
    Примеры:
      'Co_y6_003-face.csv' -> 'co_y6_003'
      'Mor_y1_001_own_face.csv' -> 'mor_y1_001'
      'Co_y6_020_owm_face.csv' -> 'co_y6_020'
    """
    # Убираем расширение
    basename = filename.rsplit('.', 1)[0]
    # Ищем паттерн: буквы_буквы_цифры (и возможно ещё что-то после цифр – отсекаем)
    match = re.match(r'^([A-Za-z]+_[a-z]+_\d+)', basename, re.IGNORECASE)
    if match:
        return match.group(1).lower()
    # Запасной вариант: если не подошло, берём первые три блока по '_' и убираем суффиксы
    parts = basename.split('_')
    if len(parts) >= 3:
        # В третьей части оставляем только цифры (убираем 'st', 'face', 'clean' и т.п.)
        digit_part = re.sub(r'\D.*', '', parts[2])
        core = f'{parts[0]}_{parts[1]}_{digit_part}'
        return core.lower()
    return basename.lower()

def find_event_code(event_id, number):
    target = f'S{number}'
    for key, val in event_id.items():
        if key.replace(' ', '') == target:
            return val
    return None

def load_raw_eeglab(filepath):
    # Определяем формат по сигнатуре HDF5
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

def process_one_file(filepath, stim_type, out_dir, params):
    """
    Обрабатывает один файл и сохраняет CSV. Возвращает имя файла для лога.
    """
    n_fft = params['n_fft']
    freq_bands = params['freq_bands']
    max_per_class = params['max_per_class']
    reject = params['reject']

    raw = load_raw_eeglab(filepath)
    sfreq = raw.info['sfreq']
    avail_ch = [ch for ch in VALID_CHANNELS if ch in raw.ch_names]
    raw.pick(avail_ch)
    ch_names = raw.ch_names

    events, event_id = mne.events_from_annotations(raw)
    s1_code = find_event_code(event_id, 1)
    s2_code = find_event_code(event_id, 2)
    if s1_code is None or s2_code is None:
        logger.warning(f'Пропущен {os.path.basename(filepath)}: нет меток S1/S2')
        return None

    # Строгие пары
    valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
    events_valid = events[valid_mask]
    samples = events_valid[:, 0]
    codes = events_valid[:, 2]

    intervals = []
    i = 0
    while i < len(samples) - 1:
        code1, code2 = codes[i], codes[i+1]
        start_samp, end_samp = samples[i], samples[i+1]
        if code1 == s1_code and code2 == s2_code:
            intervals.append((start_samp, end_samp, 'rest'))
        elif code1 == s2_code and code2 == s1_code:
            intervals.append((start_samp, end_samp, 'see'))
        i += 1

    window_samples = int(2.0 * sfreq)
    # Собираем данные отдельно для каждого состояния и диапазона
    data_see, data_rest = [], []
    for start_samp, end_samp, state in intervals:
        length = end_samp - start_samp
        n_windows = length // window_samples
        if n_windows == 0:
            continue
        # Нарезаем окна в батч
        windows_batch = []
        for w in range(n_windows):
            win_start = start_samp + w * window_samples
            win_end = win_start + window_samples
            windows_batch.append(raw.get_data(start=win_start, stop=win_end))
        if not windows_batch:
            continue
        windows_arr = np.stack(windows_batch)  # (n_windows, n_channels, n_times)

        # reject артефактов по всему батчу
        if reject is not None and 'eeg' in reject:
            peak_to_peak = np.ptp(windows_arr, axis=2)  # (n_windows, n_channels)
            reject_mask = np.any(peak_to_peak > reject['eeg'], axis=1)
            windows_arr = windows_arr[~reject_mask]
        if windows_arr.shape[0] == 0:
            continue

        # Ограничение количества окон
        if max_per_class is not None:
            if state == 'see':
                target = data_see
            else:
                target = data_rest
            if len(target) >= max_per_class:
                continue
            n_keep = min(windows_arr.shape[0], max_per_class - len(target))
            windows_arr = windows_arr[:n_keep]

        if state == 'see':
            data_see.append(windows_arr)
        else:
            data_rest.append(windows_arr)

    # Функция для вычисления признаков по накопленным окнам
    def compute_features(windows_list, state):
        if not windows_list:
            return None, None
        all_wins = np.concatenate(windows_list, axis=0)
        feature_parts = []
        col_names = []
        for band_name, (fmin, fmax) in freq_bands:
            psd, _ = psd_array_welch(all_wins, sfreq, fmin=fmin, fmax=fmax,
                                     n_fft=n_fft, verbose=False)
            alpha_pow = np.mean(psd, axis=-1)  # (n_windows, n_channels)
            feature_parts.append(alpha_pow)
            col_names.extend([f'{ch}_{band_name}' for ch in ch_names])
        X_state = np.hstack(feature_parts)
        df = pd.DataFrame(X_state, columns=col_names)
        df['label'] = f'{stim_type}_{state}'
        return df, all_wins.shape[0]

    # Обрабатываем see и rest
    results = {}
    for state, data_list in [('see', data_see), ('rest', data_rest)]:
        df, count = compute_features(data_list, state)
        if df is not None:
            fname = normalize_subject_id(os.path.basename(filepath))
            df['subject'] = fname
            culture = 'China' if 'China' in filepath else 'Russia'
            save_dir = os.path.join(out_dir, culture, f'{stim_type}_{state}')
            os.makedirs(save_dir, exist_ok=True)
            df.to_csv(os.path.join(save_dir, f'{fname}.csv'), index=False)
            results[state] = count
    logger.info(f'{os.path.basename(filepath)}: see={results.get("see", 0)}, rest={results.get("rest", 0)}')
    return filepath

experiments = {
    'A': {
        'out_dir': 'D:/EEG_processed_A_new',
        'n_fft': 2000,
        'freq_bands': [('alpha', (8, 13))],
        'max_per_class': None,
        'reject': dict(eeg=150e-6)
    },
    'B': {
        'out_dir': 'D:/EEG_processed_B_new',
        'n_fft': 1000,
        'freq_bands': [('theta', (4, 7)), ('alpha', (8, 13)),
                       ('beta', (13, 30)), ('gamma', (30, 45))],
        'max_per_class': None,
        'reject': dict(eeg=150e-6)
    },
    # 'C': {
    #     'out_dir': 'D:/EEG_processed_C',
    #     'n_fft': 2000,
    #     'freq_bands': [('theta', (4, 7)), ('alpha', (8, 13)),
    #                    ('beta', (13, 30)), ('gamma', (30, 45))],
    #     'max_per_class': None,
    #     'reject': dict(eeg=150e-6)
    # }
}

# В главном цикле замените двойной цикл на параллельный вызов:
if __name__ == '__main__':
    # настройка логирования
    logging.basicConfig(
        level=logging.INFO,
        format='%(asctime)s - %(levelname)s - %(message)s',
        handlers=[
            logging.FileHandler('collect_experiments.log', mode='a', encoding='utf-8'),
            logging.StreamHandler()
        ]
    )
    logger = logging.getLogger(__name__)

    # Список всех заданий
    tasks = []
    for exp_name, params in experiments.items():
        out_dir = params['out_dir']
        for group in ['China', 'Russia']:
            group_path = os.path.join(RAW_BASE, group)
            if not os.path.isdir(group_path):
                continue
            for cond_folder in os.listdir(group_path):
                cond_path = os.path.join(group_path, cond_folder)
                if not os.path.isdir(cond_path):
                    continue
                stim_label = STIM_MAP.get(cond_folder.lower())
                if stim_label is None:
                    continue
                for fname in os.listdir(cond_path):
                    if fname.endswith('.set'):
                        fpath = os.path.join(cond_path, fname)
                        tasks.append((fpath, stim_label, out_dir, params))

    # Параллельное выполнение
    Parallel(n_jobs=-1, verbose=10)(
        delayed(process_one_file)(fpath, stim, out_dir, params)
        for fpath, stim, out_dir, params in tasks
    )
# ---------- КОНФИГУРАЦИИ ЭКСПЕРИМЕНТОВ ----------


# ---------- ЗАПУСК ----------
# for exp_name, params in experiments.items():
#     logger.info(f'\n=== Эксперимент {exp_name}: {params["out_dir"]} ===')
#     for group in ['China', 'Russia']:
#         group_path = os.path.join(RAW_BASE, group)
#         if not os.path.isdir(group_path):
#             continue
#         for cond_folder in os.listdir(group_path):
#             cond_path = os.path.join(group_path, cond_folder)
#             if not os.path.isdir(cond_path):
#                 continue
#             stim_label = STIM_MAP.get(cond_folder.lower())
#             if stim_label is None:
#                 continue
#             for fname in os.listdir(cond_path):
#                 if fname.endswith('.set'):
#                     fpath = os.path.join(cond_path, fname)
#                     process_and_save(
#                         filepath=fpath,
#                         stim_type=stim_label,
#                         out_dir=params['out_dir'],
#                         n_fft=params['n_fft'],
#                         freq_bands=params['freq_bands'],
#                         max_per_class=params['max_per_class'],
#                         reject=params['reject']
#                     )
#     logger.info(f'Эксперимент {exp_name} завершён.')
#
# logger.info('\nВсе три эксперимента собраны.')