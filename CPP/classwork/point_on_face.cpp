#include <iostream>
#include <exception>
#include <math.h>
#include <fstream>

class OutOfRange : public std::exception {
public:
    const char* what() const noexcept override { return "Index out of range.\n"; }
};

class Shape {
public:
    virtual ~Shape() = default;

    virtual double get_area() const = 0;
};

class Rectangle : public Shape {
public:
    Rectangle(double h, double w) : height(h), width(w) {}
    virtual double get_area() const override { return height * width; }
private:
    double height;
    double width;
};

class Point : public Shape {
public:
    explicit Point(int dem) : demension(dem) { values = new double[demension]; }
    ~Point() { delete [] values; }

    Point(const Point& other);
    Point(Point&& other) noexcept;

    Point& operator=(const Point& other);
    Point& operator=(Point&& other) noexcept;

    double& operator[] (int i) const {}
    Point operator*(double a) const {}
    Point operator+(const Point &p) const;
    Point operator+(const double a) const;

    operator double*() { return values; }

    double distance() const {}
    virtual double get_area() const override { return 0; }
private:
    double *values;
    int demension;

    void swap(Point& other) noexcept;
};

void Point::swap(Point& other) noexcept {
    double* tval = other.values;
    int tdem = other.demension;
    other.values = values;
    other.demension = demension;
    values = tval;
    demension = tdem;
}

Point::Point(const Point& other) {
    demension = other.demension;
    values = new double[demension];
    for (int i = 0; i < demension; ++i) {
        values[i] = other.values[i];
    }
}

Point::Point(Point&& other) noexcept {
    demension = other.demension;
    values = other.values;
    other.values = nullptr;
    other.demension = 0;
}

Point& Point::operator=(const Point& other) {
    if (&other != this) {
        Point(other).swap(*this);
    }
    return *this;
}

Point& Point::operator=(Point&& other) noexcept {
    if (&other != this) {
        demension = other.demension;
        values = other.values;
        other.values = nullptr;
        other.demension = 0;
    }
    return *this;
}

double& Point::operator[] (int i) const {
    if (i >= demension) {
        throw OutOfRange();
    }
    return values[i];
}

Point Point::operator*(double a) const {
    Point res(demension);
    for (int i = 0; i < demension; ++i) {
        res[i] = (*this)[i] * a;
    }
    return res;
}

Point Point::operator+(const Point &p) const {
    if (demension != p.demension) {

    }
    Point res(demension);
    for (int i = 0; i < demension; ++i) {
        res[i] = (*this)[i] + p[i];
    }
    return res;
}

Point Point::operator+(const double a) const {
    if (demension != 1) {

    }
    Point res(demension);
    res.values[0] = (*this)[0] + a;
    return res;
}

double Point::distance() const {
    double temp = 0;
    for (int i = 0; i < demension; ++i) {
        temp += values[i] * values[i];
    }
    return sqrt(temp);
}

Point operator*(double a, const Point &p) { return p * a; }
Point operator+(double a, const Point &p) { return p + a; }

void print_area(const Shape& shape) {
    std::cout << shape.get_area() << "\n";
}

int main() {
    std::ifstream in;
    std::ofstream out;
    int dem;
    try {
        in.open("in.txt");
        in >> dem;
        Point p(dem);
        for (int i = 0; i < dem; i++) {
            in >> p[i];
        }
        in.close();
        out.open("out.txt");
        std::cout << (4 * p).distance();
        out.close();
    }
    catch (std::exception ex) {
        if (in.is_open()) {
            in.close();
        }
        if (out.is_open()) {
            out.close();
        }
        std::cerr << ex.what();
    }
}