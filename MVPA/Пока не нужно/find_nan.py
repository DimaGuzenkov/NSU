import os
import pandas as pd
from collections import Counter

BASE = 'D:/EEG_processed'
overall_channels = Counter()          # сколько раз встретился канал во всех файлах
file_channels = {}                    # {(culture, condition, fname): set_of_channels}

for culture in ['China', 'Russia']:
    for cond in ['own_see', 'own_rest', 'other_see', 'other_rest', 'fon_see', 'fon_rest']:
        folder = os.path.join(BASE, culture, cond)
        if not os.path.isdir(folder):
            continue
        for fname in os.listdir(folder):
            if not fname.endswith('.csv'):
                continue
            fpath = os.path.join(folder, fname)
            df = pd.read_csv(fpath)
            cols = set(df.columns) - {'subject'}   # исключаем служебный столбец
            file_channels[(culture, cond, fname)] = cols
            for c in cols:
                overall_channels[c] += 1

# Каналы, встречающиеся во всех файлах
total_files = len(file_channels)
print(f'Всего файлов: {total_files}')
common_all = [ch for ch, cnt in overall_channels.items() if cnt == total_files]
print(f'Каналов, присутствующих во всех файлах: {len(common_all)}')
if len(common_all) < 120:
    print('Наиболее частые каналы (топ-20):', overall_channels.most_common(20))

# Файлы с нестандартным набором (отклонение от самого частого набора)
most_common_set = None
max_count = 0
set_counts = Counter()
for cols in file_channels.values():
    frozen = frozenset(cols)
    set_counts[frozen] += 1
most_common_set, _ = set_counts.most_common(1)[0]
print(f'Самый распространённый набор каналов ({set_counts[most_common_set]} файлов):')
print(sorted(most_common_set))

print('\nФайлы с отличающимся набором каналов:')
differences = []
for (culture, cond, fname), cols in file_channels.items():
    diff = cols.symmetric_difference(most_common_set)
    if diff:
        differences.append((culture, cond, fname, diff))
for d in differences:
    print(f'{d[0]}/{d[1]}/{d[2]}: лишние/отсутствуют {d[3]}')

# Сохраним детали для разбора
if differences:
    diff_df = pd.DataFrame(differences, columns=['culture','condition','file','extra_or_missing'])
    diff_df.to_csv('channel_differences.csv', index=False)
    print('\nДетали сохранены в channel_differences.csv')
else:
    print('Все файлы имеют одинаковый набор каналов.')