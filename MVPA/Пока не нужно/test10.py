import mne

# Загрузка сырых данных (Raw)
raw = mne.io.read_raw_eeglab('D:/EEG/China/fon/Co_sin_001_fon1.set', preload=True)

# Если это эпохи (Epochs)
epochs = mne.read_epochs_eeglab('D:/EEG/Russia/fon/Co_y6_020_Fon1.set')

print(raw.info)
print(raw.get_data().shape)