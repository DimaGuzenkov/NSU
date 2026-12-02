import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score
import os, warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_B_new'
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
                # Исключаем подозрительных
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
    return df_all

def loso_accuracy(X, y, groups):
    logo = LeaveOneGroupOut()
    accs = []
    for train_idx, test_idx in logo.split(X, y, groups):
        X_train, X_test = X[train_idx], X[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]
        train_groups = groups[train_idx]
        # Внутрисубъектная нормализация
        for subj in np.unique(train_groups):
            mask = train_groups == subj
            X_train[mask] = (X_train[mask] - np.mean(X_train[mask], axis=0)) / (np.std(X_train[mask], axis=0) + 1e-10)
        for subj in np.unique(groups[test_idx]):
            mask = groups[test_idx] == subj
            X_test[mask] = (X_test[mask] - np.mean(X_test[mask], axis=0)) / (np.std(X_test[mask], axis=0) + 1e-10)
        # Подбор C
        inner = LeaveOneGroupOut()
        param = {'C': [0.0001, 0.001, 0.01, 0.1, 1]}
        grid = GridSearchCV(LinearSVC(max_iter=10000, dual=False), param,
                            cv=inner.split(X_train, y_train, train_groups))
        grid.fit(X_train, y_train)
        clf = LinearSVC(C=grid.best_params_['C'], max_iter=10000, dual=False)
        clf.fit(X_train, y_train)
        pred = clf.predict(X_test)
        accs.append(accuracy_score(y_test, pred))
    return np.mean(accs) if accs else 0.5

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
                print(f'{culture}: нет данных')
                continue
            feat_cols = [c for c in df.columns if c not in ['label','subject']]
            X = df[feat_cols].values
            y = (df['label'] == 'cond1').astype(int)
            groups = df['subject'].values
            acc = loso_accuracy(X, y, groups)
            print(f'{culture}: точность LOSO = {acc:.3f}')