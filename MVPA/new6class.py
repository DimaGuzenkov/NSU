import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score, confusion_matrix, classification_report
import os
import warnings
warnings.filterwarnings('default')

# ---------- ЗАГРУЗКА ----------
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
    # Удаляем плохие каналы (на всякий случай)
    feat_cols = [c for c in df_all.columns if c not in ['label', 'subject']]
    bad = [c for c in feat_cols if df_all[c].isnull().any()]
    if bad:
        df_all.drop(columns=bad, inplace=True)
    return df_all

# ---------- ПОДГОТОВКА ----------
def prepare_XY(df):
    feat_cols = [c for c in df.columns if c not in ['label', 'subject']]
    X = df[feat_cols].values
    y = df['label'].values
    groups = df['subject'].values
    # NaN
    nan_rows = np.isnan(X).any(axis=1)
    if nan_rows.any():
        X = X[~nan_rows]
        y = y[~nan_rows]
        groups = groups[~nan_rows]
    return X, y, groups, feat_cols

# ---------- 6-КЛАССОВЫЙ LOSO ----------
from sklearn.pipeline import Pipeline

def loso_multiclass(X, y, groups, verbose=True):
    logo = LeaveOneGroupOut()
    accs = []
    all_pred, all_true = [], []

    for train_idx, test_idx in logo.split(X, y, groups):
        X_train, X_test = X[train_idx], X[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]
        train_groups = groups[train_idx]
        test_subj = np.unique(groups[test_idx])[0]

        if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
            continue

        inner_logo = LeaveOneGroupOut()
        param_grid = {'svc__C': [1e-6, 1e-5, 1e-4, 1e-3, 1e-2, 0.1, 1, 10, 100]}
        pipe = Pipeline([
            ('scaler', StandardScaler()),
            ('svc', LinearSVC(max_iter=20000, dual=False))
        ])
        grid = GridSearchCV(pipe, param_grid,
                            cv=inner_logo.split(X_train, y_train, train_groups),
                            scoring='accuracy', n_jobs=-1)
        grid.fit(X_train, y_train)

        pred = grid.predict(X_test)
        acc = accuracy_score(y_test, pred)
        accs.append(acc)
        all_pred.extend(pred)
        all_true.extend(y_test)

        if verbose:
            print(f'  {test_subj}: C={grid.best_params_["svc__C"]:.6f}, acc={acc:.3f}')

    return np.mean(accs) if accs else 0, all_true, all_pred


# ---------- БЫСТРЫЙ ТЕСТ ----------
def quick_test(X, y, groups, culture, n_subjects=5, fixed_C=1.0):
    from sklearn.svm import LinearSVC
    from sklearn.preprocessing import StandardScaler
    from sklearn.metrics import accuracy_score
    import numpy as np
    from sklearn.model_selection import LeaveOneGroupOut

    unique_subj = sorted(np.unique(groups))
    test_subj = unique_subj[:n_subjects]  # первые 5 субъектов
    logo = LeaveOneGroupOut()

    old_accs = []
    new_accs = []

    for subj in test_subj:
        # индексы для этого субъекта
        test_idx = np.where(groups == subj)[0]
        train_idx = np.where(groups != subj)[0]

        # проверка, что у субъекта есть все классы
        if len(np.unique(y[test_idx])) < 2:
            continue

        X_train, X_test = X[train_idx], X[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]

        # --- Старый подход: внутрисубъектная нормировка + StandardScaler ---
        # внутрисубъектная нормировка (как раньше)
        X_old = X.copy()
        for s in np.unique(groups):
            mask = groups == s
            m = np.mean(X_old[mask], axis=0)
            std = np.std(X_old[mask], axis=0)
            std[std == 0] = 1e-10
            X_old[mask] = (X_old[mask] - m) / std

        X_train_old, X_test_old = X_old[train_idx], X_old[test_idx]
        scaler_old = StandardScaler()
        X_train_scaled_old = scaler_old.fit_transform(X_train_old)
        X_test_scaled_old = scaler_old.transform(X_test_old)

        clf_old = LinearSVC(C=fixed_C, max_iter=20000, dual=False)
        clf_old.fit(X_train_scaled_old, y_train)
        pred_old = clf_old.predict(X_test_scaled_old)
        old_accs.append(accuracy_score(y_test, pred_old))

        # --- Новый подход: только StandardScaler ---
        scaler_new = StandardScaler()
        X_train_scaled_new = scaler_new.fit_transform(X_train)
        X_test_scaled_new = scaler_new.transform(X_test)
        clf_new = LinearSVC(C=fixed_C, max_iter=20000, dual=False)
        clf_new.fit(X_train_scaled_new, y_train)
        pred_new = clf_new.predict(X_test_scaled_new)
        new_accs.append(accuracy_score(y_test, pred_new))

        print(f'{subj}: old_acc={old_accs[-1]:.3f}, new_acc={new_accs[-1]:.3f}')

    print(f'\nСреднее по {len(old_accs)} субъектам (C={fixed_C}):')
    print(f'  Старый подход: {np.mean(old_accs):.3f}')
    print(f'  Новый подход: {np.mean(new_accs):.3f}')
    return old_accs, new_accs

