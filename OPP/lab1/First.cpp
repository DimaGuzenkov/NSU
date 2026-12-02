#include <iostream>
#include <cmath>
#include <cstring>
#include <mpi.h>


const long int N = 6400;
const double e2 = 0.00001 * 0.00001;
const double parameter =  0.0001;


double square_norm(const double* u, int n){
    double norm = 0;
    for (int i = 0; i < n; i++){
        norm += u[i]*u[i];
    }
    return norm;
 }


 void sub(double* a, double* b, double* c, double k, int n){
    for (int i = 0; i < n; i++) {
        c[i] = a[i] - k * b[i];
    }
 }


 void mul(double* A, double* vec, double* result, int rowcount) {
    for (int i = 0; i < N; ++i){
        result[i] = 0;
        for (int j = 0; j < rowcount; ++j){
            result[i] += A[j * N + i] * vec[j];
        }
    }
 }


//  void matrix_op(double* a, double* x, double* b, double* res, int n, int k) {
//     for (int i = 0; i < k; ++i) {
//         res[i] = 0;
//         for (int j = 0; j < n; ++j) {
//             res[i] += a[i * n + j] * x[j];
//         }
//         res[i] -= b[i];
//     }
// }


 double drand(double low, double high) {
    double f = (double)rand() / RAND_MAX;
    return low + f * (high - low);
 }


 void generate_matrix(double* matrix) {
    for(int i = 0; i < N; i++){
        for(int j = 0; j < i; j++){
            matrix[i * N + j] = matrix[j*N + i];
        }
        for(int j = i; j < N; j++){
            matrix[i * N + j] = drand(-2, 2);
            if(i == j){
                matrix[i * N + j] = fabs(matrix[i * N + j]) + 400.0;
            }
        }
    }
 }


 int main(int argc, char** argv) {
    srand(time(0));
 
    int rank, size;
    MPI_Init(&argc, &argv);
    MPI_Comm_size(MPI_COMM_WORLD, &size);
    MPI_Comm_rank(MPI_COMM_WORLD, &rank);
    int local_size = N / size;

    double* ABuf  = (double*)malloc(N * local_size * sizeof(double));
    double* AxBuf = (double*)malloc(local_size * sizeof(double));
    double* Ax = nullptr;

    double* x = (double*)malloc(N * sizeof(double));
    double* newx = nullptr;
    double* A = nullptr;
    double* b = (double*)malloc(N * sizeof(double));
    double tau = parameter;
    double local_norm = 0;
    double startTime = 0, endTime = 0, currentTime = 0;

    bool timeOut = false;
    int timeLimit = 120;
    double res = 1;
    double Axb_norm;
    double normb;

    if (rank == 0){
        A = (double*)malloc(N * N * sizeof(double));
        generate_matrix(A);
        Ax = (double*)malloc(N * sizeof(double));
        newx = (double*)malloc(N * sizeof(double));
        for (long i = 0; i < N; i++) {
            // prevX[i] = drand(1,5);
            x[i] = drand(1, 5);
            b[i] = drand(1, N);
        }
        // mul(A, prevX, Ax, N); // A*xn
        normb = square_norm(b, N);
    }

    MPI_Bcast(b, N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    MPI_Bcast(&res, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);

    MPI_Scatter(A, N * local_size, MPI_DOUBLE, ABuf, N * local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);

    startTime = MPI_Wtime();
    int countIt = 0;
    while (res >= e2) {
        MPI_Bcast(x, N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
        mul(ABuf, x, AxBuf, local_size);
        MPI_Gather(AxBuf, local_size, MPI_DOUBLE, Ax, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
        // local_norm = square_norm(Axb_part, local_size);
        // MPI_Reduce(local_norm, Axb_norm, 1, MPI_DOUBLE, MPI_SUM, MPI_COMM_WORLD);
        if (rank == 0) {
            sub(Ax, b, Ax, 1, N);
            res = square_norm(Ax, N) / normb;
            sub(x, Ax, newx, tau, N);
            memcpy(x, newx, N);
            ++countIt;
        }
        MPI_Bcast(&res, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    }

    endTime = MPI_Wtime();
    if (rank == 0) {
        printf("That took %lf seconds\n", endTime-startTime);
        printf("Iterations: %d\n", countIt);
    }

    MPI_Finalize();
    return 0;
 }