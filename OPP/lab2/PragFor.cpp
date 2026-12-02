#include <iostream>
#include <vector>
#include <math.h>
#include <omp.h>
#include <ctime>


const int n = 1000;


void set_data(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b) {
    #pragma omp parallel for
    for (int i = 0; i < n; ++i) {
        for (int j = 0; j < n; ++j) {
            a[i * n + j] = 1 + (i == j);
        }
    }
}


double square_mod(std::vector<double>& x) {
    double res = 0;
    // int n = x.size();
    for (int i = 0; i < x.size(); ++i) {
        res += x[i] * x[i];
    }
    return res;
}


void matrix_op(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b, std::vector<double>& res) {
    // int n = res.size();
    #pragma omp parallel for
    for (int i = 0; i < n; ++i) {
        res[i] = 0;
        for (int j = 0; j < n; ++j) {
            res[i] += a[i * n + j] * x[j];
        }
        res[i] -= b[i];
    }
}


void solve(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b) {
    double tau = 0.01;
    double e = 0.00001 * 0.00001;
    double b_mod = square_mod(b);
    std::vector<double> r(x.size());
    matrix_op(a, x, b, r);
    // double g = square_mod(r) / b_mod;
    while (square_mod(r) / b_mod >= e) {
        #pragma omp parallel for
        for (int i = 0; i < n; ++i) {
            x[i] -= tau * r[i];
        }
        matrix_op(a, x, b, r);
    }
}


bool chack_x(std::vector<double>& x) {
    for (int i = 0; i < n; ++i) {
        if (fabs(x[i] - 1.0) > 0.00001) return false;
    }
    return true;
}


int main() {
    std::vector<double> a(n * n);
    std::vector<double> x(n, -1000);
    std::vector<double> b(n, n + 1);
    std::cout << omp_get_max_threads() << "\n";
    omp_set_num_threads(1);
    set_data(a, x, b);
    clock_t start = clock();
    
    solve(a, x, b);
    clock_t end = clock();
    std::cout << chack_x(x) << "\n";
    
    std::cout << (float)(end - start) << "\n";
    // for (int i = 0; i < n; i++) {
    //     std::cout << x[i] << " ";
    // }
}