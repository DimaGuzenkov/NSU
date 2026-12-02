import os
from scipy.stats import ttest_ind
import pandas as pd

BASE = 'D:/EEG_processed_B_new'
for culture in ['China', 'Russia']:
    own_dir = f'{BASE}/{culture}/own_rest'
    other_dir = f'{BASE}/{culture}/other_rest'
    for fname in sorted(os.listdir(own_dir)):
        subj_id = fname.replace('.csv', '')
        other_file = f'{other_dir}/{fname}'
        if not os.path.exists(other_file):
            continue   # пропускаем субъектов без второго условия
        df_own = pd.read_csv(f'{own_dir}/{fname}')
        df_other = pd.read_csv(other_file)
        # остальной код без изменений
        # Выбираем только альфа-каналы
        alpha_cols = [c for c in df_own.columns if c.endswith('_theta')]
        own_alpha = df_own[alpha_cols].mean(axis=1).values
        other_alpha = df_other[alpha_cols].mean(axis=1).values
        t, p = ttest_ind(own_alpha, other_alpha)
        if p < 0.05:
            print(f'{culture} {subj_id}: p={p:.4f}')