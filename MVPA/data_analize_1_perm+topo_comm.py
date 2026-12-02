import pandas as pd
import numpy as np
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut
from sklearn.metrics import accuracy_score
import mne
from mne import EvokedArray
import matplotlib.pyplot as plt
import os
import warnings

warnings.filterwarnings('ignore')


# ===================================================
# 1. ЗАГРУЗКА ДАННЫХ ДЛЯ ЗАДАННЫХ КУЛЬТУРЫ И УСЛОВИЙ
# ===================================================
def load_rest_data(culture, base_path='D:/EEG_processed'):
    own_path = os.path.join(base_path, culture, 'own_rest')
    other_path = os.path.join(base_path, culture, 'other_rest')

    def read_csvs(folder):
        files = [f for f in os.listdir(folder) if f.endswith('.csv')]
        dfs = []
        for f in files:
            df = pd.read_csv(os.path.join(folder, f))
            df['subject'] = f.replace('.csv', '')
            dfs.append(df)
        return pd.concat(dfs, ignore_index=True)

    df_own = read_csvs(own_path)
    df_own['label'] = 'own'
    df_other = read_csvs(other_path)
    df_other['label'] = 'other'

    df_all = pd.concat([df_own, df_other], ignore_index=True)

    # Ищем каналы (столбцы), которые содержат NaN хотя бы в одной строке,
    # и удаляем их из всех данных
    feature_cols = [c for c in df_all.columns if c not in ['label', 'subject']]
    bad_channels = []
    for col in feature_cols:
        if df_all[col].isnull().any():
            bad_channels.append(col)
    if bad_channels:
        print(f'Удалено {len(bad_channels)} плохих каналов: {bad_channels}')
        df_all.drop(columns=bad_channels, inplace=True)

    return df_all


# ===================================================
# 2. ПОДГОТОВКА ПРИЗНАКОВ И МЕТОК
# ===================================================
def prepare_XY(df):
    feature_cols = [c for c in df.columns if c not in ['label', 'subject']]
    X = df[feature_cols].values
    y = (df['label'] == 'own').astype(int).values
    groups = df['subject'].values

    # Удаляем строки с NaN
    nan_rows = np.isnan(X).any(axis=1)
    if nan_rows.any():
        print(f'Удалено {nan_rows.sum()} эпох с NaN')
        X = X[~nan_rows]
        y = y[~nan_rows]
        groups = groups[~nan_rows]

    return X, y, groups, feature_cols


# ===================================================
# 3. LOSO-ВАЛИДАЦИЯ + ПЕРМУТАЦИОННЫЙ ТЕСТ
# ===================================================
# def loso_svm_analysis(X, y, groups, n_perm=1000):
#     """Обучает SVM в цикле LOSO, возвращает точность, веса, p-value."""
#     logo = LeaveOneGroupOut()
#     accuracies = []
#     weights_list = []
#
#     for train_idx, test_idx in logo.split(X, y, groups):
#         X_train, X_test = X[train_idx], X[test_idx]
#         y_train, y_test = y[train_idx], y[test_idx]
#
#         # Масштабирование внутри фолда
#         scaler = StandardScaler()
#         X_train_scaled = scaler.fit_transform(X_train)
#         X_test_scaled = scaler.transform(X_test)
#
#         # Обучение
#         clf = LinearSVC(C=1.0, max_iter=10000, dual=False)
#         clf.fit(X_train_scaled, y_train)
#         pred = clf.predict(X_test_scaled)
#         accuracies.append(accuracy_score(y_test, pred))
#         weights_list.append(clf.coef_[0])
#
#     observed_acc = np.mean(accuracies)
#
#     # Пермутационный тест
#     perm_accs = []
#     for _ in range(n_perm):
#         y_perm = np.random.permutation(y)
#         fold_accs = []
#         for train_idx, test_idx in logo.split(X, y_perm, groups):
#             X_train, X_test = X[train_idx], X[test_idx]
#             y_train, y_test = y_perm[train_idx], y_perm[test_idx]
#             scaler = StandardScaler()
#             X_train_scaled = scaler.fit_transform(X_train)
#             X_test_scaled = scaler.transform(X_test)
#             clf = LinearSVC(C=1.0, max_iter=10000, dual=False)
#             clf.fit(X_train_scaled, y_train)
#             pred = clf.predict(X_test_scaled)
#             fold_accs.append(accuracy_score(y_test, pred))
#         perm_accs.append(np.mean(fold_accs))
#
#     p_value = np.mean(np.array(perm_accs) >= observed_acc)
#     return observed_acc, p_value, np.array(weights_list)


