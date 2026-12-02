template <class Key, class Value, class Comparator = std::less<Key>, class Allocator = std::allocator<Key>>
class FlatMap {
    using Traits = std::allocator_traits<Allocator>;
public:
    class Iterator {
        friend class FlatMap<Key, Value>;
    public:
        Key first;
        Value second;

        ~Iterator() = default;
        Iterator(const Iterator& it) { first = it.first; second = it.second; }

        Iterator& operator=(const Iterator& it) { first = it.first; second = it.second; return *this; }
    private:
        Iterator() = default;
    };

    
    
    explicit FlatMap(const size_t capacity = 4);
    ~FlatMap() { delete [] data; }

    FlatMap(const FlatMap& other);
    FlatMap(FlatMap&& other) noexcept;

    FlatMap& operator=(const FlatMap& other);
    FlatMap& operator=(FlatMap&& other) noexcept;

    Value& operator[](const Key& key);

    bool contains(const Key& key) const noexcept { return bin_search(key) >= 0; }
    size_t size() const noexcept { return count; }
    size_t erase(const Key& key);
    void clear() noexcept { count = 0; }

    const Iterator* begin() const noexcept { return data; }
    const Iterator* end() const noexcept { return data + count; }
    const Iterator* find(const Key& key) const noexcept { int id = bin_search(key); return (id < 0) ? end() : data + id; }
private:
    Iterator* data;
    int count;
    size_t capacity;

    int bin_search(const Key& key) const noexcept;
    void right_shift(const int i);
    void left_shift(const int i);
    void swap(FlatMap &other) noexcept;
};

template<class Key, class Value, class Comparator = std::less<Key>, class Allocator = std::allocator<Key>>
void FlatMap<Key, Value, Comparator, Allocator>::swap(FlatMap &other) noexcept {
    Iterator* tdata = other.data;
    int tcount = other.count;
    size_t tcapacity = other.capacity;
    other.data = this->data;
    other.count = this->count;
    other.capacity = this->capacity;
    this->data = tdata;
    this->count = tcount;
    this->capacity = tcapacity;
}

template<class Key, class Value>
FlatMap<Key, Value>::FlatMap(FlatMap&& other) noexcept {
    data = other.data;
    count = other.count;
    capacity = other.capacity;
    other.data = nullptr;
    other.count = 0;
}

template<class Key, class Value>
FlatMap<Key, Value>::FlatMap(const FlatMap& other) {
    count = other.count;
    capacity = other.capacity;
    data = new Iterator[capacity];
    for (int i = 0; i < count; ++i) {
        data[i] = other.data[i];
    }
}

template<class Key, class Value>
FlatMap<Key, Value>& FlatMap<Key, Value>::operator=(FlatMap&& other) noexcept {
    if (&other != this) {
        data = other.data;
        count = other.count;
        capacity = other.capacity;
        other.data = nullptr;
        other.count = 0;
    }
    return *this;
}

template<class Key, class Value>
FlatMap<Key, Value>& FlatMap<Key, Value>::operator=(const FlatMap& other) {
    if (&other != this) {
        FlatMap(other).swap(*this);
    }
    return *this;
}

template<class Key, class Value>
size_t FlatMap<Key, Value>::erase(const Key& key) {
    int id = bin_search(key);
    if (id < 0) {
        return 0;
    }
    left_shift(id);
    return 1;
}

template <class Key, class Value>
FlatMap<Key, Value>::FlatMap(const size_t capacity): capacity(capacity) {
    count = 0;
    data = new Iterator[capacity];
}

template <class Key, class Value>
int FlatMap<Key, Value>::bin_search(const Key &key) const noexcept {
    int first = 0;
    int last = count - 1;
    while (first <= last) {
        int mid = (first + last) / 2;
        if (data[mid].first < key) {
            first = mid + 1;
        } else if (key < data[mid].first) {
            last = mid - 1;
        } else {
            return mid;
        }
    }
    return -first - 1;
}

template <class Key, class Value>
void FlatMap<Key, Value>::right_shift(const int id) {
    FlatMap temp((count + 1 == capacity) ? capacity * 2 : capacity);
    temp.count = count + 1;
    try {
        for (int i = 0; i < id; ++i) {
            temp.data[i] = data[i];
        }
        for (int i = temp.count - 1; i > id; --i) {
            temp.data[i] = data[i - 1];
        }
    } catch (...) {
        throw;
    }
    swap(temp);
}

template <class Key, class Value>
void FlatMap<Key, Value>::left_shift(const int id) {
    FlatMap temp(*this);
    --temp.count;
    try {
        for (int i = id; i > temp.count; --i) {
            temp.data[i] = temp.data[i + 1];
        }
    } catch (...) {
        throw;
    }
    swap(temp);
}

template <class Key, class Value>
Value& FlatMap<Key, Value>::operator[](const Key &key) {
    int id = bin_search(key);
    if (id < 0) {
        id = -id - 1;
        right_shift(id);
        data[id].first = key;
    }
    return data[id].second;
}
