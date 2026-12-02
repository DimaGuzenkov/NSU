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


void smul(double* A, double* vec, double* result, int rowcount) {
    for (int i = 0; i < rowcount; ++i){
        // result[i] = 0;
        for (int j = 0; j < rowcount; ++j){
            result[i] += A[j * N + i] * vec[j];
        }
    }
}


void mul(double* A, double* vec, double* result, int rowcount) {
    for (int i = 0; i < rowcount; ++i){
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


int check(double* A, double* x, double* b, double* Ax) {
    mul(A, x, Ax, N);
    int c = 0;
    for (int i = 0; i < N; ++i) {
        if (fabs(Ax[i] - b[i]) > 0.1) ++c;
    }
    return c;
}


int main(int argc, char** argv) {
    srand(time(0));
 
    int rank, size;
    MPI_Init(&argc, &argv);
    MPI_Comm_size(MPI_COMM_WORLD, &size);
    MPI_Comm_rank(MPI_COMM_WORLD, &rank);
    int local_size = N / size;

    // MPI_Comm ring_comm;
    // int dims[1] = {size};
    // int periods[1] = {1};
    // int reorder = 0;
    // MPI_Cart_create(MPI_COMM_WORLD, 1, dims, periods, reorder, &ring_comm);
    
    int left, right;
    left = (size + rank - 1) % size;
    right = (rank + 1) % size;
    // MPI_Cart_shift(ring_comm, 0, 1, &left, &right);

    double* ABuf = (double*)malloc(N * local_size * sizeof(double));
    double* xBuf = (double*)malloc(local_size * sizeof(double));
    double* xRecv = (double*)malloc(local_size * sizeof(double));
    double* bBuf = (double*)malloc(local_size * sizeof(double));
    double* AbxBuf = (double*)malloc(local_size * sizeof(double));

    // double* xTest = (double*)malloc(local_size * sizeof(double));

    double* A = nullptr;
    double* b = nullptr;
    double* x = nullptr;
    double tau = parameter;
    double startTime = 0, endTime = 0, currentTime = 0;

    double local_norm = 0;
    double normAxb = 0;
    double normb = 0;
    double res = 1;

    if (rank == 0) {
        b = (double*)malloc(N * sizeof(double));
        x = (double*)malloc(N * sizeof(double));
        for (long i = 0; i < N; i++) {
            x[i] = drand(1, 5);
            b[i] = drand(1, N);
        }
        A = (double*)malloc(N * N * sizeof(double));
        generate_matrix(A);
        normb = square_norm(b, N);
    }

    MPI_Bcast(&normb, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    MPI_Scatter(A, N * local_size, MPI_DOUBLE, ABuf, N * local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    MPI_Scatter(b, local_size, MPI_DOUBLE, bBuf, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    MPI_Scatter(x, local_size, MPI_DOUBLE, xBuf, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    // MPI_Scatter(x, local_size, MPI_DOUBLE, xTest, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    int countIt = 0;
    startTime = MPI_Wtime();
    int count = 0;
    while (res >= e2) {
        memset(AbxBuf, 0, local_size * sizeof(double));
        for (int i = 0; i < size; ++i) {
            smul(ABuf + (i + rank) % size * local_size, xBuf, AbxBuf, local_size);
            MPI_Sendrecv(xBuf, local_size, MPI_DOUBLE, left, 0, xRecv, local_size, MPI_DOUBLE, right, 0, MPI_COMM_WORLD, MPI_STATUS_IGNORE);
            memcpy(xBuf, xRecv, local_size * sizeof(double));
            MPI_Barrier(MPI_COMM_WORLD);
        }
        // for (int i = 0; i < local_size; ++i) {
        //     if (xTest[i] != xBuf[i]) {
        //         ++count;
        //         break;
        //     }
        // }
        sub(AbxBuf, bBuf, AbxBuf, 1, local_size);
        local_norm = square_norm(AbxBuf, local_size);
        MPI_Allreduce(&local_norm, &normAxb, 1, MPI_DOUBLE, MPI_SUM, MPI_COMM_WORLD);
        sub(xBuf, AbxBuf, xBuf, tau, local_size);
        res = normAxb / normb;
        if (rank == 0) {
            ++countIt;
        }
        MPI_Barrier(MPI_COMM_WORLD);
    }
    MPI_Gather(xBuf, local_size, MPI_DOUBLE, x, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);
    endTime = MPI_Wtime();
    if (rank == 0) {
        printf("Succses: %d\n", check(A, x, b, ABuf));
        printf("That took %lf seconds\n", endTime-startTime);
        printf("Iterstions: %d\n", countIt);
        printf("%d", count);
        free(A);
        free(b);
        free(x);
    }
    free(ABuf);
    free(AbxBuf);
    free(xBuf);
    free(bBuf);

    // MPI_Comm_free(&MPI_COMM_WORLD);
    MPI_Finalize();
    return 0;
}