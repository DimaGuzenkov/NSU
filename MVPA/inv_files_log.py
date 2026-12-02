import os, mne, numpy as np, pandas as pd
from scipy.stats import ttest_ind
from mne.time_frequency import psd_array_welch
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG/'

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

problems = []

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

            raw = load_raw(fpath)
            sfreq = raw.info['sfreq']

            # 1. Затылочные каналы
            occ = [ch for ch in ['Oz', 'O1', 'O2'] if ch in raw.ch_names]
            if not occ:
                print(fpath, " no occipital channels")
                problems.append((fpath, 'no occipital channels'))
                continue

            # 2. Метки
            events, event_id = mne.events_from_annotations(raw)
            s1 = find_code(event_id, 1)
            s2 = find_code(event_id, 2)
            if s1 is None or s2 is None:
                print(fpath, " no S1/S2")
                problems.append((fpath, 'no S1/S2'))
                continue

            # 3. Количество эпох после меток
            raw.pick(occ)
            def count_epochs(code):
                samps = events[events[:,2] == code, 0]
                n = 0
                for s in samps:
                    if s + int(2.0*sfreq) < len(raw.times):
                        n += 1
                return n
            n1 = count_epochs(s1)
            n2 = count_epochs(s2)
            if n1 < 5 or n2 < 5:
                print(fpath, f' too few epochs (S1={n1}, S2={n2})')
                problems.append((fpath, f'too few epochs (S1={n1}, S2={n2})'))
                # continue

            # Если дошли сюда — файл должен был быть обработан успешно
            # Но вы всё равно можете вычислить полярность и записать
            def alpha_power(code):
                samps = events[events[:,2]==code, 0]
                epochs = []
                for s in samps:
                    if s + int(2.0*sfreq) < len(raw.times):
                        epochs.append(raw.get_data(start=s, stop=s+int(2.0*sfreq)))
                data = np.stack(epochs)
                psd, _ = psd_array_welch(data, sfreq, fmin=8, fmax=13, n_fft=int(sfreq), verbose=False)
                return list(np.mean(psd, axis=(1,2)))
            p1 = alpha_power(s1)
            p2 = alpha_power(s2)
            t_stat, p_val = ttest_ind(p1, p2)
            mean1, mean2 = np.mean(p1), np.mean(p2)
            polarity = 'inverted' if (p_val < 0.05 and mean2 < mean1) else 'normal'
            # просто считаем, что обработан

if not problems:
    print('Все файлы успешно прошли бы проверку.')
else:
    dfp = pd.DataFrame(problems, columns=['file','reason'])
    print(f'Проблемных файлов: {len(dfp)}')
    print(dfp['reason'].value_counts())
    dfp.to_csv('polarity_issues.csv', index=False)
    print('Список сохранён в polarity_issues.csv')