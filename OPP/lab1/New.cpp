#include <iostream>
#include <cmath>
#include <mpi.h>

const long int N = 6400;
const double e2 = pow(10, -10);
const double parameter =  0.0001;

double square_norm(const double* u){
   double norm = 0;
   for (int i = 0; i < N; i++){
       norm += u[i]*u[i];
   }
   return norm;
}

void sub(double* a, double* b, double* c, int n){
   for (int i = 0; i < n; i++) {
       c[i] = a[i] - b[i];
   }
}

void mul(double* A, double* b, double* result, int n) {
   for(unsigned int i = 0; i < n; i++){
       result[i] = 0;
       for(unsigned int j = 0; j < N; j++){
           result[i] += A[i * N + j] * b[j];
       }
   }
}

void scalMul(double* A, double tau, int n){
   for (int i = 0; i < n; ++i) {
       A[i] = A[i] * tau;
   }
}

double drand(double low, double high) {
   double f = (double)rand() / RAND_MAX;
   return low + f * (high - low);
}

void generate_matrix(double* matrix) {
   for(int i = 0; i < N; i++){
       for(int j = 0; j < i; j++){
           matrix[i*N + j] = matrix[j*N + i];
       }
       for(int j = i; j < N; j++){
           matrix[i*N + j] = drand(-2, 2);
           if(i == j){
               matrix[i*N + j] = fabs(matrix[i*N + j]) + 400.0;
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

   double* ABuf  = (double*)malloc(N*local_size * sizeof(double));
   double* AxBuf = (double*)malloc(local_size * sizeof(double));

   double* prevX = nullptr;
   double* Ax = nullptr;
   double* nextX = nullptr;
   double* A = nullptr;
   double* b = nullptr;
   double tau = parameter;
   double startTime = 0, endTime = 0, currentTime = 0;

   double normAxb = 0;
   double normb = 0;
   double res = 1;
   b = (double*)malloc(N * sizeof(double));
   prevX = (double*)malloc(N * sizeof(double));
   Ax = (double*)malloc(N * sizeof(double));
   nextX = (double*)malloc(N * sizeof(double));

   for (long i = 0; i < N; i++) {
       prevX[i] = drand(1,5);
       nextX[i] = drand(1,5);
       b[i] = drand(1,N);
   }

   if (rank == 0){
       A = (double*)malloc(N * N * sizeof(double));
       generate_matrix(A);
       mul(A, prevX, Ax, N);
       normb = square_norm(b);
   }

   MPI_Bcast(b, N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
   MPI_Bcast(Ax,    N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
   MPI_Bcast(&res, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);
   MPI_Bcast(&normb, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);

   MPI_Scatter(A, N * local_size, MPI_DOUBLE, ABuf, N * local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);

   int countIt = 1;

   startTime = MPI_Wtime();

   while (res > e2){

       if(rank == 0) {
           for (long i = 0; i < N; i++) {
               prevX[i] = nextX[i];
           }
       }

       MPI_Bcast(prevX, N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
       MPI_Scatter(Ax, local_size, MPI_DOUBLE, AxBuf, local_size, MPI_DOUBLE, 0, MPI_COMM_WORLD);

       mul(ABuf, prevX, AxBuf, local_size);

       MPI_Allgather(AxBuf, local_size, MPI_DOUBLE, Ax, local_size, MPI_DOUBLE, MPI_COMM_WORLD);

       if(rank == 0){
            sub(Ax, b, Ax, local_size);
            normAxb = square_norm(Ax);
            scalMul(Ax, tau, local_size);
            sub(prevX, Ax, nextX, N);
            res = normAxb / normb;
            countIt++;
       }
       MPI_Bcast(nextX, N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
       MPI_Bcast(Ax,    N, MPI_DOUBLE, 0, MPI_COMM_WORLD);
       MPI_Bcast(&countIt, 1, MPI_INT, 0, MPI_COMM_WORLD);
       MPI_Bcast(&res, 1, MPI_DOUBLE, 0, MPI_COMM_WORLD);
       MPI_Barrier(MPI_COMM_WORLD);
   }

   endTime = MPI_Wtime();

   if (rank == 0){
        printf("That took %lf seconds\n",endTime-startTime);
        printf("Iterstions: %d\n", countIt);
        free(A);
   }
   free(ABuf);
   free(Ax);
   free(nextX);
   free(prevX);
   free(b);
   free(AxBuf);
   MPI_Finalize();
   return 0;
}