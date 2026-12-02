import pandas as pd, numpy as np, os
from sklearn.svm import LinearSVC
from sklearn.preprocessing import StandardScaler

BASE = 'D:/EEG_processed_final'
COMPARISON = ('own_rest', 'other_rest')
MAX_EPOCHS = 30

def load_data(culture, cond_pair):
    dfs = []
    for folder, label in [(os.path.join(BASE, culture, cond_pair[0]), 'own'),
                         (os.path.join(BASE, culture, cond_pair[1]), 'other')]:
        if not os.path.isdir(folder): continue
        for fname in os.listdir(folder):
            if not fname.endswith('.csv'): continue
            subj = fname.replace('.csv','').lower()
            df = pd.read_csv(os.path.join(folder, fname))
            df['subject'] = subj
            if MAX_EPOCHS and len(df) > MAX_EPOCHS:
                df = df.sample(n=MAX_EPOCHS, random_state=42)
            df['label'] = label
            dfs.append(df)
    return pd.concat(dfs, ignore_index=True) if dfs else None

# Загрузка
df_china = load_data('China', COMPARISON)
df_russia = load_data('Russia', COMPARISON)

# Находим общие "чистые" признаки (без NaN в обеих выборках)
feat_cols = [c for c in df_china.columns if c not in ['label','subject']]
bad_china = [c for c in feat_cols if df_china[c].isnull().any()]
bad_russia = [c for c in feat_cols if df_russia[c].isnull().any()]
all_bad = set(bad_china) | set(bad_russia)
good_cols = [c for c in feat_cols if c not in all_bad]
print(f'Удалено {len(all_bad)} плохих признаков, осталось {len(good_cols)}')

# Оставляем только чистые признаки
df_china_clean = df_china[good_cols + ['label','subject']]
df_russia_clean = df_russia[good_cols + ['label','subject']]

X_china = df_china_clean[good_cols].values
y_china = (df_china_clean['label'] == 'own').astype(int)
X_russia = df_russia_clean[good_cols].values
y_russia = (df_russia_clean['label'] == 'own').astype(int)

# Внутрисубъектная нормализация
for X, groups in [(X_china, df_china_clean['subject'].values),
                   (X_russia, df_russia_clean['subject'].values)]:
    for subj in np.unique(groups):
        mask = groups == subj
        m = np.mean(X[mask], axis=0)
        s = np.std(X[mask], axis=0)
        s[s == 0] = 1e-10
        X[mask] = (X[mask] - m) / s

# China -> Russia
scaler = StandardScaler().fit(X_china)
clf = LinearSVC(C=0.0001, max_iter=10000, dual=False).fit(scaler.transform(X_china), y_china)
pred = clf.predict(scaler.transform(X_russia))
acc_c2r = np.mean(pred == y_russia)

# Russia -> China
scaler = StandardScaler().fit(X_russia)
clf = LinearSVC(C=0.0001, max_iter=10000, dual=False).fit(scaler.transform(X_russia), y_russia)
pred = clf.predict(scaler.transform(X_china))
acc_r2c = np.mean(pred == y_china)

print(f'China -> Russia: {acc_c2r:.3f}')
print(f'Russia -> China: {acc_r2c:.3f}')