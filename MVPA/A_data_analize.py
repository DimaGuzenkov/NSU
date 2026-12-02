import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score
import os
import warnings

warnings.filterwarnings('ignore')


# ===================================================
# 1. ЗАГРУЗКА ДАННЫХ ИЗ ПАПКИ A
# ===================================================
# def load_rest_data(culture, base_path='D:/EEG_processed_B'):
#     own_path = os.path.join(base_path, culture, 'own_rest')
#     other_path = os.path.join(base_path, culture, 'other_rest')
#
#     def read_csvs(folder):
#         files = [f for f in os.listdir(folder) if f.endswith('.csv')]
#         dfs = []
#         for f in files:
#             df = pd.read_csv(os.path.join(folder, f))
#             # df['subject'] = f.replace('.csv', '')
#             df['subject'] = f.replace('.csv', '').lower()  # единый регистр
#             dfs.append(df)
#         return pd.concat(dfs, ignore_index=True)
#
#     df_own = read_csvs(own_path)
#     df_own['label'] = 'own'
#     df_other = read_csvs(other_path)
#     df_other['label'] = 'other'
#
#     df_all = pd.concat([df_own, df_other], ignore_index=True)
#
#     # Проверяем наличие плохих каналов – их быть не должно, но на всякий случай
#     feature_cols = [c for c in df_all.columns if c not in ['label', 'subject']]
#     bad_channels = [col for col in feature_cols if df_all[col].isnull().any()]
#     if bad_channels:
#         print(f'Удалено {len(bad_channels)} плохих каналов: {bad_channels}')
#         df_all.drop(columns=bad_channels, inplace=True)
#     else:
#         print('Плохих каналов не найдено')
#
#     return df_all

def load_rest_data(culture, base_path='D:/EEG_processed_B_new', max_epochs_per_subject=30):
    own_path = os.path.join(base_path, culture, 'own_see')
    other_path = os.path.join(base_path, culture, 'other_see')

    def read_csvs(folder):
        files = [f for f in os.listdir(folder) if f.endswith('.csv')]
        dfs = []
        for f in files:
            df = pd.read_csv(os.path.join(folder, f))
            df['subject'] = f.replace('.csv', '').lower()
            # Если задано ограничение – оставляем случайные max_epochs_per_subject строк
            if max_epochs_per_subject is not None and len(df) > max_epochs_per_subject:
                df = df.sample(n=max_epochs_per_subject, random_state=42)
            dfs.append(df)
        return pd.concat(dfs, ignore_index=True)

    df_own = read_csvs(own_path)
    df_own['label'] = 'own'
    df_other = read_csvs(other_path)
    df_other['label'] = 'other'

    df_all = pd.concat([df_own, df_other], ignore_index=True)

    # Удаляем каналы с NaN (если появятся)
    feature_cols = [c for c in df_all.columns if c not in ['label', 'subject']]
    bad_channels = [col for col in feature_cols if df_all[col].isnull().any()]
    if bad_channels:
        print(f'Удалено {len(bad_channels)} плохих каналов: {bad_channels}')
        df_all.drop(columns=bad_channels, inplace=True)
    else:
        print('Плохих каналов не найдено')

    return df_all


# ===================================================
# 2. ПОДГОТОВКА ПРИЗНАКОВ
# ===================================================
def prepare_XY(df):
    feature_cols = [c for c in df.columns if c not in ['label', 'subject']]
    X = df[feature_cols].values
    y = (df['label'] == 'own').astype(int).values
    groups = df['subject'].values

    # На всякий случай удалим оставшиеся NaN-строки
    nan_rows = np.isnan(X).any(axis=1)
    if nan_rows.any():
        print(f'Удалено {nan_rows.sum()} строк с NaN')
        X = X[~nan_rows]
        y = y[~nan_rows]
        groups = groups[~nan_rows]

    return X, y, groups, feature_cols


# ===================================================
# 3. УЛУЧШЕННЫЙ LOSO (с внутрисубъектной нормализацией и подбором C)
# ===================================================
def loso_svm_analysis_improved(X, y, groups, verbose=True):
    logo = LeaveOneGroupOut()
    accuracies = []
    weights_list = []
    best_Cs = []

    unique_groups = np.unique(groups)
    n_groups = len(unique_groups)
    if verbose:
        print(f'Старт улучшенного LOSO: {n_groups} субъектов')

    # Внутрисубъектная нормализация
    X_norm = X.copy()
    for subj in unique_groups:
        mask = groups == subj
        subj_mean = np.mean(X_norm[mask], axis=0)
        subj_std = np.std(X_norm[mask], axis=0)
        subj_std[subj_std == 0] = 1e-10
        X_norm[mask] = (X_norm[mask] - subj_mean) / subj_std

    if verbose:
        print('Внутрисубъектная нормализация выполнена.\n')

    for fold_idx, (train_idx, test_idx) in enumerate(logo.split(X_norm, y, groups)):
        X_train, X_test = X_norm[train_idx], X_norm[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]
        train_groups = groups[train_idx]
        test_subj = np.unique(groups[test_idx])[0]

        if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
            if verbose:
                print(f'  Пропущен субъект {test_subj}: только один класс')
            continue

        # Вложенный подбор C
        inner_logo = LeaveOneGroupOut()
        param_grid = {'C': [0.0001, 0.001, 0.01, 0.1, 1]}
        svc = LinearSVC(max_iter=10000, dual=False)
        grid = GridSearchCV(svc, param_grid,
                            cv=inner_logo.split(X_train, y_train, train_groups),
                            scoring='accuracy', n_jobs=1)
        grid.fit(X_train, y_train)

        best_C = grid.best_params_['C']
        best_Cs.append(best_C)

        scaler = StandardScaler()
        X_train_scaled = scaler.fit_transform(X_train)
        X_test_scaled = scaler.transform(X_test)

        clf = LinearSVC(C=best_C, max_iter=10000, dual=False)
        clf.fit(X_train_scaled, y_train)
        pred = clf.predict(X_test_scaled)
        acc = accuracy_score(y_test, pred)

        accuracies.append(acc)
        weights_list.append(clf.coef_[0])

        if verbose:
            print(f'  Субъект {test_subj}: C={best_C:.4f}, точность={acc:.3f}')

    if len(accuracies) == 0:
        raise RuntimeError('Нет подходящих фолдов')

    mean_acc = np.mean(accuracies)
    if verbose:
        print(f'\nСредняя точность улучшенного LOSO: {mean_acc:.3f}')
        print(f'Использованные C: {sorted(set(best_Cs))}')

    return mean_acc, np.array(weights_list)


# ===================================================
# 4. ГЛАВНЫЙ БЛОК
# ===================================================
if __name__ == '__main__':
    df_china = load_rest_data('China')
    df_russia = load_rest_data('Russia')

    X_china, y_china, groups_china, ch_names = prepare_XY(df_china)
    X_russia, y_russia, groups_russia, _ = prepare_XY(df_russia)

    print(f'Китай: own={np.sum(y_china)}, other={len(y_china) - np.sum(y_china)}')
    print(f'Россия: own={np.sum(y_russia)}, other={len(y_russia) - np.sum(y_russia)}\n')

    acc_china, weights_china = loso_svm_analysis_improved(X_china, y_china, groups_china)
    acc_russia, weights_russia = loso_svm_analysis_improved(X_russia, y_russia, groups_russia)

    print(f'\n=== ИТОГИ ===')
    print(f'Китай (A): точность = {acc_china:.3f}')
    print(f'Россия (A): точность = {acc_russia:.3f}')