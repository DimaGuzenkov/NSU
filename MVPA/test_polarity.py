import mne
import numpy as np

def check_polarity(filepath):
    # Загрузка (используем ваш универсальный лоадер)
    try:
        with open(filepath, 'rb') as f:
            sig = f.read(8)
        is_hdf5 = (sig == b'\x89HDF\r\n\x1a\n')
    except:
        is_hdf5 = False
    if is_hdf5:
        raw = mne.io.read_raw_eeglab(filepath, preload=True, verbose=False, reader='pymatreader')
    else:
        raw = mne.io.read_raw_eeglab(filepath, preload=True, verbose=False)

    sfreq = raw.info['sfreq']
    # Берём затылочный канал (Oz, O1, O2) или среднее по затылочным
    occ_chans = [ch for ch in ['Oz', 'O1', 'O2'] if ch in raw.ch_names]
    if not occ_chans:
        occ_chans = [raw.ch_names[-1]]  # последний канал как fallback
    print(f"Используем каналы: {occ_chans}")

    events, event_id = mne.events_from_annotations(raw)
    def find_code(num):
        target = f'S{num}'
        for k, v in event_id.items():
            if k.replace(' ', '') == target:
                return v
        return None
    s1_code = find_code(1)
    s2_code = find_code(2)
    if s1_code is None or s2_code is None:
        print("S1/S2 не найдены")
        return

    # Извлекаем данные сразу после каждой метки (0–2 сек)
    tmin, tmax = 0.0, 2.0
    picks = mne.pick_channels(raw.ch_names, occ_chans)

    # Собираем PSD после S1 (сразу только выбранные каналы)
    s1_epochs = []
    for s in events[events[:, 2] == s1_code, 0]:
        if s + int(tmax * sfreq) < len(raw.times):
            # Добавляем picks в get_data
            s1_epochs.append(raw.get_data(picks=picks, start=s, stop=s + int(tmax * sfreq)))

    s2_epochs = []
    for s in events[events[:, 2] == s2_code, 0]:
        if s + int(tmax * sfreq) < len(raw.times):
            s2_epochs.append(raw.get_data(picks=picks, start=s, stop=s + int(tmax * sfreq)))

    if not s1_epochs or not s2_epochs:
        print("Нет эпох для анализа")
        return

    # Считаем среднюю альфа-мощность (8-13 Гц) в затылочных каналах
    from mne.time_frequency import psd_array_welch
    def alpha_power(epoch_list):
        if not epoch_list:
            return 0
        data = np.stack(epoch_list)  # (n_epochs, n_channels_selected, n_times)
        # Убираем picks; данные уже содержат только нужные каналы
        psd, _ = psd_array_welch(data, sfreq, fmin=8, fmax=13, n_fft=int(sfreq), verbose=False)
        return np.mean(psd)

    pow_s1 = alpha_power(s1_epochs)
    pow_s2 = alpha_power(s2_epochs)
    print(f"Средняя альфа-мощность после S1: {pow_s1:.3e}")
    print(f"Средняя альфа-мощность после S2: {pow_s2:.3e}")

    if pow_s2 > pow_s1:
        print("✅ НОРМАЛЬНАЯ полярность: S1=see (открыты), S2=rest (закрыты)")
    else:
        print("⚠️ ИНВЕРТИРОВАННАЯ полярность: S1=rest (закрыты), S2=see (открыты)")

# Запусти для тестовых файлов
check_polarity('D:/EEG/Russia/own/Co_y6_052_ownface_clean.set')
check_polarity('D:/EEG/Russia/own/Co_y6_022_ownface.set')