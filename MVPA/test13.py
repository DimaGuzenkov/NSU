import pandas as pd, numpy as np, os
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score
import warnings
warnings.filterwarnings('ignore')

BASE = 'D:/EEG_processed_B'          # старая выборка B
EXCLUDE = ['Co_y6_mono_001', 'Co_y6_mono_002face']   # удаляем только этих двух

def load_data(culture, cond1, cond2, max_ep=30):
    dfs = []
    for folder, lab in [(os.path.join(BASE, culture, cond1), 'own'),
                         (os.path.join(BASE, culture, cond2), 'other')]:
        if not os.path.isdir(folder): continue
        for f in os.listdir(folder):
            if not f.endswith('.csv'): continue
            subj = f.replace('.csv','').lower()
            if culture == 'Russia' and any(excl in subj for excl in EXCLUDE):
                continue
            df = pd.read_csv(os.path.join(folder, f))
            df['subject'] = subj
            if max_ep and len(df) > max_ep:
                df = df.sample(n=max_ep, random_state=42)
            df['label'] = lab
            dfs.append(df)
    if not dfs: return None
    df_all = pd.concat(dfs, ignore_index=True)
    # Удаляем ECG, EOG если есть, но они уже убраны, оставим всё остальное
    feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
    # Убедимся, что нет NaN
    bad = [c for c in feat_cols if df_all[c].isnull().any()]
    if bad: df_all.drop(columns=bad, inplace=True)
    return df_all

def loso(X, y, groups):
    logo = LeaveOneGroupOut(); accs = []
    X_norm = X.copy()
    for subj in np.unique(groups):
        mask = groups == subj
        X_norm[mask] = (X_norm[mask] - np.mean(X_norm[mask], axis=0)) / (np.std(X_norm[mask], axis=0) + 1e-10)
    for tr, te in logo.split(X_norm, y, groups):
        Xtr, Xte = X_norm[tr], X_norm[te]; ytr, yte = y[tr], y[te]
        gtr = groups[tr]
        best_C, best_score = 0.0001, 0
        inner = LeaveOneGroupOut()
        for C in [0.0001, 0.001, 0.01, 0.1, 1]:
            score = []
            for itr, ite in inner.split(Xtr, ytr, gtr):
                sc = StandardScaler().fit(Xtr[itr])
                clf = LinearSVC(C=C, max_iter=10000, dual=False).fit(sc.transform(Xtr[itr]), ytr[itr])
                score.append(accuracy_score(ytr[ite], clf.predict(sc.transform(Xtr[ite]))))
            if np.mean(score) > best_score:
                best_score = np.mean(score); best_C = C
        sc = StandardScaler().fit(Xtr)
        clf = LinearSVC(C=best_C, max_iter=10000, dual=False).fit(sc.transform(Xtr), ytr)
        accs.append(accuracy_score(yte, clf.predict(sc.transform(Xte))))
    return np.mean(accs)

print('=== Тест без mono_001/002, со всеми каналами ===')
for culture in ['Russia']:
    for comp in [('own_rest','other_rest'), ('own_see','other_see')]:
        df = load_data(culture, comp[0], comp[1])
        if df is None: continue
        feat = [c for c in df.columns if c not in ['label','subject']]
        X = df[feat].values; y = (df['label']=='own').astype(int)
        acc = loso(X, y, df['subject'].values)
        print(f'{culture} {comp[0]} vs {comp[1]}: {acc:.3f}')