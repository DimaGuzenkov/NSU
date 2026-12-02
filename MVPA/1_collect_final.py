import os, re, mne, numpy as np, pandas as pd
from mne.time_frequency import psd_array_welch
import logging, warnings
warnings.filterwarnings('ignore')

# ---------- НАСТРОЙКИ ----------
RAW_BASE = 'D:/EEG/'
OUT_BASE = 'D:/EEG_processed_final'
WINDOW_SEC = 2.0
FREQ_BANDS = [('theta', 4, 7), ('alpha', 8, 13), ('beta', 13, 30), ('gamma', 30, 45)]

VALID_CHANNELS = [
    'AF3','AF4','AF7','AF8','AFF1h','AFF2h','AFF5h','AFF6h','AFp1','AFp2',
    'C1','C2','C3','C4','C5','C6','CCP1h','CCP2h','CCP3h','CCP4h','CCP5h','CCP6h',
    'CP1','CP2','CP3','CP4','CP5','CP6','CPP1h','CPP2h','CPP3h','CPP4h','CPP5h','CPP6h','CPz',
    'F1','F10','F2','F3','F4','F5','F6','F7','F8','F9','FC1','FC2','FC3','FC4','FC5','FC6',
    'FCC1h','FCC2h','FCC3h','FCC4h','FCC5h','FCC6h','FCz','FFC1h','FFC2h','FFC3h','FFC4h',
    'FFC5h','FFC6h','FFT10h','FFT7h','FFT8h','FFT9h','FT10','FT7','FT8','FT9','FTT10h',
    'FTT7h','FTT8h','FTT9h','Fp1','Fp2','O1','O2','OI1h','OI2h','Oz','P1','P10','P2','P3',
    'P4','P5','P6','P7','P8','P9','PO10','PO3','PO4','PO7','PO8','PO9','POO1','POO10h','POO2',
    'POO9h','POz','PPO10h','PPO1h','PPO2h','PPO5h','PPO6h','PPO9h','Pz','T7','T8','TP10',
    'TP7','TP8','TP9','TPP10h','TPP7h','TPP8h','TPP9h','TTP7h','TTP8h',
    'Cz', 'Fpz', 'I1', 'I2', 'AFz', 'O9', 'O10'
]

MONO_SUBJECTS = ['co_y6_mono_001', 'co_y6_mono_002']

# ---------- ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ ----------
def normalize_subject_id(filename):
    basename = os.path.basename(filename).rsplit('.', 1)[0]
    match = re.match(r'^([A-Za-z]+_[a-z]+_\d+)', basename, re.IGNORECASE)
    if match:
        return match.group(1).lower()
    parts = basename.split('_')
    if len(parts) >= 3:
        digit_part = re.sub(r'\D.*', '', parts[2])
        return f'{parts[0]}_{parts[1]}_{digit_part}'.lower()
    return basename.lower()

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

def find_event_code(event_id, num):
    target = f'S{num}'
    for k, v in event_id.items():
        if k.replace(' ', '') == target:
            return v
    return None

# ---------- ЧТЕНИЕ СПИСКА ИНВЕРТИРОВАННЫХ ФАЙЛОВ ----------
INVERTED_SET = set()
if os.path.exists('inverted_files_full.csv'):
    inv_df = pd.read_csv('inverted_files_full.csv')
    INVERTED_SET = set(inv_df[inv_df['polarity'] == 'inverted']['file'].str.replace('\\', '/'))

