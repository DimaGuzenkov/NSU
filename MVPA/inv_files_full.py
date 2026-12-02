import os, mne, numpy as np, pandas as pd
from scipy.stats import ttest_ind, ttest_rel
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG/'
OUTPUT = 'inverted_files_full.csv'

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


# def foo():
records = []
total_files = 0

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
            # ----- обработка одного файла -----
            raw = load_raw(fpath)
            sfreq = raw.info['sfreq']
            occ = [ch for ch in ['Oz', 'O1', 'O2'] if ch in raw.ch_names]
            if not occ:
                continue
            raw.pick(occ)  # оставляем только затылочные каналы

            events, event_id = mne.events_from_annotations(raw)
            s1 = find_code(event_id, 1)
            s2 = find_code(event_id, 2)
            if s1 is None or s2 is None:
                continue

            def alpha_power(code):
                samps = events[events[:, 2] == code, 0]
                epochs = []
                for s in samps:
                    if s + int(2.0 * sfreq) < len(raw.times):
                        epochs.append(raw.get_data(start=s, stop=s + int(2.0 * sfreq)))
                # if len(epochs) < 5:
                #     return []
                data = np.stack(epochs)
                psd, _ = psd_array_welch(data, sfreq, fmin=8, fmax=13, n_fft=int(sfreq), verbose=False)
                return np.mean(psd, axis=(1, 2))  # мощность каждой эпохи

            p1 = alpha_power(s1)
            p2 = alpha_power(s2)
            # if len(p1) < 5 or len(p2) < 5:
            #     continue

            n_min = min(len(p1), len(p2))
            p1 = p1[:n_min]
            p2 = p2[:n_min]

            t_stat, p_val = ttest_rel(p1, p2)
            mean1, mean2 = np.mean(p1), np.mean(p2)
            polarity = 'inverted' if (p_val < 0.05 and mean2 < mean1) else 'normal'

            records.append({
                'file': fpath,
                'group': group,
                'mean_S1': mean1,
                'mean_S2': mean2,
                'p_value': p_val,
                'polarity': polarity
            })
            total_files += 1
            if total_files % 20 == 0:
                print(f'Обработано {total_files} файлов...')

# Сохраняем результат
df = pd.DataFrame(records)
df.to_csv(OUTPUT, index=False)
print(f'\nПолная проверка завершена. Всего файлов: {len(df)}')
print('Распределение полярности:')
print(df['polarity'].value_counts())