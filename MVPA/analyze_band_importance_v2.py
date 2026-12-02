import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
import os, warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_B'
SUSPECT_SUBJECTS = {
    ('China', 'own'): ['co_sin_009'],
    ('Russia', 'own'): ['co_y6_029', 'co_y6_041', 'co_y6_003', 'co_y6_'],
    ('Russia', 'other'): ['co_y6_010'],
    ('Russia', 'fon'): ['co_y6_073', 'co_y6_069', 'co_y6_027', 'mor_y1_003']
}

def load_data(culture, cond_pair, max_epochs=30):
    folder1 = os.path.join(BASE, culture, cond_pair[0])
    folder2 = os.path.join(BASE, culture, cond_pair[1])
    dfs = []
    for folder, label in [(folder1, 'cond1'), (folder2, 'cond2')]:
        if not os.path.isdir(folder):
            continue
        for fname in os.listdir(folder):
            if fname.endswith('.csv'):
                subj = fname.replace('.csv','').lower()
                skip = False
                for (cul, stim), bad_list in SUSPECT_SUBJECTS.items():
                    if cul == culture and cond_pair[0].startswith(stim) and subj in bad_list:
                        skip = True
                        break
                if skip:
                    continue
                df = pd.read_csv(os.path.join(folder, fname))
                df['subject'] = subj
                if max_epochs and len(df) > max_epochs:
                    df = df.sample(n=max_epochs, random_state=42)
                df['label'] = label
                dfs.append(df)
    if not dfs:
        return None
    df_all = pd.concat(dfs, ignore_index=True)
    feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
    bad = [c for c in feat_cols if df_all[c].isnull().any()]
    if bad:
        df_all.drop(columns=bad, inplace=True)
    # Внутрисубъектная нормализация
    for subj in df_all['subject'].unique():
        mask = df_all['subject'] == subj
        subj_data = df_all.loc[mask, feat_cols].values
        mean = np.mean(subj_data, axis=0)
        std = np.std(subj_data, axis=0)
        std[std == 0] = 1e-10
        df_all.loc[mask, feat_cols] = (subj_data - mean) / std
    return df_all

def band_importance(X, y, ch_names):
    scaler = StandardScaler()
    X_scaled = scaler.fit_transform(X)
    svm = LinearSVC(C=0.0001, max_iter=10000, dual=False)
    svm.fit(X_scaled, y)
    weights = svm.coef_[0]
    bands = ['theta', 'alpha', 'beta', 'gamma']
    imp = {b: 0.0 for b in bands}
    for i, col in enumerate(ch_names):
        for b in bands:
            if col.endswith('_' + b):
                imp[b] += abs(weights[i])
                break
    return imp

if __name__ == '__main__':
    comparisons = [
        ('own_see', 'other_see'),
        ('own_rest', 'other_rest')
    ]
    for comp in comparisons:
        print(f'\n===== {comp[0]} vs {comp[1]} =====')
        for culture in ['China', 'Russia']:
            df = load_data(culture, comp, max_epochs=30)
            if df is None:
                continue
            feat_cols = [c for c in df.columns if c not in ['label','subject']]
            X = df[feat_cols].values
            y = (df['label'] == 'cond1').astype(int)
            imp = band_importance(X, y, feat_cols)
            total = sum(imp.values())
            print(f'{culture}: ', end='')
            for b in ['theta','alpha','beta','gamma']:
                print(f'{b}: {imp[b]/total*100:.1f}%', end='  ')
            print()