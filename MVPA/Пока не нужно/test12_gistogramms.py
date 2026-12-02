import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
from scipy.signal import welch

BASE = 'D:/EEG_processed_B_new'
subj = 'co_y6_035'
culture = 'Russia'

# Загружаем эпохи own_rest и other_rest
df_own = pd.read_csv(f'{BASE}/{culture}/own_rest/{subj}.csv')
df_other = pd.read_csv(f'{BASE}/{culture}/other_rest/{subj}.csv')

# Выбираем один затылочный канал, например Oz
ch_betta = 'O2_gamma' if 'O2_gamma' in df_own.columns else df_own.columns[-1]

# Извлекаем альфа-мощность
own_vals = df_own[ch_betta].values
other_vals = df_other[ch_betta].values

# Строим гистограммы
plt.figure(figsize=(10,4))
plt.subplot(1,2,1)
plt.hist(own_vals, alpha=0.6, label='own_rest', bins=15)
plt.hist(other_vals, alpha=0.6, label='other_rest', bins=15)
plt.legend()
plt.title(f'{subj} ({culture}): альфа-мощность в {ch_betta}')

# Если хочется также посмотреть спектр усреднённого сигнала,
# надо вернуться к сырым данным, но это уже более громоздко.

plt.tight_layout()
plt.show()