# ---------- ОБРАБОТКА ОДНОГО ФАЙЛА ----------
def process_one_file(filepath, stim_type):
    fname = normalize_subject_id(os.path.basename(filepath))
    if any(m in fname for m in MONO_SUBJECTS):
        return None

    raw = load_raw(filepath)
    sfreq = raw.info['sfreq']
    avail = [ch for ch in VALID_CHANNELS if ch in raw.ch_names]
    raw.pick(avail)
    ch_names = raw.ch_names

    events, event_id = mne.events_from_annotations(raw)
    s1_code = find_event_code(event_id, 1)
    s2_code = find_event_code(event_id, 2)
    bound_code = event_id.get('boundary', None)
    if s1_code is None or s2_code is None:
        return None

    # Полярность
    inverted = (filepath in INVERTED_SET)
    if inverted:
        see_first, rest_first = s1_code, s2_code
    else:
        rest_first, see_first = s1_code, s2_code

    # ---------- ОБРАБОТКА С УЧЁТОМ BOUNDARY ----------
    all_codes = events[:, 2]
    all_samples = events[:, 0]

    intervals = []
    idx = 0
    while idx < len(all_codes) and all_codes[idx] not in (s1_code, s2_code):
        idx += 1
    if idx == len(all_codes):
        return None

    first_code = all_codes[idx]
    first_sample = all_samples[idx]
    if first_code == rest_first:
        initial_state = 'see'
    else:
        initial_state = 'rest'
    intervals.append((0, first_sample, initial_state))

    current_state = 'rest' if first_code == rest_first else 'see'
    current_start = first_sample
    idx += 1

    while idx < len(all_codes):
        code = all_codes[idx]
        sample = all_samples[idx]

        if code == s1_code or code == s2_code:
            intervals.append((current_start, sample, current_state))
            current_state = 'rest' if code == rest_first else 'see'
            current_start = sample
        elif code == bound_code:
            intervals.append((current_start, sample, current_state))
            next_idx = idx + 1
            while next_idx < len(all_codes) and all_codes[next_idx] not in (s1_code, s2_code):
                next_idx += 1
            if next_idx < len(all_codes):
                next_code = all_codes[next_idx]
                state_after_boundary = 'see' if next_code == rest_first else 'rest'
                intervals.append((sample, all_samples[next_idx], state_after_boundary))
                current_state = 'rest' if next_code == rest_first else 'see'
                current_start = all_samples[next_idx]
                idx = next_idx
            else:
                break
        idx += 1

    intervals.append((current_start, len(raw.times), current_state))
    # -------------------------------------------------------------

    window_samples = int(WINDOW_SEC * sfreq)
    data_see, data_rest = [], []

    for start_samp, end_samp, state in intervals:
        length = end_samp - start_samp
        n_windows = length // window_samples
        if n_windows == 0:
            continue
        batch = []
        for w in range(n_windows):
            win_start = start_samp + w * window_samples
            win_end = win_start + window_samples
            batch.append(raw.get_data(start=win_start, stop=win_end))
        if not batch:
            continue
        batch = np.stack(batch)
        ptp = np.ptp(batch, axis=2)
        reject_mask = np.any(ptp > 150e-6, axis=1)
        batch = batch[~reject_mask]
        if batch.shape[0] == 0:
            continue
        if state == 'see':
            data_see.append(batch)
        else:
            data_rest.append(batch)

    def compute_features(data_list):
        if not data_list:
            return None, 0
        all_wins = np.concatenate(data_list, axis=0)
        feature_parts = []
        col_names = []
        for band_name, fmin, fmax in FREQ_BANDS:
            psd, _ = psd_array_welch(all_wins, sfreq, fmin=fmin, fmax=fmax,
                                     n_fft=int(sfreq), verbose=False)
            power = np.mean(psd, axis=-1)
            feature_parts.append(power)
            col_names.extend([f'{ch}_{band_name}' for ch in ch_names])
        X = np.hstack(feature_parts)
        df = pd.DataFrame(X, columns=col_names)
        return df, all_wins.shape[0]

    results = {}
    for state, data_list in [('see', data_see), ('rest', data_rest)]:
        df, count = compute_features(data_list)
        if df is not None and count > 0:
            df['label'] = f'{stim_type}_{state}'
            df['subject'] = fname
            culture = 'China' if 'China' in filepath else 'Russia'
            save_dir = os.path.join(OUT_BASE, culture, f'{stim_type}_{state}')
            os.makedirs(save_dir, exist_ok=True)
            df.to_csv(os.path.join(save_dir, f'{fname}.csv'), index=False)
            results[state] = count

    logging.info(f'{os.path.basename(filepath)}: see={results.get("see",0)}, rest={results.get("rest",0)}')
    return filepath

# ---------- ГЛАВНЫЙ ЦИКЛ (ПОСЛЕДОВАТЕЛЬНЫЙ) ----------
if __name__ == '__main__':
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(message)s')
    tasks = []
    STIM_MAP = {'own_face':'own', 'own':'own', 'other_face':'other', 'other':'other', 'fon':'fon', 'fon1':'fon'}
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
                    tasks.append((os.path.join(cond_path, fname), stim_label))

    print(f'Всего файлов: {len(tasks)}')
    for fp, stim in tasks:
        process_one_file(fp, stim)

    print('Сбор завершён.')