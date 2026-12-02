import pandas as pd
import numpy as np
import os
import mne
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
import matplotlib.pyplot as plt

# ---------- НАСТРОЙКИ ----------
CULTURE = 'China'          # 'China' или 'Russia'
COMPARISON = ('own_rest', 'other_rest')
BASE = 'D:/EEG_processed_final'
MAX_EPOCHS = 30
# --------------------------------

def load_data(culture, cond_pair, max_epochs=MAX_EPOCHS):
    dfs = []
    for folder, label in [(os.path.join(BASE, culture, cond_pair[0]), 'own'),
                         (os.path.join(BASE, culture, cond_pair[1]), 'other')]:
        if not os.path.isdir(folder):
            continue
        for fname in os.listdir(folder):
            if not fname.endswith('.csv'):
                continue
            subj = fname.replace('.csv', '').lower()
            df = pd.read_csv(os.path.join(folder, fname))
            df['subject'] = subj
            if max_epochs and len(df) > max_epochs:
                df = df.sample(n=max_epochs, random_state=42)
            df['label'] = label
            dfs.append(df)
    return pd.concat(dfs, ignore_index=True) if dfs else None

if __name__ == '__main__':
    df = load_data(CULTURE, COMPARISON)
    if df is None:
        print('Нет данных')
        exit()
    feat_cols = [c for c in df.columns if c not in ['label', 'subject']]

    # Удаляем каналы с NaN
    bad_channels = [col for col in feat_cols if df[col].isnull().any()]
    if bad_channels:
        print(f'Удалено {len(bad_channels)} плохих каналов: {bad_channels}')
        df.drop(columns=bad_channels, inplace=True)
        feat_cols = [c for c in df.columns if c not in ['label', 'subject']]

    X = df[feat_cols].values
    y = (df['label'] == 'own').astype(int)
    groups = df['subject'].values

    # Внутрисубъектная нормализация
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X[mask], axis=0)
        s = np.std(X[mask], axis=0)
        s[s == 0] = 1e-10
        X[mask] = (X[mask] - m) / s

    scaler = StandardScaler()
    X_scaled = scaler.fit_transform(X)
    svm = LinearSVC(C=0.0001, max_iter=10000, dual=False)
    svm.fit(X_scaled, y)
    weights = svm.coef_[0]   # длина = len(feat_cols)

    # Извлекаем уникальные названия каналов (без суффикса диапазона)
    ch_names_list = []
    for col in feat_cols:
        ch = col.rsplit('_', 1)[0]
        if ch not in ch_names_list:
            ch_names_list.append(ch)
    print(f'Уникальных каналов: {len(ch_names_list)}')

    bands = ['theta', 'alpha', 'beta', 'gamma']

    for band in bands:
        # Отбираем веса, относящиеся к текущему диапазону
        channel_weights = np.zeros(len(ch_names_list))
        for i, col in enumerate(feat_cols):
            if col.endswith(f'_{band}'):
                ch = col.rsplit('_', 1)[0]
                idx = ch_names_list.index(ch)
                channel_weights[idx] += weights[i]

        # Нормируем
        std = np.std(channel_weights)
        if std > 0:
            channel_weights = channel_weights / std

        # Загружаем шаблонный info из тестового файла
        raw = mne.io.read_raw_eeglab(
            'D:/EEG/China/own_face/Co_sin_001_own_face.set',
            preload=False, verbose=False
        )
        info = raw.info
        picks = [info['ch_names'].index(ch) for ch in ch_names_list if ch in info['ch_names']]
        info = mne.pick_info(info, picks)

        print(channel_weights)
        print(info['ch_names'])

        # Строим топомапу для текущего диапазона
        fig, ax = plt.subplots(figsize=(6, 6))
        im, _ = mne.viz.plot_topomap(
            channel_weights, info, axes=ax, show=False,
            cmap='RdBu_r', sensors='k.', contours=6,
            res=128, extrapolate='head'
        )
        plt.colorbar(im, ax=ax, fraction=0.046, pad=0.04)
        ax.set_title(f'{CULTURE}: {COMPARISON[0]} vs {COMPARISON[1]} ({band})', fontsize=14)
        fname = f'topomap_{CULTURE}_{COMPARISON[0]}_vs_{COMPARISON[1]}_{band}.png'
        fig.savefig(fname, dpi=300, bbox_inches='tight')
        plt.close(fig)
        print(f'Сохранено: {fname}')