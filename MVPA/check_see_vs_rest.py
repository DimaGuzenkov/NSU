import os
import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import cross_val_score, StratifiedKFold
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_A'
THRESHOLD = 0.7   # точность, ниже которой файл считается подозрительным

def test_subject_stim(culture, stim, state1, state2, max_epochs=None):
    folder1 = os.path.join(BASE, culture, f'{stim}_{state1}')
    folder2 = os.path.join(BASE, culture, f'{stim}_{state2}')
    if not os.path.isdir(folder1) or not os.path.isdir(folder2):
        return []
    results = []
    # Получаем список субъектов, присутствующих в обеих папках
    subs1 = {f.replace('.csv','').lower() for f in os.listdir(folder1) if f.endswith('.csv')}
    subs2 = {f.replace('.csv','').lower() for f in os.listdir(folder2) if f.endswith('.csv')}
    common = subs1 & subs2
    for subj in common:
        df1 = pd.read_csv(os.path.join(folder1, f'{subj}.csv'))
        df1['subject'] = subj
        df2 = pd.read_csv(os.path.join(folder2, f'{subj}.csv'))
        df2['subject'] = subj
        # Ограничиваем количество эпох
        if max_epochs and len(df1) > max_epochs:
            df1 = df1.sample(n=max_epochs, random_state=42)
        if max_epochs and len(df2) > max_epochs:
            df2 = df2.sample(n=max_epochs, random_state=42)
        df_all = pd.concat([df1, df2])
        # Признаки и метки
        feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
        X = df_all[feat_cols].values
        y = (df_all['label'].str.endswith(state1)).astype(int)  # 1 для see, 0 для rest
        # Удаляем NaN
        if np.isnan(X).any():
            X = X[~np.isnan(X).any(axis=1)]
            y = y[~np.isnan(X).any(axis=1)]
        if len(np.unique(y)) < 2:
            acc = 0.5   # нельзя обучить
        else:
            # Внутрисубъектная нормализация и обучение
            scaler = StandardScaler()
            X_scaled = scaler.fit_transform(X)
            svm = LinearSVC(C=0.0001, max_iter=10000, dual=False)
            # Стратифицированная 5-фолдовая кросс-валидация
            cv = StratifiedKFold(n_splits=min(5, min(np.bincount(y))), shuffle=True, random_state=42)
            scores = cross_val_score(svm, X_scaled, y, cv=cv, scoring='accuracy')
            acc = np.mean(scores)
        results.append((culture, stim, subj, acc))
    return results

all_results = []
for culture in ['China', 'Russia']:
    for stim in ['own', 'other', 'fon']:
        res = test_subject_stim(culture, stim, 'see', 'rest')
        all_results.extend(res)

df_res = pd.DataFrame(all_results, columns=['culture','stim','subject','accuracy'])
df_res.to_csv('see_vs_rest_accuracy.csv', index=False)

# Вывод подозрительных
suspect = df_res[df_res['accuracy'] < THRESHOLD]
print(f'Подозрительных файлов (точность < {THRESHOLD}): {len(suspect)}')
print(suspect.groupby(['culture','stim']).size())
print(suspect.to_string())