# if __name__ == '__main__':
#     for culture in ['China', 'Russia']:
#         print(f'\n===== {culture} (быстрый тест) =====')
#         df = load_all_data(culture, max_epochs=30)
#         if df is None:
#             continue
#         X, y, groups, _ = prepare_XY(df)
#         quick_test(X, y, groups, culture, n_subjects=5, fixed_C=1e-3)

# Вставьте после prepare_XY, перед основным вызовом
def quick_test_fixed_C(X, y, groups, n_subjects=5, C_values=[1e-6, 1e-4, 0.01, 1.0, 100.0]):
    from collections import defaultdict
    logo = LeaveOneGroupOut()
    results = defaultdict(list)

    # Внутрисубъектная нормировка (точно как в исправленной версии)
    X_norm = X.copy()
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X_norm[mask], axis=0)
        s = np.std(X_norm[mask], axis=0)
        s[s == 0] = 1e-10
        X_norm[mask] = (X_norm[mask] - m) / s

    subj_list = sorted(np.unique(groups))[:n_subjects]
    for subj in subj_list:
        test_idx = np.where(groups == subj)[0]
        train_idx = np.where(groups != subj)[0]
        X_train, X_test = X_norm[train_idx], X_norm[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]

        scaler = StandardScaler()
        X_train_scaled = scaler.fit_transform(X_train)
        X_test_scaled = scaler.transform(X_test)

        for C in C_values:
            clf = LinearSVC(C=C, max_iter=20000, dual=False)
            clf.fit(X_train_scaled, y_train)
            pred = clf.predict(X_test_scaled)
            results[C].append(accuracy_score(y_test, pred))
        print(f'  {subj} проверен')

    print("\nСредние точности при фиксированных C:")
    for C in sorted(C_values):
        print(f'C={C:.6f}  |  средняя точность = {np.mean(results[C]):.3f}')
    best_C = max(results, key=lambda c: np.mean(results[c]))
    print(f'\nЛучший C на этих субъектах: {best_C:.6f} (точность {np.mean(results[best_C]):.3f})')
    return results

if __name__ == '__main__':
    for culture in ['China', 'Russia']:
        print(f'\n===== {culture} (быстрый подбор C) =====')
        df = load_all_data(culture, max_epochs=30)
        if df is None:
            continue
        X, y, groups, _ = prepare_XY(df)
        quick_test_fixed_C(X, y, groups, n_subjects=5)

# # ---------- ГЛАВНЫЙ БЛОК ----------
# if __name__ == '__main__':
#     for culture in ['China', 'Russia']:
#         print(f'\n===== {culture} =====')
#         df_data = load_all_data(culture, max_epochs=30)
#         if df_data is None:
#             print('Нет данных')
#             continue
#         X, y, groups, ch_names = prepare_XY(df_data)
#         print(f'Объектов: {len(y)}, классов: {np.unique(y)}')
#
#         acc, y_true, y_pred = loso_multiclass(X, y, groups)
#         print(f'\nСредняя точность LOSO (6 классов): {acc:.3f}')
#         print('Матрица ошибок:')
#         labels = sorted(np.unique(y))
#         cm = confusion_matrix(y_true, y_pred, labels=labels)
#         print(pd.DataFrame(cm, index=labels, columns=labels))
#         print('\nОтчёт классификации:')
#         print(classification_report(y_true, y_pred, labels=labels))