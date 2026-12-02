#include <iostream>
#include <tuple>
#include <string>


template<size_t i = 0, typename... T>
typename std::enable_if<i == sizeof...(T), void>::type
print(std::ostream& out, const std::tuple<T...>& t) {}


template<size_t i = 0, typename... T>
typename std::enable_if<i < sizeof...(T), void>::type
print(std::ostream& out, const std::tuple<T...>& t) {
    out << std::get<i>(t) << " ";
    print<i + 1>(out, t);
}


template<typename... T>
std::ostream& operator<<(std::ostream& out, const std::tuple<T...>& t) {
    print(out, t);
    return out;
}


int main() {
    std::tuple<int, std::string, int, std::string, double> t = {1, "skdjf", 3, "sdf", 5.2983};
    std::cout << t;
    return 0;
}
