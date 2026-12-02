import os
import mne
import numpy as np
import pandas as pd
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore', category=UserWarning, module='pymatreader')
warnings.filterwarnings('ignore', category=UserWarning, module='mne')

BASE = 'D:/EEG/'
OUTPUT = 'polarity_report.csv'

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

def check_polarity(filepath):
    raw = load_raw(filepath)
    sfreq = raw.info['sfreq']
    occ = [ch for ch in ['Oz', 'O1', 'O2'] if ch in raw.ch_names]
    if not occ:
        return None

    events, event_id = mne.events_from_annotations(raw)
    s1 = find_code(event_id, 1)
    s2 = find_code(event_id, 2)
    if s1 is None or s2 is None:
        return None

    # Эпохи 0–2 сек после меток
    tmax_samp = int(2.0 * sfreq)
    picks = mne.pick_channels(raw.ch_names, occ)

    def alpha_power(code):
        samps = events[events[:,2]==code, 0]
        epochs = []
        for s in samps:
            if s + tmax_samp < len(raw.times):
                # Берём только затылочные каналы
                epochs.append(raw.get_data(picks=picks, start=s, stop=s+tmax_samp))
        if not epochs:
            return 0
        data = np.stack(epochs)  # (n_epochs, n_occ_channels, n_times)
        # Безопасная длина БПФ
        n_fft = min(int(sfreq), data.shape[-1])
        psd, _ = psd_array_welch(data, sfreq, fmin=8, fmax=13, n_fft=n_fft, verbose=False)
        return np.mean(psd)

    pow_s1 = alpha_power(s1)
    pow_s2 = alpha_power(s2)
    polarity = 'normal' if pow_s2 > pow_s1 else 'inverted'
    return {'file': filepath, 'pow_s1': pow_s1, 'pow_s2': pow_s2, 'polarity': polarity}

# Сканирование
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
            res = check_polarity(fpath)
            if res:
                res['group'] = group
                records.append(res)

df = pd.DataFrame(records)
df.to_csv(OUTPUT, index=False)
print(f'Проверено {len(df)} файлов.')
print(f'Normal:   {(df["polarity"]=="normal").sum()}')
print(f'Inverted: {(df["polarity"]=="inverted").sum()}')
print(df.groupby(['group','polarity']).size())