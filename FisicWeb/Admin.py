print('Введите название задачи:', end=' ')
a=input()
with open(a+'.txt', 'w') as f:
    print('Введите текст задачи:')
    text=input()
    f.write(text+'\n')
    print('Введите переменные:')
    b=input()
    while b!='End':
        f.write(b+'\n')
        b=input()
