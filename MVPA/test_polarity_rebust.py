import os
import mne
import numpy as np
import pandas as pd
from scipy.stats import ttest_ind
from mne.time_frequency import psd_array_welch

BASE = 'D:/EEG/'
OUTPUT = 'polarity_robust.csv'

def load_raw(filepath):
    try:
        with open(filepath, 'rb') as f:
            sig = f.read(8)
        is_hdf5 = (sig == b'\x89HDF\r\n\x1a\n')
    except:
        is_hdf5 = False
    if is_hdf5:
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False, reader='pymatreader')
    else:
        return mne.io.read_raw_eeglab(filepath, preload=True, verbose=False)

def find_code(event_id, num):
    target = f'S{num}'
    for k, v in event_id.items():
        if k.replace(' ', '') == target:
            return v
    return None

def robust_polarity_check(filepath):
    raw = load_raw(filepath)
    sfreq = raw.info['sfreq']
    # Используем все доступные каналы из VALID_CHANNELS
    valid = ['AF3','AF4','AF7','AF8','AFF1h','AFF2h','AFF5h','AFF6h','AFp1','AFp2',
             'C1','C2','C3','C4','C5','C6','CCP1h','CCP2h','CCP3h','CCP4h','CCP5h','CCP6h',
             'CP1','CP2','CP3','CP4','CP5','CP6','CPP1h','CPP2h','CPP3h','CPP4h','CPP5h','CPP6h','CPz',
             'F1','F10','F2','F3','F4','F5','F6','F7','F8','F9','FC1','FC2','FC3','FC4','FC5','FC6',
             'FCC1h','FCC2h','FCC3h','FCC4h','FCC5h','FCC6h','FCz','FFC1h','FFC2h','FFC3h','FFC4h',
             'FFC5h','FFC6h','FFT10h','FFT7h','FFT8h','FFT9h','FT10','FT7','FT8','FT9','FTT10h',
             'FTT7h','FTT8h','FTT9h','Fp1','Fp2','O1','O2','OI1h','OI2h','Oz','P1','P10','P2','P3',
             'P4','P5','P6','P7','P8','P9','PO10','PO3','PO4','PO7','PO8','PO9','POO1','POO10h','POO2',
             'POO9h','POz','PPO10h','PPO1h','PPO2h','PPO5h','PPO6h','PPO9h','Pz','T7','T8','TP10',
             'TP7','TP8','TP9','TPP10h','TPP7h','TPP8h','TPP9h','TTP7h','TTP8h']
    avail = [ch for ch in valid if ch in raw.ch_names]
    if len(avail) < 10:
        return None
    raw.pick(avail)

    events, event_id = mne.events_from_annotations(raw)
    s1_code = find_code(event_id, 1)
    s2_code = find_code(event_id, 2)
    if s1_code is None or s2_code is None:
        return None

    # Строгие пары (как в сборе данных)
    ev_valid = events[np.isin(events[:,2], [s1_code, s2_code])]
    samples = ev_valid[:,0]
    codes = ev_valid[:,2]
    intervals = []
    i = 0
    while i < len(samples)-1:
        code1, code2 = codes[i], codes[i+1]
        start_samp, end_samp = samples[i], samples[i+1]
        if code1 == s1_code and code2 == s2_code:
            intervals.append((start_samp, end_samp, 'rest'))
        elif code1 == s2_code and code2 == s1_code:
            intervals.append((start_samp, end_samp, 'see'))
        i += 1

    window_samples = int(2.0 * sfreq)
    see_powers, rest_powers = [], []

    for start_samp, end_samp, state in intervals:
        length = end_samp - start_samp
        n_windows = length // window_samples
        if n_windows == 0:
            continue
        # Нарезаем окна батчем для скорости
        batch = []
        for w in range(n_windows):
            win_start = start_samp + w * window_samples
            win_end = win_start + window_samples
            batch.append(raw.get_data(start=win_start, stop=win_end))
        if not batch:
            continue
        batch = np.stack(batch)  # (n_win, n_chan, n_time)
        # reject артефакты (150 мкВ)
        ptp = np.ptp(batch, axis=2)
        reject_mask = np.any(ptp > 150e-6, axis=1)
        batch = batch[~reject_mask]
        if batch.shape[0] == 0:
            continue
        # Альфа-мощность каждого окна
        psd, _ = psd_array_welch(batch, sfreq, fmin=8, fmax=13, n_fft=int(sfreq), verbose=False)
        alpha = np.mean(psd, axis=(1,2))  # среднее по каналам и частотам -> (n_win,)
        if state == 'see':
            see_powers.extend(alpha)
        else:
            rest_powers.extend(alpha)

    if len(see_powers) < 5 or len(rest_powers) < 5:
        return None

    # t-тест
    t_stat, p_val = ttest_ind(rest_powers, see_powers, equal_var=False)
    mean_rest = np.mean(rest_powers)
    mean_see = np.mean(see_powers)

    if p_val < 0.05:
        if mean_rest > mean_see:
            polarity = 'normal'    # S1=see, S2=rest (наша гипотеза)
        else:
            polarity = 'inverted'
    else:
        polarity = 'uncertain'

    return {
        'file': filepath,
        'mean_see': mean_see,
        'mean_rest': mean_rest,
        'p_value': p_val,
        'polarity': polarity,
        'n_see': len(see_powers),
        'n_rest': len(rest_powers)
    }

# Обход всех файлов
records = []
for group in ['China', 'Russia']:
    group_path = os.path.join(BASE, group)
    if not os.path.isdir(group_path):
        continue
    for cond_folder in os.listdir(group_path):
        cond_path = os.path.join(group_path, cond_folder)
        if not os.path.isdir(cond_path):
            continue
        for fname in os.listdir(cond_path):
            if not fname.endswith('.set'):
                continue
            fpath = os.path.join(cond_path, fname)
            print(f'Проверка: {group}/{cond_folder}/{fname}')
            res = robust_polarity_check(fpath)
            if res:
                res['group'] = group
                records.append(res)

df = pd.DataFrame(records)
df.to_csv(OUTPUT, index=False)
print(f'\nГотово. Проверено {len(df)} файлов.')
print(df['polarity'].value_counts())
print(df.groupby(['group','polarity']).size())
