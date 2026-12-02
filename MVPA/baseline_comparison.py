import pandas as pd, numpy as np, os
from sklearn.svm import LinearSVC
from sklearn.linear_model import LogisticRegression
from sklearn.ensemble import RandomForestClassifier
from sklearn.dummy import DummyClassifier
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import LeaveOneGroupOut, GridSearchCV
from sklearn.metrics import accuracy_score
import warnings
warnings.filterwarnings('ignore')

# ---------- НАСТРОЙКИ ----------
CULTURE = 'Russia'
COMPARISON = ('own_rest', 'other_rest')
BASE = 'D:/EEG_processed_final'
MAX_EPOCHS = 30
N_JOBS = -1
# --------------------------------

def load_data(culture, cond_pair, max_epochs=MAX_EPOCHS):
    dfs = []
    for folder, label in [(os.path.join(BASE, culture, cond_pair[0]), 'own'),
                         (os.path.join(BASE, culture, cond_pair[1]), 'other')]:
        if not os.path.isdir(folder):
            continue
        for fname in os.listdir(folder):
            if not fname.endswith('.csv'):
                continue
            subj = fname.replace('.csv', '').lower()
            df = pd.read_csv(os.path.join(folder, fname))
            df['subject'] = subj
            if max_epochs and len(df) > max_epochs:
                df = df.sample(n=max_epochs, random_state=42)
            df['label'] = label
            dfs.append(df)
    return pd.concat(dfs, ignore_index=True) if dfs else None

def loso_eval(model, param_grid, X, y, groups):
    logo = LeaveOneGroupOut()
    accs = []

    # Внутрисубъектная нормализация
    X_norm = X.copy()
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X_norm[mask], axis=0)
        s = np.std(X_norm[mask], axis=0)
        s[s == 0] = 1e-10
        X_norm[mask] = (X_norm[mask] - m) / s

    for train_idx, test_idx in logo.split(X_norm, y, groups):
        X_train, X_test = X_norm[train_idx], X_norm[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]
        train_groups = groups[train_idx]

        if len(np.unique(y_train)) < 2 or len(np.unique(y_test)) < 2:
            continue

        if param_grid is not None:
            inner_logo = LeaveOneGroupOut()
            grid = GridSearchCV(model, param_grid,
                                cv=inner_logo.split(X_train, y_train, train_groups),
                                scoring='accuracy', n_jobs=N_JOBS)
            grid.fit(X_train, y_train)
            best_model = grid.best_estimator_
        else:
            best_model = model
            best_model.fit(X_train, y_train)

        pred = best_model.predict(X_test)
        accs.append(accuracy_score(y_test, pred))

    return np.mean(accs) if accs else 0.5

# ---------- ЗАГРУЗКА ДАННЫХ ----------
df = load_data(CULTURE, COMPARISON)

# Автоматически находим и удаляем любые столбцы с NaN
feat_cols = [c for c in df.columns if c not in ['label', 'subject']]
bad = [c for c in feat_cols if df[c].isnull().any()]
if bad:
    print(f'Удалено {len(bad)} столбцов с NaN')
    df = df.drop(columns=bad)
    feat_cols = [c for c in df.columns if c not in ['label', 'subject']]

X = df[feat_cols].values
y = (df['label'] == 'own').astype(int)
groups = df['subject'].values

# Удаляем строки с NaN (если вдруг остались)
nan_mask = ~np.isnan(X).any(axis=1)
X = X[nan_mask]
y = y[nan_mask]
groups = groups[nan_mask]

# ---------- МОДЕЛИ ДЛЯ СРАВНЕНИЯ ----------
models = {
    'Dummy (most_frequent)': (DummyClassifier(strategy='most_frequent'), None),
    'Dummy (stratified)': (DummyClassifier(strategy='stratified'), None),
    'Logistic Regression': (LogisticRegression(max_iter=5000), {'C': [0.0001, 0.001, 0.01, 0.1, 1]}),
    'Random Forest': (RandomForestClassifier(n_estimators=100, random_state=42),
                      {'max_depth': [5, 10], 'min_samples_leaf': [5]}),
    'Linear SVM (наш)': (LinearSVC(max_iter=10000, dual=False), {'C': [0.0001, 0.001, 0.01, 0.1, 1]}),
}

# ---------- ВЫЧИСЛЕНИЕ ТОЧНОСТИ ----------
print(f'Сравнение baseline-моделей ({CULTURE}, {COMPARISON[0]} vs {COMPARISON[1]})\n')
for name, (model, param_grid) in models.items():
    acc = loso_eval(model, param_grid, X, y, groups)
    print(f'{name}: точность LOSO = {acc:.3f}')