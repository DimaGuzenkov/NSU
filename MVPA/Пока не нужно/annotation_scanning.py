import os
import mne
import warnings

# Suppress pymatreader warnings about complex objects (UserWarning from pymatreader.utils)
warnings.filterwarnings("ignore", category=UserWarning, module="pymatreader.utils")

# Suppress MNE's RuntimeWarning about 'boundary' events
warnings.filterwarnings("ignore", message=".*boundary.*")

base = 'D:/EEG/'
for group in ['China', 'Russia']:
    group_path = os.path.join(base, group)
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
            try:
                raw = mne.io.read_raw_eeglab(fpath, preload=False, verbose=False)
                # Попытка определить reader для HDF5 не обязательна
            except:
                continue
            events, event_id = mne.events_from_annotations(raw)
            keys = list(event_id.keys())
            has_s1 = any('S1' in k.replace(' ', '') for k in keys)
            has_s2 = any('S2' in k.replace(' ', '') for k in keys)
            # Выводим только если есть что-то необычное или отсутствуют S1/S2
            unusual = [k for k in keys if 'S1' not in k.replace(' ', '') and 'S2' not in k.replace(' ', '') and k != 'boundary']
            if not has_s1 or not has_s2 or unusual:
                print(f'{group}/{cond_folder}/{fname}: S1={has_s1}, S2={has_s2}, unusual={unusual}')