# def loso_svm_analysis(X, y, groups, n_perm=200, verbose=True):
#     logo = LeaveOneGroupOut()
#     accuracies = []
#     weights_list = []
#
#     # --- LOSO ---
#     unique_groups = np.unique(groups)
#     n_groups = len(unique_groups)
#     if verbose:
#         print(f'Старт LOSO: {n_groups} субъектов')
#
#     for fold_idx, (train_idx, test_idx) in enumerate(logo.split(X, y, groups)):
#         X_train, X_test = X[train_idx], X[test_idx]
#         y_train, y_test = y[train_idx], y[test_idx]
#
#         if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
#             if verbose:
#                 print(f'  Пропущен фолд {fold_idx + 1} (субъект {np.unique(groups[test_idx])[0]}): только один класс')
#             continue
#
#         scaler = StandardScaler()
#         X_train_scaled = scaler.fit_transform(X_train)
#         X_test_scaled = scaler.transform(X_test)
#
#         clf = LinearSVC(C=1.0, max_iter=10000, dual=False)
#         clf.fit(X_train_scaled, y_train)
#         pred = clf.predict(X_test_scaled)
#         acc = accuracy_score(y_test, pred)
#         accuracies.append(acc)
#         weights_list.append(clf.coef_[0])
#
#         if verbose:
#             print(f'  Фолд {fold_idx + 1}/{n_groups} (субъект {np.unique(groups[test_idx])[0]}): точность = {acc:.3f}')
#
#     if len(accuracies) == 0:
#         raise RuntimeError('Ни одного подходящего фолда')
#
#     observed_acc = np.mean(accuracies)
#     if verbose:
#         print(f'\nСредняя точность LOSO: {observed_acc:.3f}\n')
#
#     # --- Пермутационный тест ---
#     if verbose:
#         print(f'Старт пермутационного теста ({n_perm} перестановок)')
#     perm_accs = []
#     for i in range(n_perm):
#         y_perm = np.random.permutation(y)
#         fold_accs = []
#         for train_idx, test_idx in logo.split(X, y_perm, groups):
#             X_train, X_test = X[train_idx], X[test_idx]
#             y_train, y_test = y_perm[train_idx], y_perm[test_idx]
#             if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
#                 continue
#             scaler = StandardScaler()
#             X_train_scaled = scaler.fit_transform(X_train)
#             X_test_scaled = scaler.transform(X_test)
#             clf = LinearSVC(C=1.0, max_iter=10000, dual=False)
#             clf.fit(X_train_scaled, y_train)
#             pred = clf.predict(X_test_scaled)
#             fold_accs.append(accuracy_score(y_test, pred))
#         if fold_accs:
#             perm_accs.append(np.mean(fold_accs))
#
#         # Логирование каждые 100 итераций (или 10 при маленьком n_perm)
#         if verbose and (i + 1) % max(1, n_perm // 10) == 0:
#             print(f'  Перестановка {i + 1}/{n_perm}, текущая точность (средняя) = {np.mean(perm_accs[-100:]):.3f}')
#
#     p_value = np.mean(np.array(perm_accs) >= observed_acc) if perm_accs else 1.0
#     if verbose:
#         print(f'Пермутационный тест завершён. p-value = {p_value:.4f}\n')
#
#     return observed_acc, p_value, np.array(weights_list)


from sklearn.model_selection import GridSearchCV

