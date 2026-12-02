#include <iostream>
#include <mpi.h>
#include <cmath>
#include <cfloat>
#include <cstring>

using namespace std;

#define N 320
#define a 10e5
#define e 10e-8

#define X0 -1
#define Y0 -1
#define Z0 -1

int num = 0;
int pcRank = 0;
int slabZ = 0;

double Hx = 2 / (double)(N - 1);
double Hy = 2 / (double)(N - 1);
double Hz = 2 / (double)(N - 1);

double phi(double x, double y, double z){
    return x*x + y*y + z*z;
}

double ro(double x, double y, double z){
    return 6 - a * phi(x, y, z);
}

double X(int i) {
    return (X0 + i * Hx);
}

double Y(int j) {
    return (Y0 + j * Hy);
}

double Z(int k) {
    return (Z0 + k * Hz);
}

int getId(int i, int j, int k) {
    return N * N * i + N * j + k;
}

void initPhi(int size, double* slab){
    for (int i = 0; i < size + 2; i++){
        double z = Z(i + slabZ);
        bool edgeZ = z == Z0 || z == Z0 + 2;
        for(int j = 0; j < N; j++){
            bool edgeX = j == 0 || j == N - 1;
            for(int k = 0; k < N; k++){
                bool edgeY = k == 0 || k == N - 1;
                if (edgeX || edgeY || edgeZ) {
                    slab[getId(i, j, k)] = phi(X(j), Y(k), z);
                }
            }
        }
    }
}

double calcDelta(double* arr){
    double deltaMax = 0;
    for(int i = 0; i < N; i++){
        for (int j = 0; j < N; j++){
            for(int k = 0; k < N; k++){
                deltaMax = max(deltaMax, abs(arr[getId(i, j, k)] - phi(X(i), Y(j), Z(k))));
            }
        }
    }
    return deltaMax;
}

double newPhi(double* slab, int i, int j, int k, int z) {
    return ((slab[getId(i + 1, j, k)] + slab[getId(i - 1, j, k)]) / (Hz * Hz) +
            (slab[getId(i, j + 1, k)] + slab[getId(i, j - 1, k)]) / (Hx * Hx) +
            (slab[getId(i, j, k + 1)] + slab[getId(i, j, k - 1)]) / (Hy * Hy) -
            ro(X(j), Y(k), z)) / (2/(Hx * Hx) + 2/(Hy * Hy) + 2/(Hz * Hz) + a);
}

double updateSlab(int id, double* slab, double* slabBuf){
    int absZ = slabZ + id;
    double deltaMax = DBL_MIN;
    double z;

    if (absZ == 0 || absZ == N - 1){
        memcpy(slabBuf + id*N*N, slab + id*N*N, N*N*sizeof(double));
        return 0;
    }
    z = Z(absZ);

    for(int i = 0; i < N; i++){
        for (int j = 0; j < N; j++){
            if(i == 0 || i == N - 1 || j == 0 || j == N - 1){
                slabBuf[getId(id, i, j)] = slab[getId(id, i, j)];
                continue;
            }
            slabBuf[getId(id, i, j)] = newPhi(slab, id, i, j, z);
            
            if (abs(slabBuf[getId(id, i, j)] - slab[getId(id, i, j)]) > deltaMax){
                deltaMax = slabBuf[getId(id, i, j)] - slab[getId(id, i, j)];
            }
        }
    }

    return deltaMax;
}

void yacobi(int size, double* slab) {
    double* slabBuf = new double[(size + 2) * N * N];
    double deltaMax = DBL_MAX;
    MPI_Request req[4];

    do {
        double delta = DBL_MIN;

        if(pcRank != 0){
            MPI_Isend(slabBuf + N*N, N*N, MPI_DOUBLE, pcRank - 1, 888, MPI_COMM_WORLD, &req[1]);
            MPI_Irecv(slabBuf, N*N, MPI_DOUBLE, pcRank - 1, 888, MPI_COMM_WORLD, &req[0]);
        }

        if(pcRank != num - 1){
            MPI_Isend(slabBuf + N*N*size, N*N, MPI_DOUBLE, pcRank + 1, 888, MPI_COMM_WORLD, &req[3]);
            MPI_Irecv(slabBuf + N*N*(size + 1), N*N, MPI_DOUBLE, pcRank + 1, 888, MPI_COMM_WORLD, &req[2]);
        }

        for (int id = 2; id < size; id++){
            delta = max(delta, updateSlab(id, slab, slabBuf));
        }

        if(pcRank != num - 1){
            MPI_Wait(&req[2], MPI_STATUS_IGNORE);
            MPI_Wait(&req[3], MPI_STATUS_IGNORE);
        }

        if(pcRank != 0){
            MPI_Wait(&req[0], MPI_STATUS_IGNORE);
            MPI_Wait(&req[1], MPI_STATUS_IGNORE);
        }

        delta = max(delta, updateSlab(1, slab, slabBuf));
        delta = max(delta, updateSlab(size, slab, slabBuf));

        memcpy(slab, slabBuf, (size + 2) * N * N * sizeof(double));

        MPI_Allreduce(&delta, &deltaMax, 1, MPI_DOUBLE, MPI_MAX, MPI_COMM_WORLD);
    } while (deltaMax > e);

    delete [] slabBuf;
}

int main(int argc, char* argv[]){
    MPI_Init(&argc, &argv);
    MPI_Comm_size(MPI_COMM_WORLD, &num);
    MPI_Comm_rank(MPI_COMM_WORLD, &pcRank);

    if (N % num && pcRank == 0) {
        cout << "Grid size " << N << " should be divisible by the num " << endl;
        return 0;
    }

    int size = N / num;
    slabZ = pcRank * size - 1;
    double* slab = new double[(size + 2) * N * N] {};
    
    initPhi(size, slab);

    double start = MPI_Wtime();
    yacobi(size, slab);
    double end = MPI_Wtime();

    double* arr;
    if (pcRank == 0){
        arr = new double [N * N * N];
    }

    MPI_Gather(slab + N*N, size * N*N, MPI_DOUBLE, arr, size * N*N, MPI_DOUBLE, 0, MPI_COMM_WORLD);

    if (pcRank == 0){
        cout << "Time taken: " << end - start << endl;
        cout << "Delta: " << calcDelta(arr) << endl;
        delete [] arr;
    }

    delete [] slab;

    MPI_Finalize();
    return 0;
}
