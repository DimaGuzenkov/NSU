#include <iostream>
#include <vector>
#define _USE_MATH_DEFINES
#include <math.h>
#include <ctime>
#include <omp.h>


const int n = 8000;


void set_data(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b) {
    for (int i = 0; i < n; ++i) {
        for (int j = 0; j < n; ++j) {
            a[i * n + j] = 1 + (i == j);
        }
    }
}


double square_mod(std::vector<double>& x) {
    double res = 0;
    #pragma omp parallel for
    for (int i = 0; i < x.size(); ++i) {
        res += x[i] * x[i];
    }
    return res;
}


void matrix_op(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b, std::vector<double>& res) {
    #pragma omp parallel for
    for (int i = 0; i < n; ++i) {
        res[i] = 0;
        for (int j = 0; j < n; ++j) {
            res[i] += a[i * n + j] * x[j];
        }
        res[i] -= b[i];
    }
}


void matrix_mul(std::vector<double>& a, std::vector<double>& x, std::vector<double>& res) {
    #pragma omp parallel for
    for (int i = 0; i < n; ++i) {
        res[i] = 0;
        for (int j = 0; j < n; ++j) {
            res[i] += a[i * n + j] * x[j];
        }
    }
}


double scalar_mul(std::vector<double>& a, std::vector<double>& b) {
    double res = 0;
    #pragma omp parallel for
    for (int i = 0; i < n; ++i) {
        res += a[i] * b[i];
    }
    return res;
}


void solve(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b) {
    double e = 0.00001 * 0.00001;
    double b_mod = square_mod(b);
    bool flag = true;
    std::vector<double> r(n), y(n);
    matrix_op(a, x, b, y);
    matrix_mul(a, y, r);
    while (flag) {
        double tau = scalar_mul(y, r) / scalar_mul(r, r);
        #pragma omp parallel for
        for (int i = 0; i < n; ++i) {
            x[i] -= tau * y[i];
        }
        matrix_op(a, x, b, y);
        matrix_mul(a, y, r);
        flag = square_mod(y) / b_mod >= e;
    }
}


bool chack_x(std::vector<double>& x) {
    for (int i = 0; i < n; ++i) {
        if (fabs(x[i] - 1.0) > 0.00001) return false;
    }
    return true;
}


bool chack_x1(std::vector<double>& x, std::vector<double>& u) {
    for (int i = 0; i < n; ++i) {
        if (fabs(x[i] - u[i]) > 0.1) return false;
    }
    return true;
}


int main() {
    std::vector<double> a(n * n);
    std::vector<double> x(n, 0);
    std::vector<double> b(n);
    std::vector<double> u(n);
    omp_set_num_threads(2);
    for (int i = 0; i < n; ++i) {
        u[i] = rand();
    }
    set_data(a, x, b);
    matrix_mul(a, u, b);
    clock_t start = clock();
    solve(a, x, b);
    clock_t end = clock();
    std::cout << chack_x1(x, u) << "\n";
    
    std::cout << (float)(end - start) << "\n";
    // for (int i = 0; i < n; i++) {
    //     std::cout << x[i] << " ";
    // }
}