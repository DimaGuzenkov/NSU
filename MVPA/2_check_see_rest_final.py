import os, pandas as pd, numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import cross_val_score, StratifiedKFold
from joblib import Parallel, delayed
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_final'
OUTPUT = 'suspect_final.csv'
THRESHOLD = 0.7
N_JOBS = -1

def process_subject(culture, stim, subj):
    """Обрабатывает одного субъекта для одного стимула."""
    see_file = os.path.join(BASE, culture, f'{stim}_see', f'{subj}.csv')
    rest_file = os.path.join(BASE, culture, f'{stim}_rest', f'{subj}.csv')
    if not os.path.exists(see_file) or not os.path.exists(rest_file):
        return None
    df_see = pd.read_csv(see_file)
    df_rest = pd.read_csv(rest_file)
    df_all = pd.concat([df_see, df_rest], ignore_index=True)
    feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
    X = df_all[feat_cols].values
    y = (df_all['label'].str.endswith('see')).astype(int)
    if np.isnan(X).any() or len(np.unique(y)) < 2:
        return None
    # внутрисубъектная нормализация
    mean = np.mean(X, axis=0)
    std = np.std(X, axis=0)
    std[std == 0] = 1e-10
    X_norm = (X - mean) / std
    svm = LinearSVC(C=0.0001, max_iter=10000, dual=False)
    cv = StratifiedKFold(n_splits=min(5, min(np.bincount(y))), shuffle=True, random_state=42)
    scores = cross_val_score(svm, X_norm, y, cv=cv, scoring='accuracy')
    acc = np.mean(scores)
    return [culture, stim, subj, acc, int(acc < THRESHOLD)]

if __name__ == '__main__':
    tasks = []
    for culture in ['China', 'Russia']:
        for stim in ['own', 'other', 'fon']:
            see_folder = os.path.join(BASE, culture, f'{stim}_see')
            if not os.path.isdir(see_folder):
                continue
            for fname in os.listdir(see_folder):
                if not fname.endswith('.csv'):
                    continue
                subj = fname.replace('.csv','').lower()
                tasks.append((culture, stim, subj))

    results = Parallel(n_jobs=N_JOBS, verbose=10)(
        delayed(process_subject)(*task) for task in tasks
    )
    results = [r for r in results if r is not None]
    df_res = pd.DataFrame(results, columns=['culture','stim','subject','accuracy','suspect'])
    df_res.to_csv(OUTPUT, index=False)
    print(f'Файлов с точностью < {THRESHOLD}: {df_res["suspect"].sum()}')
    print('Подозрительные:')
    print(df_res[df_res['suspect'] == 1][['culture','stim','subject','accuracy']])
    median_total = df_res['accuracy'].median()
    print(f'\nМедианная точность по всем данным: {median_total:.4f}')

    # Медианная точность по культурам и стимулам
    group_stats = df_res.groupby(['culture', 'stim'])['accuracy'].median().unstack()
    print('\nМедианная точность по культуре и стимулу:')
    print(group_stats.round(4))

    # Дополнительно: средняя, минимальная, максимальная для полноты
    print('\nОбщая статистика точности:')
    print(df_res['accuracy'].describe().round(4))