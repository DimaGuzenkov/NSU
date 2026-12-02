#include <iostream>
#include <fstream>
#include <string>
#include <tuple>
#include <sstream>
#include <exception>


class Exception : public std::exception {
public:
    Exception(const std::string& str) : comment(str) {}
    const char* what() const noexcept override { return comment.c_str(); }
private:
    std::string comment;
};


template <typename Tuple, std::size_t... Indices>
void print(std::ostream& out, const Tuple& t, std::index_sequence<Indices...>) {
    ((out << (Indices == 0 ? "" : ", ") << std::get<Indices>(t)), ...);
    
}


template<typename... T>
std::ostream& operator<<(std::ostream& out, const std::tuple<T...>& t) {
    print(out, t, std::make_index_sequence<sizeof...(T)>{});
    return out;
}


template <typename T>
void read_single(std::istream& in, T& value) {
    std::string item;
    if (std::getline(in, item, ',')) {
        std::stringstream item_stream(item);
        item_stream >> value;
        if (!item_stream)
            throw Exception("Invalid type of argument \"" + item + "\".\n");
    } else {
        throw Exception("Line is too short.\n");
    }
}


template <typename Tuple, std::size_t... Indices>
void write(std::istream& in, Tuple& t, std::index_sequence<Indices...>) {
    ((read_single(in, std::get<Indices>(t))), ...);
}


template<typename... T>
std::istream& operator>>(std::istream& in, std::tuple<T...>& t) {
    std::string s;
    std::getline(in, s);
    std::stringstream ss(s);
    write(ss, t, std::make_index_sequence<sizeof...(T)>{});
    return in;
}


template<typename... T>
class CSVParser {
public:
    CSVParser(std::ifstream& csv, size_t skip_lines);

    class Iterator {
    public:
        Iterator(std::istream& in, std::streampos p) : pos(p), in(in) {
            if (pos >= 0) in >> data;
        }
        bool operator==(const Iterator& other) { return pos == other.pos; }
        bool operator!=(const Iterator& other) { return pos != other.pos; }
        Iterator& operator++();
        std::tuple<T...>& operator*() { return data; }
    private:
        std::tuple<T...> data;
        std::streampos pos;
        std::istream& in;
    };

    Iterator begin();
    Iterator end() { return Iterator(csv, _end); }
protected:
    std::istream& csv;
    std::streampos _begin;
    std::streampos _end = -1;
};


template<typename... T>
CSVParser<T...>::CSVParser(std::ifstream& csv, size_t skip_lines) : csv(csv) {
    std::streampos pos = csv.tellg();
    csv.clear();
    csv.seekg(0);
    for (size_t i = 0; i < skip_lines; ++i) {
        std::string line;
        std::getline(csv, line);
    }
    _begin = csv.tellg();
    csv.seekg(pos);
}


template<typename... T>
typename CSVParser<T...>::Iterator CSVParser<T...>::begin() {
    csv.clear();
    csv.seekg(_begin);
    return Iterator(csv, _begin);
}


template<typename... T>
typename CSVParser<T...>::Iterator& CSVParser<T...>::Iterator::operator++() {
    pos = in.tellg();
    if (pos >= 0)
        in >> data;
    return *this;
}


int main() {
    std::ifstream csv("data.csv");
    try {
        CSVParser<std::string, std::string, int> parser(csv, 0);
        for (auto& i : parser) {
            std::cout << i << "\n";
        }
    }
    catch (std::exception& ex) {
        std::cerr << ex.what();
        return errno;
    }
    return 0;
}
