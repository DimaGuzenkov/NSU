import mne
import numpy as np

# Загрузи один файл (например, собственное лицо первого китайского испытуемого)
file_path = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
raw = mne.io.read_raw_eeglab(file_path, preload=True)

print("Каналы:", raw.ch_names[:20], "...")  # покажет первые 20 названий
print("Частота дискретизации:", raw.info['sfreq'])
print("Длительность записи (сек):", raw.times[-1])

# Извлечение событий из аннотаций (это текстовые или числовые метки в данных EEGLAB)
events, event_id = mne.events_from_annotations(raw)
print("\nСловарь событий (event_id):", event_id)
print("Первые 10 событий (время в сэмплах, длительность, код):")
print(events[:10])