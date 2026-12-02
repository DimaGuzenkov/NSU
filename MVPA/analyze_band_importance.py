import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
import os
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_B'

def load_data(culture, condition_pair, max_epochs=30):
    """
    condition_pair: ('own', 'other') или ('own', 'see') – но будем использовать
    конкретные метки: для own_see vs other_see и own_rest vs other_rest.
    """
    # Упростим: принимает два полных названия папок (например, 'own_see', 'other_see')
    folder1 = os.path.join(BASE, culture, condition_pair[0])
    folder2 = os.path.join(BASE, culture, condition_pair[1])
    dfs = []
    for folder, label in [(folder1, 'cond1'), (folder2, 'cond2')]:
        for fname in os.listdir(folder):
            if fname.endswith('.csv'):
                df = pd.read_csv(os.path.join(folder, fname))
                df['subject'] = fname.replace('.csv','').lower()
                if max_epochs and len(df) > max_epochs:
                    df = df.sample(n=max_epochs, random_state=42)
                df['label'] = label
                dfs.append(df)
    df_all = pd.concat(dfs, ignore_index=True)
    # Удалить плохие каналы
    feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
    bad = [c for c in feat_cols if df_all[c].isnull().any()]
    if bad:
        df_all.drop(columns=bad, inplace=True)
    return df_all

def band_importance(X, y, ch_names):
    """
    Обучает SVM на всей выборке, возвращает словарь {band: сумма_abs_весов}
    """
    scaler = StandardScaler()
    X_scaled = scaler.fit_transform(X)
    svm = LinearSVC(C=0.0001, max_iter=10000, dual=False)
    svm.fit(X_scaled, y)
    weights = svm.coef_[0]  # (n_features,)
    # Имена признаков имеют формат "Канал_Диапазон"
    bands = ['theta', 'alpha', 'beta', 'gamma']
    importance = {b: 0.0 for b in bands}
    for i, col in enumerate(ch_names):
        # Ищем суффикс диапазона
        for b in bands:
            if col.endswith('_' + b):
                importance[b] += abs(weights[i])
                break
    return importance

if __name__ == '__main__':
    comparisons = [
        ('own_see', 'other_see'),
        ('own_rest', 'other_rest')
    ]
    for comp in comparisons:
        print(f'\n===== Сравнение: {comp[0]} vs {comp[1]} =====')
        for culture in ['China', 'Russia']:
            df = load_data(culture, comp, max_epochs=30)
            if df is None or len(df) == 0:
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