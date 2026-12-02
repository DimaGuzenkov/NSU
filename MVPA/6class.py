import pandas as pd, numpy as np, os
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score, confusion_matrix, classification_report
from joblib import Parallel, delayed
import warnings
warnings.filterwarnings('ignore')

# ---------- ЗАГРУЗКА (без изменений) ----------
def load_all_data(culture, base_path='D:/EEG_processed_final', max_epochs=30):
    data = []
    for stim in ['own', 'other', 'fon']:
        for state in ['see', 'rest']:
            folder = os.path.join(base_path, culture, f'{stim}_{state}')
            if not os.path.isdir(folder):
                continue
            for fname in os.listdir(folder):
                if not fname.endswith('.csv'):
                    continue
                df = pd.read_csv(os.path.join(folder, fname))
                df['subject'] = fname.replace('.csv', '').lower()
                if max_epochs and len(df) > max_epochs:
                    df = df.sample(n=max_epochs, random_state=42)
                df['label'] = f'{stim}_{state}'
                data.append(df)
    if not data:
        return None
    df_all = pd.concat(data, ignore_index=True)
    feat_cols = [c for c in df_all.columns if c not in ['label', 'subject']]
    bad = [c for c in feat_cols if df_all[c].isnull().any()]
    if bad:
        df_all.drop(columns=bad, inplace=True)
    return df_all

def prepare_XY(df):
    feat_cols = [c for c in df.columns if c not in ['label', 'subject']]
    X = df[feat_cols].values
    y = df['label'].values
    groups = df['subject'].values
    nan_rows = np.isnan(X).any(axis=1)
    if nan_rows.any():
        X = X[~nan_rows]
        y = y[~nan_rows]
        groups = groups[~nan_rows]
    return X, y, groups, feat_cols

# ---------- ОДНА ИТЕРАЦИЯ LOSO (без изменений) ----------
def process_fold(X_norm, y, groups, train_idx, test_idx, param_grid):
    X_train, X_test = X_norm[train_idx], X_norm[test_idx]
    y_train, y_test = y[train_idx], y[test_idx]
    train_groups = groups[train_idx]
    test_subj = np.unique(groups[test_idx])[0]

    if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
        return None, test_subj, None, None, None

    inner_logo = LeaveOneGroupOut()
    svc = LinearSVC(max_iter=10000, dual=False)
    grid = GridSearchCV(svc, param_grid,
                        cv=inner_logo.split(X_train, y_train, train_groups),
                        scoring='accuracy', n_jobs=1)  # n_jobs=1 внутри вложенного CV
    grid.fit(X_train, y_train)
    best_C = grid.best_params_['C']

    scaler = StandardScaler()
    X_train_scaled = scaler.fit_transform(X_train)
    X_test_scaled = scaler.transform(X_test)

    clf = LinearSVC(C=best_C, max_iter=10000, dual=False)
    clf.fit(X_train_scaled, y_train)
    pred = clf.predict(X_test_scaled)
    acc = accuracy_score(y_test, pred)
    return test_subj, best_C, acc, y_test, pred

# ---------- ПАРАЛЛЕЛЬНЫЙ LOSO ----------
def loso_multiclass_parallel(X, y, groups, verbose=True, n_jobs=-1):
    # Внутрисубъектная нормализация (один раз)
    X_norm = X.copy()
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X_norm[mask], axis=0)
        s = np.std(X_norm[mask], axis=0)
        s[s == 0] = 1e-10
        X_norm[mask] = (X_norm[mask] - m) / s

    logo = LeaveOneGroupOut()
    splits = list(logo.split(X_norm, y, groups))

    param_grid = {'C': [0.0001, 0.001, 0.01, 0.1, 1]}

    # Параллельная обработка каждого тестового субъекта
    results = Parallel(n_jobs=n_jobs, verbose=10)(
        delayed(process_fold)(X_norm, y, groups, train_idx, test_idx, param_grid)
        for train_idx, test_idx in splits
    )

    accs, all_true, all_pred = [], [], []
    for res in results:
        test_subj, best_C, acc, y_test, pred = res
        if acc is not None:
            if verbose:
                print(f'  {test_subj}: C={best_C:.4f}, acc={acc:.3f}')
            accs.append(acc)
            all_true.extend(y_test)
            all_pred.extend(pred)

    mean_acc = np.mean(accs) if accs else 0
    return mean_acc, all_true, all_pred

# ---------- ГЛАВНЫЙ БЛОК ----------
if __name__ == '__main__':
    for culture in ['China', 'Russia']:
        print(f'\n===== {culture} =====')
        df_data = load_all_data(culture, max_epochs=30)
        if df_data is None:
            print('Нет данных')
            continue
        X, y, groups, _ = prepare_XY(df_data)
        print(f'Объектов: {len(y)}, классов: {np.unique(y)}')

        acc, y_true, y_pred = loso_multiclass_parallel(X, y, groups)
        print(f'\nСредняя точность LOSO (6 классов): {acc:.3f}')
        labels = sorted(np.unique(y))
        cm = confusion_matrix(y_true, y_pred, labels=labels)
        print('Матрица ошибок:')
        print(pd.DataFrame(cm, index=labels, columns=labels))
        print('\nОтчёт классификации:')
        print(classification_report(y_true, y_pred, labels=labels))