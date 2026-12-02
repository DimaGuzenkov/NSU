import h5py
print(h5py.__version__)
f = h5py.File('D:/EEG/China/fon/Co_sin_001_fon1.set', 'r')
print(list(f.keys()))