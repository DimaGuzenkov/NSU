import pandas as pd, numpy as np, os
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut
from sklearn.metrics import accuracy_score
from joblib import Parallel, delayed
import warnings

warnings.filterwarnings('ignore')

# ---------- НАСТРОЙКИ ----------
CULTURE = 'Russia'  # 'China' или 'Russia'
COMPARISON = ('own_rest', 'other_rest')  # или ('own_see','other_see')
BASE = 'D:/EEG_processed_final'
MAX_EPOCHS = 30
N_PERM = 200
N_JOBS = -1  # использовать все ядра


# --------------------------------------------

def load_data(culture, cond_pair, max_epochs=MAX_EPOCHS):
    dfs = []
    for folder, label in [(os.path.join(BASE, culture, cond_pair[0]), 'own'),
                         (os.path.join(BASE, culture, cond_pair[1]), 'other')]:
        if not os.path.isdir(folder):
            continue
        for fname in os.listdir(folder):
            if not fname.endswith('.csv'):
                continue
            subj = fname.replace('.csv','').lower()
            df = pd.read_csv(os.path.join(folder, fname))
            df['subject'] = subj
            if max_epochs and len(df) > max_epochs:
                df = df.sample(n=max_epochs, random_state=42)
            df['label'] = label
            dfs.append(df)
    if not dfs:
        return None
    df_all = pd.concat(dfs, ignore_index=True)
    # Удаляем каналы, где есть NaN (общие для всех)
    feat_cols = [c for c in df_all.columns if c not in ['label','subject']]
    bad_channels = [col for col in feat_cols if df_all[col].isnull().any()]
    if bad_channels:
        print(f'Удалено {len(bad_channels)} плохих каналов: {bad_channels}')
        df_all.drop(columns=bad_channels, inplace=True)
    return df_all


def loso_accuracy(X, y, groups, C=0.0001):
    """Вычисляет среднюю точность LOSO с заданным C (без подбора)."""
    logo = LeaveOneGroupOut()
    accs = []
    for tr, te in logo.split(X, y, groups):
        Xtr, Xte = X[tr], X[te]
        ytr, yte = y[tr], y[te]
        sc = StandardScaler().fit(Xtr)
        clf = LinearSVC(C=C, max_iter=10000, dual=False).fit(sc.transform(Xtr), ytr)
        pred = clf.predict(sc.transform(Xte))
        accs.append(accuracy_score(yte, pred))
    return np.mean(accs)


def permutation_iteration(y_perm, X_norm, groups, logo_splits):
    """Одна итерация пермутационного теста."""
    fold_accs = []
    for tr, te in logo_splits:
        Xtr, Xte = X_norm[tr], X_norm[te]
        ytr, yte = y_perm[tr], y_perm[te]
        sc = StandardScaler().fit(Xtr)
        clf = LinearSVC(C=0.0001, max_iter=10000, dual=False).fit(sc.transform(Xtr), ytr)
        fold_accs.append(accuracy_score(yte, clf.predict(sc.transform(Xte))))
    return np.mean(fold_accs)


if __name__ == '__main__':
    df = load_data(CULTURE, COMPARISON, max_epochs=MAX_EPOCHS)
    if df is None:
        print('Нет данных')
        exit()

    feat_cols = [c for c in df.columns if c not in ['label', 'subject']]
    X = df[feat_cols].values
    y = (df['label'] == 'own').astype(int)
    groups = df['subject'].values

    nan_mask = ~np.isnan(X).any(axis=1)
    X = X[nan_mask]
    y = y[nan_mask]
    groups = groups[nan_mask]

    # внутрисубъектная нормализация (один раз)
    X_norm = X.copy()
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X_norm[mask], axis=0)
        s = np.std(X_norm[mask], axis=0)
        s[s == 0] = 1e-10
        X_norm[mask] = (X_norm[mask] - m) / s

    # подбор C (последовательно, быстро)
    logo = LeaveOneGroupOut()
    best_C, best_score = 0.0001, 0
    for C in [0.0001, 0.001, 0.01, 0.1, 1]:
        scores = []
        for tr, te in logo.split(X_norm, y, groups):
            Xtr, Xte = X_norm[tr], X_norm[te]
            ytr, yte = y[tr], y[te]
            sc = StandardScaler().fit(Xtr)
            clf = LinearSVC(C=C, max_iter=10000, dual=False).fit(sc.transform(Xtr), ytr)
            scores.append(accuracy_score(yte, clf.predict(sc.transform(Xte))))
        if np.mean(scores) > best_score:
            best_score = np.mean(scores)
            best_C = C
    print(f'Лучший C: {best_C}')

    # реальная точность с лучшим C
    obs_acc = loso_accuracy(X_norm, y, groups, C=best_C)
    print(f'Наблюдаемая точность LOSO: {obs_acc:.3f}')

    # подготовка сплитов LOSO (одинаковые для всех перестановок)
    logo_splits = list(logo.split(X_norm, y, groups))

    # параллельные перестановки
    results = Parallel(n_jobs=N_JOBS, verbose=10)(
        delayed(permutation_iteration)(
            np.random.permutation(y), X_norm, groups, logo_splits
        ) for _ in range(N_PERM)
    )
    perm_accs = np.array(results)
    p_val = np.mean(perm_accs >= obs_acc)
    print(f'p-value = {p_val:.3f}')