def loso_svm_analysis_improved(X, y, groups, verbose=True):
    """
    LOSO с внутрисубъектной нормализацией и подбором C.
    Возвращает точность и список весов.
    """
    logo = LeaveOneGroupOut()
    accuracies = []
    weights_list = []
    best_Cs = []

    unique_groups = np.unique(groups)
    n_groups = len(unique_groups)
    if verbose:
        print(f'Старт улучшенного LOSO: {n_groups} субъектов\n')

    # --- Внутрисубъектная нормализация ---
    # Для каждого субъекта вычитаем среднее и делим на std по всем его эпохам
    X_norm = X.copy()
    for subj in unique_groups:
        mask = groups == subj
        subj_mean = np.mean(X_norm[mask], axis=0)
        subj_std = np.std(X_norm[mask], axis=0)
        subj_std[subj_std == 0] = 1e-10   # избегаем деления на ноль
        X_norm[mask] = (X_norm[mask] - subj_mean) / subj_std

    if verbose:
        print('Внутрисубъектная нормализация выполнена.\n')

    # --- Основной цикл LOSO ---
    for fold_idx, (train_idx, test_idx) in enumerate(logo.split(X_norm, y, groups)):
        X_train, X_test = X_norm[train_idx], X_norm[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]
        train_groups = groups[train_idx]
        test_subj = np.unique(groups[test_idx])[0]

        # Проверка на вырожденность
        if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
            if verbose:
                print(f'  Пропущен субъект {test_subj}: только один класс')
            continue

        # Вложенный подбор C (GridSearch с внутренней LOSO)
        inner_logo = LeaveOneGroupOut()
        param_grid = {'C': [0.001, 0.01, 0.1, 1, 10]}
        svc = LinearSVC(max_iter=10000, dual=False)
        grid = GridSearchCV(svc, param_grid,
                            cv=inner_logo.split(X_train, y_train, train_groups),
                            scoring='accuracy', n_jobs=1)
        grid.fit(X_train, y_train)

        best_C = grid.best_params_['C']
        best_Cs.append(best_C)

        # Финальная модель с лучшим C на всех тренировочных данных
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
            print(f'  Субъект {test_subj} (фолд {fold_idx+1}): C={best_C:.3f}, точность={acc:.3f}')

    if len(accuracies) == 0:
        raise RuntimeError('Нет подходящих фолдов')

    mean_acc = np.mean(accuracies)
    if verbose:
        print(f'\nСредняя точность улучшенного LOSO: {mean_acc:.3f}')
        print(f'Использованные C: {sorted(set(best_Cs))}')

    return mean_acc, np.array(weights_list)

# ===================================================
# 4. ВИЗУАЛИЗАЦИЯ ВЕСОВ (ТОПОМАП)
# ===================================================
def plot_weight_topomap(weights, info1, title='Topomap'):
    """Строит топомап для вектора весов."""
    # Создаём объект EvokedArray
    evoked = EvokedArray(weights[np.newaxis, :], info1, tmin=0)
    fig = evoked.plot_topomap(times=0, scalings=1, show=False,
                              sensors=True, contours=0, cmap='RdBu_r')
    fig.suptitle(title)
    plt.tight_layout()
    return fig


