import os
import mne
import warnings
from concurrent.futures import ThreadPoolExecutor, as_completed

warnings.filterwarnings("ignore", category=UserWarning, module="pymatreader.utils")
warnings.filterwarnings("ignore", message=".*boundary.*")

def process_file(fpath, group, cond_folder, fname):
    try:
        raw = mne.io.read_raw_eeglab(fpath, preload=False, verbose=False)
        descriptions = raw.annotations.description
        has_s1 = any('S1' in d for d in descriptions)
        has_s2 = any('S2' in d for d in descriptions)
        unusual = [d for d in descriptions if 'S1' not in d and 'S2' not in d and d != 'boundary']
        if not has_s1 or not has_s2 or unusual:
            return f'{group}/{cond_folder}/{fname}: S1={has_s1}, S2={has_s2}, unusual={unusual}'
    except Exception:
        return None
    return None

base = 'D:/EEG/'
tasks = []
with ThreadPoolExecutor(max_workers=4) as executor:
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
                tasks.append(executor.submit(process_file, fpath, group, cond_folder, fname))
    for future in as_completed(tasks):
        result = future.result()
        if result:
            print(result)