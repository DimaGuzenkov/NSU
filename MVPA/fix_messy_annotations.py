import os, re, mne, numpy as np, pandas as pd
from mne.time_frequency import psd_array_welch
import logging, warnings
warnings.filterwarnings('ignore')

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

logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(message)s')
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
            if not fname.endswith('.set'):
                continue
            fpath = os.path.join(cond_path, fname)
            fname_normalized = normalize_subject_id(os.path.basename(fpath))
            if any(m in fname_normalized for m in MONO_SUBJECTS):
                continue

            # Проверяем наличие мусорных аннотаций
            raw = load_raw(fpath)
            events, event_id = mne.events_from_annotations(raw)
            s1_code = find_event_code(event_id, 1)
            s2_code = find_event_code(event_id, 2)
            bound_code = event_id.get('boundary', None)

            # Находим "мусорные" коды: не S1, не S2, не boundary
            standard_codes = {s1_code, s2_code}
            if bound_code is not None:
                standard_codes.add(bound_code)
            messy_codes = set(event_id.values()) - standard_codes
            if not messy_codes:
                continue   # файл чистый, пропускаем

            logging.info(f'Найден файл с мусорными аннотациями: {fpath}')
            logging.info(f'  Мусорные коды: {messy_codes}')

            # --- Пересобираем CSV только для этого файла ---
            # Создаём массив событий без мусора
            all_codes = events[:, 2]
            all_samples = events[:, 0]
            clean_mask = np.isin(all_codes, list(standard_codes))
            clean_codes = all_codes[clean_mask]
            clean_samples = all_samples[clean_mask]

            # Интерпретация полярности
            inverted = (fpath in INVERTED_SET)
            if inverted:
                see_first, rest_first = s1_code, s2_code
            else:
                rest_first, see_first = s1_code, s2_code

            # --- НАРЕЗКА ИНТЕРВАЛОВ (аналогично 1_collect_final.py) ---
            intervals = []
            idx = 0
            while idx < len(clean_codes) and clean_codes[idx] not in (s1_code, s2_code):
                idx += 1
            if idx == len(clean_codes):
                continue

            first_code = clean_codes[idx]
            first_sample = clean_samples[idx]
            initial_state = 'see' if first_code == rest_first else 'rest'
            intervals.append((0, first_sample, initial_state))
            current_state = 'rest' if first_code == rest_first else 'see'
            current_start = first_sample
            idx += 1

            while idx < len(clean_codes):
                code = clean_codes[idx]
                sample = clean_samples[idx]
                if code == s1_code or code == s2_code:
                    intervals.append((current_start, sample, current_state))
                    current_state = 'rest' if code == rest_first else 'see'
                    current_start = sample
                elif code == bound_code:
                    intervals.append((current_start, sample, current_state))
                    next_idx = idx + 1
                    while next_idx < len(clean_codes) and clean_codes[next_idx] not in (s1_code, s2_code):
                        next_idx += 1
                    if next_idx < len(clean_codes):
                        next_code = clean_codes[next_idx]
                        state_after_boundary = 'see' if next_code == rest_first else 'rest'
                        intervals.append((sample, clean_samples[next_idx], state_after_boundary))
                        current_state = 'rest' if next_code == rest_first else 'see'
                        current_start = clean_samples[next_idx]
                        idx = next_idx
                    else:
                        break
                idx += 1
            intervals.append((current_start, len(raw.times), current_state))

            # --- НАРЕЗКА ОКОН И ВЫЧИСЛЕНИЕ ПРИЗНАКОВ ---
            avail = [ch for ch in VALID_CHANNELS if ch in raw.ch_names]
            raw.pick(avail)
            ch_names = raw.ch_names
            window_samples = int(WINDOW_SEC * raw.info['sfreq'])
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
                    psd, _ = psd_array_welch(all_wins, raw.info['sfreq'], fmin=fmin, fmax=fmax,
                                             n_fft=int(raw.info['sfreq']), verbose=False)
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
                    df['label'] = f'{stim_label}_{state}'
                    df['subject'] = fname_normalized
                    culture = 'China' if 'China' in fpath else 'Russia'
                    save_dir = os.path.join(OUT_BASE, culture, f'{stim_label}_{state}')
                    os.makedirs(save_dir, exist_ok=True)
                    df.to_csv(os.path.join(save_dir, f'{fname_normalized}.csv'), index=False)
                    results[state] = count

            logging.info(f'  Обновлён: see={results.get("see",0)}, rest={results.get("rest",0)}')

print('Точечная пересборка завершена.')