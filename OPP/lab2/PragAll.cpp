#include <iostream>
#include <vector>
#include <math.h>
#include <ctime>
#include <omp.h>

const int n = 1000;


void set_data(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b) {
    for (int i = 0; i < n; ++i) {
        for (int j = 0; j < n; ++j) {
            a[i * n + j] = 1 + (i == j);
        }
    }
}


double square_mod(std::vector<double>& x) {
    double res = 0;
    for (int i = 0; i < n; ++i) {
        res += x[i] * x[i];
    }
    return res;
}


void matrix_op(std::vector<double>& a, std::vector<double>& x, std::vector<double>& b, std::vector<double>& res) {
    // int n = res.size();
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
    bool flag = true;
    std::vector<double> r(x.size());
    // matrix_op(a, x, b, r);
    #pragma omp parallel num_threads(2)
    {
        int id = omp_get_thread_num();
        int size = omp_get_num_threads();
        int whole = n / size;
        int part = n % size;
        int a_local_size = whole + ((id < part) ? 1 : 0);
        int start = whole * id + ((id < part) ? id : part);
        int end = start + a_local_size;
        
        // #pragma omp barrier
        // std::cout << start << " " << end << "\n";
        // #pragma omp barrier
        while (flag) {
            #pragma omp for schedule(static, 50)
            for (int i = 0; i < n; ++i) {
                x[i] -= tau * r[i];
            }
            #pragma omp barrier
            // for (int i = 0; i < n; i++) {
            //     std::cout << x[i] << " ";
            // }
            // std::cout << "\n";
            for (int i = start; i < end; ++i) {
                r[i] = 0;
                for (int j = 0; j < n; ++j) {
                    r[i] += a[i * n + j] * x[j];
                }
                r[i] -= b[i];
            }
            #pragma omp single
            {
                // matrix_op(a, x, b, r);
                flag = square_mod(r) / b_mod >= e;
            }
            #pragma omp barrier
        }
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