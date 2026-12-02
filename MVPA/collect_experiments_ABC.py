import mne
import numpy as np
import pandas as pd
import os
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore')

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

def process_and_save(filepath, stim_type, out_dir, n_fft, freq_bands, max_per_class, reject):
    raw = load_raw_eeglab(filepath)
    sfreq = raw.info['sfreq']
    # Оставляем только валидные каналы из списка (которые есть в записи)
    avail_ch = [ch for ch in VALID_CHANNELS if ch in raw.ch_names]
    raw.pick(avail_ch)
    ch_names = raw.ch_names

    events, event_id = mne.events_from_annotations(raw)
    s1_code = find_event_code(event_id, 1)
    s2_code = find_event_code(event_id, 2)
    if s1_code is None or s2_code is None:
        return

    # Массив состояний (упрощённо, без boundary, если они есть – игнорируем)
    valid_mask = np.isin(events[:, 2], [s1_code, s2_code])
    events_valid = events[valid_mask]
    if len(events_valid) == 0:
        return
    event_samples = events_valid[:, 0]
    event_codes = events_valid[:, 2]

    if event_codes[0] == s1_code:
        initial_state = 'see'
    else:
        initial_state = 'rest'

    intervals = [(0, event_samples[0], initial_state)]
    for i in range(len(event_samples)):
        start_s = event_samples[i]
        end_s = event_samples[i+1] if i+1 < len(event_samples) else len(raw.times)
        state = 'rest' if event_codes[i] == s1_code else 'see'
        intervals.append((start_s, end_s, state))

    window_samples = int(WINDOW_SEC * sfreq)
    # Инициализация словарей для каждого диапазона и состояния
    X_lists = {}
    for state in ['see', 'rest']:
        for band_name, (fmin, fmax) in freq_bands:
            key = f'{state}_{band_name}_{fmin}-{fmax}'
            X_lists[key] = []

    counts = {'see': 0, 'rest': 0}

    for start_samp, end_samp, state in intervals:
        length = end_samp - start_samp
        n_windows = length // window_samples
        if n_windows == 0:
            continue
        for w in range(n_windows):
            if max_per_class is not None and counts[state] >= max_per_class:
                continue
            win_start = start_samp + w * window_samples
            win_end = win_start + window_samples
            epoch = raw.get_data(start=win_start, stop=win_end)  # (n_ch, n_times)
            # reject артефакты
            if reject is not None and 'eeg' in reject:
                if np.any(np.ptp(epoch, axis=1) > reject['eeg']):
                    continue
            # вычисляем мощность в каждом диапазоне
            for band_name, (fmin, fmax) in freq_bands:
                psd, _ = psd_array_welch(epoch[np.newaxis, :, :], sfreq,
                                         fmin=fmin, fmax=fmax, n_fft=n_fft,
                                         verbose=False)
                power = np.mean(psd[0], axis=-1)
                key = f'{state}_{band_name}_{fmin}-{fmax}'
                X_lists[key].append(power)
            counts[state] += 1

    # Сохранение
    for state in ['see', 'rest']:
        feature_arrays = []
        col_names = []
        for band_name, (fmin, fmax) in freq_bands:
            key = f'{state}_{band_name}_{fmin}-{fmax}'
            if len(X_lists[key]) == 0:
                continue
            arr = np.array(X_lists[key])
            feature_arrays.append(arr)
            col_names.extend([f'{ch}_{band_name}' for ch in ch_names])
        if not feature_arrays:
            continue
        X_state = np.hstack(feature_arrays)
        df = pd.DataFrame(X_state, columns=col_names)
        df['label'] = f'{stim_type}_{state}'
        # ID субъекта
        fname = os.path.basename(filepath).split('.')[0]
        for suf in ['_fon1', '_fon', '_other_face', '_own_face', '_other', '_own',
                    '_other-face', '_otherface', '_own-face', '_ownface', '_Fon1',
                    '_Other_face', '_Own_face', '_clean', '_str']:
            if suf in fname:
                fname = fname.replace(suf, '')
        df['subject'] = fname
        # Определение культуры
        if 'China' in filepath:
            culture = 'China'
        elif 'Russia' in filepath:
            culture = 'Russia'
        else:
            culture = 'Unknown'
        save_dir = os.path.join(out_dir, culture, f'{stim_type}_{state}')
        os.makedirs(save_dir, exist_ok=True)
        df.to_csv(os.path.join(save_dir, f'{fname}.csv'), index=False)

    print(f'Обработан {os.path.basename(filepath)}: see={counts["see"]}, rest={counts["rest"]}')

# ---------- КОНФИГУРАЦИИ ЭКСПЕРИМЕНТОВ ----------
experiments = {
    'A': {
        'out_dir': 'D:/EEG_processed_A',
        'n_fft': 2000,
        'freq_bands': [('alpha', (8, 13))],
        'max_per_class': None,
        'reject': dict(eeg=150e-6)
    },
    'B': {
        'out_dir': 'D:/EEG_processed_B',
        'n_fft': 1000,
        'freq_bands': [('theta', (4, 7)), ('alpha', (8, 13)),
                       ('beta', (13, 30)), ('gamma', (30, 45))],
        'max_per_class': None,
        'reject': dict(eeg=150e-6)
    },
    'C': {
        'out_dir': 'D:/EEG_processed_C',
        'n_fft': 2000,
        'freq_bands': [('theta', (4, 7)), ('alpha', (8, 13)),
                       ('beta', (13, 30)), ('gamma', (30, 45))],
        'max_per_class': None,
        'reject': dict(eeg=150e-6)
    }
}

# ---------- ЗАПУСК ----------
for exp_name, params in experiments.items():
    print(f'\n=== Эксперимент {exp_name}: {params["out_dir"]} ===')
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
                    process_and_save(
                        filepath=fpath,
                        stim_type=stim_label,
                        out_dir=params['out_dir'],
                        n_fft=params['n_fft'],
                        freq_bands=params['freq_bands'],
                        max_per_class=params['max_per_class'],
                        reject=params['reject']
                    )
    print(f'Эксперимент {exp_name} завершён.')

print('\nВсе три эксперимента собраны.')