#pragma once
#include <cstdint>
#include <cmath>

struct Color {
    uint8_t r, g, b, a;
    Color(uint8_t r = 255, uint8_t g = 255, uint8_t b = 255, uint8_t a = 255)
        : r(r), g(g), b(b), a(a) {
    }

    operator uint32_t() const { return pack_color(r, g, b, a); }

    inline static constexpr uint32_t pack_color(uint8_t r, uint8_t g, uint8_t b, uint8_t a = 255) {
        return (r << 24) | (g << 16) | (b << 8) | a;
    };


    inline static constexpr void unpack_color(uint32_t c, uint8_t& r, uint8_t& g, uint8_t& b, uint8_t& a) {
        r = (c >> 24) & 255;
        g = (c >> 16) & 255;
        b = (c >> 8) & 255;
        a = c & 255;
    }
};

static const uint32_t sky_color = Color::pack_color( 127, 199, 255 );
static const uint32_t ground_color = Color::pack_color( 254, 220, 150 );

struct Rect {
    int x, y, w, h;
    Rect(int x = 0, int y = 0, int w = 0, int h = 0)
        : x(x), y(y), w(w), h(h) {
    }
};

template<typename T>
struct Vector {
    T x, y;

    // Конструкторы
    Vector() : x(0), y(0) {}
    Vector(T x, T y) : x(x), y(y) {}

    // Сложение
    Vector<T> operator+(const Vector<T>& other) const {
        return { x + other.x, y + other.y };
    }

    // Вычитание
    Vector<T> operator-(const Vector<T>& other) const {
        return { x - other.x, y - other.y };
    }

    // Умножение на скаляр (слева)
    Vector<T> operator*(T scalar) const {
        return { x * scalar, y * scalar };
    }

    // Деление на скаляр
    Vector<T> operator/(T scalar) const {
        return { x / scalar, y / scalar };
    }

    // Составные операторы (+=, -=, *=, /=)
    Vector<T>& operator+=(const Vector<T>& other) {
        x += other.x;
        y += other.y;
        return *this;
    }

    Vector<T>& operator-=(const Vector<T>& other) {
        x -= other.x;
        y -= other.y;
        return *this;
    }

    Vector<T>& operator*=(T scalar) {
        x *= scalar;
        y *= scalar;
        return *this;
    }

    Vector<T>& operator/=(T scalar) {
        x /= scalar;
        y /= scalar;
        return *this;
    }

    // Унарный минус
    Vector<T> operator-() const {
        return { -x, -y };
    }

    bool operator==(const Vector<T>& p) const
    {
        return x == p.x && y == p.y;
    }

    bool operator!=(const Vector<T>& p) const
    {
        return !operator==(p);
    }

    bool operator<(const Vector<T>& p) const
    {
        return x < p.x && y < p.y;
    }

    bool operator<=(const Vector<T>& p) const
    {
        return *this == p || *this < p;
    }

    // Скалярное произведение (dot product)
    T dot(const Vector<T>& other) const {
        return x * other.x + y * other.y;
    }

    // Векторное произведение (псевдоскаляр для 2D)
    T cross(const Vector<T>& other) const {
        return x * other.y - y * other.x;
    }

    // Длина (норма) вектора
    float length() const {
        return std::sqrt(x * x + y * y);
    }

    // Квадрат длины (быстрее)
    T lengthSq() const {
        return x * x + y * y;
    }

    // Нормализация (возвращает новый вектор единичной длины)
    Vector<T> normalized() const {
        float len = length();
        if (len < 1e-6f) return Vector<T>(0, 0);
        return *this / len;
    }

    bool isNormalized() const {
        return std::abs(lengthSq() - 1) <= 1e-6;
    }

    Vector<T> rotate(Vector<T> direct) const {
        if (!direct.isNormalized()) {
            direct = direct.normalized();
        }
        Vector<T> p{};
        p.x = x * direct.y + y * direct.x;
        p.y = y * direct.y - x * direct.x;

        return p;
    }

    // Расстояние до другой точки
    float distanceTo(const Vector<T>& other) const {
        return (*this - other).length();
    }

    // Квадрат расстояния (быстрее)
    T distanceSqTo(const Vector<T>& other) const {
        return (*this - other).lengthSq();
    }

    Vector<T> abs() const
    {
        return { std::abs(x), std::abs(y) };
    }
};

// Свободные функции для умножения на скаляр (скаляр слева)

template<typename T>
inline Vector<T> operator*(T scalar, const Vector<T>& p) {
    return p * scalar;
}

template<typename T>
inline float dot(const Vector<T>& a, const Vector<T>& b) {
    return a.dot(b);
}

template<typename T>
inline float cross(const Vector<T>& a, const Vector<T>& b) {
    return a.cross(b);
}

using Point = Vector<float>;
using Cell = Vector<int>;