# ===================================================
# 5. ОСНОВНОЙ АНАЛИЗ ДЛЯ ОБЕИХ ГРУПП
# ===================================================
if __name__ == '__main__':
    # Загрузка данных
    df_china = load_rest_data('China')
    df_russia = load_rest_data('Russia')

    X_china, y_china, groups_china, ch_names = prepare_XY(df_china)
    X_russia, y_russia, groups_russia, _ = prepare_XY(df_russia)

    # LOSO SVM для каждой культуры
    # acc_china, p_china, weights_china = loso_svm_analysis(X_china, y_china, groups_china)
    # acc_russia, p_russia, weights_russia = loso_svm_analysis(X_russia, y_russia, groups_russia)
    acc_china, weights_china = loso_svm_analysis_improved(X_china, y_china, groups_china)
    acc_russia, weights_russia = loso_svm_analysis_improved(X_russia, y_russia, groups_russia)

    print(f'\n=== ИТОГИ ===')
    print(f'Китай: точность = {acc_china:.3f}')
    print(f'Россия: точность = {acc_russia:.3f}')

    # print(f'Китай: точность = {acc_china:.3f}, p = {p_china:.4f}')
    # print(f'Россия: точность = {acc_russia:.3f}, p = {p_russia:.4f}')

    # Для топомап необходим объект Info из любого сырого файла (возьмём первый попавшийся .set)
    sample_set = 'D:/EEG/China/own_face/Co_sin_001_own_face.set'
    raw = mne.io.read_raw_eeglab(sample_set, preload=False, verbose=False)
    info = raw.info
    # Оставляем только те каналы, что есть в нашем наборе признаков
    # (порядок каналов в признаках соответствует ch_names)
    info = mne.pick_info(info, [info['ch_names'].index(ch) for ch in ch_names])

    # Усреднённые веса
    mean_weights_china = np.mean(weights_china, axis=0)
    mean_weights_russia = np.mean(weights_russia, axis=0)

    # Построение топомап
    fig_china = plot_weight_topomap(mean_weights_china, info,
                                    title='Веса SVM (Китай): own vs other rest')
    fig_russia = plot_weight_topomap(mean_weights_russia, info,
                                     title='Веса SVM (Россия): own vs other rest')
    fig_china.savefig('topomap_china.png')
    fig_russia.savefig('topomap_russia.png')

    # Разностная топомапа
    diff_weights = mean_weights_russia - mean_weights_china
    fig_diff = plot_weight_topomap(diff_weights, info,
                                   title='Разность весов (Россия – Китай)')
    fig_diff.savefig('topomap_diff.png')

    # Статистическая оценка разницы весов (пермутационный тест)
    # Перемешиваем метки культуры и заново вычисляем разницу весов, строим распределение
    n_perm_culture = 500
    obs_diff = diff_weights
    diff_norm = np.linalg.norm(obs_diff)
    perm_diffs = []
    combined_X = np.vstack([X_china, X_russia])
    combined_y = np.hstack([y_china, y_russia])
    combined_groups = np.hstack([groups_china, groups_russia])
    # Индикаторы культуры
    culture_idx = np.array([0] * len(X_china) + [1] * len(X_russia))

    for _ in range(n_perm_culture):
        # Случайная перестановка индикаторов культуры
        perm_idx = np.random.permutation(culture_idx)
        X_china_perm = combined_X[perm_idx == 0]
        y_china_perm = combined_y[perm_idx == 0]
        groups_china_perm = combined_groups[perm_idx == 0]
        X_russia_perm = combined_X[perm_idx == 1]
        y_russia_perm = combined_y[perm_idx == 1]
        groups_russia_perm = combined_groups[perm_idx == 1]

        # Обучаем SVM для фиктивных групп и вычисляем разницу весов
        # (для ускорения не делаем LOSO, а обучаем на всей выборке)
        scaler_c = StandardScaler()
        X_c_scaled = scaler_c.fit_transform(X_china_perm)
        clf_c = LinearSVC(C=1.0, max_iter=10000, dual=False)
        clf_c.fit(X_c_scaled, y_china_perm)
        w_c = clf_c.coef_[0]

        scaler_r = StandardScaler()
        X_r_scaled = scaler_r.fit_transform(X_russia_perm)
        clf_r = LinearSVC(C=1.0, max_iter=10000, dual=False)
        clf_r.fit(X_r_scaled, y_russia_perm)
        w_r = clf_r.coef_[0]

        perm_diffs.append(w_r - w_c)

    perm_diffs = np.array(perm_diffs)
    perm_norms = np.linalg.norm(perm_diffs, axis=1)
    p_culture = np.mean(perm_norms >= diff_norm)
    print(f'Статистическая значимость различий в топографии: p = {p_culture:.4f}')

    # Кросс-культурная классификация
    # Обучаем на Китае, тестируем на России
    scaler_train = StandardScaler()
    X_china_scaled = scaler_train.fit_transform(X_china)
    clf_cross = LinearSVC(C=1.0, max_iter=10000, dual=False)
    clf_cross.fit(X_china_scaled, y_china)
    X_russia_scaled = scaler_train.transform(X_russia)
    pred_cross = clf_cross.predict(X_russia_scaled)
    acc_cross_china_to_russia = accuracy_score(y_russia, pred_cross)
    print(f'Точность China->Russia: {acc_cross_china_to_russia:.3f}')

    # Обучаем на России, тестируем на Китае
    scaler_train2 = StandardScaler()
    X_russia_scaled2 = scaler_train2.fit_transform(X_russia)
    clf_cross2 = LinearSVC(C=1.0, max_iter=10000, dual=False)
    clf_cross2.fit(X_russia_scaled2, y_russia)
    X_china_scaled2 = scaler_train2.transform(X_china)
    pred_cross2 = clf_cross2.predict(X_china_scaled2)
    acc_cross_russia_to_china = accuracy_score(y_china, pred_cross2)
    print(f'Точность Russia->China: {acc_cross_russia_to_china:.3f}')

    print('Анализ завершён. Топомапы сохранены в topomap_china.png, topomap_russia.png, topomap_diff.png')