#include <cstdlib>
#include <iostream>
#include <mpi.h>
#include <cmath>

double rand_double(){
    return (double)rand()/RAND_MAX*50.0 - 2.0;
}

void DataInitialization(double* pMatrix, int rowCount, int colCount) {
    for (int i = 0; i < rowCount; i++){
       for (int j = 0; j < colCount; j++){
           pMatrix[i*colCount + j] = rand_double();
       }
   }
}

void SetToZero(double* pMatrix, int rowCount, int colCount) {
    for (int i = 0; i < rowCount; i++){
        for (int j = 0; j < colCount; j++){
            pMatrix[i*colCount + j] = 0;
        }
    }
}

void PrintVector(double* pVector, int Size, int num) {
    printf("proc #%d ", num);
    for (int i = 0; i < Size; i++)
        printf("%7.4f ", pVector[i]);
    printf("\n");
}

void PrintMatrix(double* pMatrix, int RowCount, int ColCount) {
    int i, j;
    for (i = 0; i < RowCount; i++) {
        for (j = 0; j < ColCount; j++)
            printf("%7.4f ", pMatrix[i * ColCount + j]);
        printf("\n");
    }
}

void MatrixMul(double* A, double* B, double* C, int n1, int n2, int n3) {
    int i, j, k;
    for (i = 0; i < n1; i++) {
        for (j = 0; j < n3; j++)
            for (k = 0; k < n2; k++)
                C[i*n3 + j] += A[i*n2 + k] * B[k*n3 + j];
    }
}



MPI_Comm GridComm;
MPI_Comm ColComm;
MPI_Comm RowComm;
int GridCoords[2];
int num = 0;
int rank = 0;
int p1 = 4;
int p2 = 4;
int n1 = 4200;
int n2 = 1000;
int n3 = 3600;

void CreateGridCommunicators(){
    int dimSize[2] = {p1, p2};
    int periodic[2] = {1, 1};
    int subDimension[2];

    MPI_Cart_create(MPI_COMM_WORLD, 2, dimSize, periodic, 0, &GridComm);
    MPI_Cart_coords(GridComm, rank, 2, GridCoords);

    subDimension[0] = 0;
    subDimension[1] = 1;
    MPI_Cart_sub(GridComm, subDimension, &RowComm);

    subDimension[0] = 1;
    subDimension[1] = 0;
    MPI_Cart_sub(GridComm, subDimension, &ColComm);
}

void InitializeProcess(double* &A, double* &B, double* &C,
                       double* &Ablock, double* &Bblock, double* &Cblock, int &ABlockSize, int &BBlockSize ) {

    ABlockSize = n1 / p1;
    BBlockSize = n3 / p2;

    Ablock = new double [n2 * ABlockSize];
    Bblock = new double [n2 * BBlockSize];
    Cblock = new double [ABlockSize * BBlockSize];

    if (rank == 0){
        A = new double [n1 * n2];
        B = new double [n2 * n3];
        C = new double [n1 * n3];
        DataInitialization(A, n1, n2);
        DataInitialization(B, n2, n3);
        SetToZero(C, n1, n3);
    }

    SetToZero(Cblock, ABlockSize, BBlockSize);
}

void TerminateProcess (double* A, double* B, double* C, double* Ablock, double* Bblock, double* Cblock){
    if (rank == 0){
        delete [] A;
        delete [] B;
        delete [] C;
    }
    delete [] Ablock;
    delete [] Bblock;
    delete [] Cblock;
}

void DataDistribution(double* A, double* B, double* Ablock, double* Bblock, int ABlockSize, int BBlockSize) {

    if (GridCoords[1] == 0) {
        MPI_Scatter(A, ABlockSize * n2, MPI_DOUBLE, Ablock,
                ABlockSize * n2, MPI_DOUBLE, 0, ColComm);
    }

    MPI_Bcast(Ablock, ABlockSize * n2, MPI_DOUBLE, 0, RowComm);
    MPI_Datatype col, coltype;

    MPI_Type_vector(n2, BBlockSize, n3, MPI_DOUBLE, &col);
    MPI_Type_commit(&col);
    MPI_Type_create_resized(col, 0, BBlockSize * sizeof(double), &coltype);
    MPI_Type_commit(&coltype);

    if (GridCoords[0] == 0) {
        MPI_Scatter(B, 1, coltype, Bblock, n2 * BBlockSize, MPI_DOUBLE, 0, RowComm);
    }

    MPI_Bcast(Bblock, BBlockSize * n2, MPI_DOUBLE, 0, ColComm);
}

void gatherMatrix(double* &C, double* &Cblock, int ABlockSize, int BBlockSize) {
    MPI_Datatype block, blocktype;
    MPI_Type_vector(ABlockSize, BBlockSize, n3, MPI_DOUBLE, &block);
    MPI_Type_commit(&block);

    MPI_Type_create_resized(block, 0, BBlockSize*sizeof(double), &blocktype);
    MPI_Type_commit(&blocktype);

    int* displ =  new int[num];
    int* rcount =  new int[num];
    for (int i = 0; i < num; ++i) {
        int cord[2];
        MPI_Cart_coords(GridComm, i, 2, cord);
        displ[i] = crd[0] * ABlockSize * p2 + crd[1] * p1;
        rcount[i] = 1;
    }

    MPI_Gatherv(Cblock, ABlockSize * BBlockSize, MPI_DOUBLE, C, rcount, displ, blocktype, 0, MPI_COMM_WORLD);
    delete [] displ;
    delete [] rcount;
}

int main(int argc, char* argv[]) {
    double* A = NULL;
    double* B = NULL;
    double* C = NULL;

    int ABlockSize = 0;
    int BBlockSize = 0;

    double *Ablock = NULL;
    double *Bblock = NULL;
    double *Cblock = NULL;

    MPI_Init(&argc, &argv);
    MPI_Comm_size(MPI_COMM_WORLD, &num);
    MPI_Comm_rank(MPI_COMM_WORLD, &rank);

    if ((n1 % p1 != 0) || (n3 % p2 != 0)) {
        if (rank == 0) {
            printf ("invalid grid size\n");
        }
    } else {
        if (rank == 0)
            printf("Arallel matrix multiplication program, on %d processes\n", num);
        CreateGridCommunicators();
    }

    InitializeProcess(A, B, C, Ablock, Bblock, Cblock, ABlockSize, BBlockSize);

    double startTime;

    if (rank == 0) {
        startTime = MPI_Wtime();
    }
    DataDistribution(A, B, Ablock, Bblock, ABlockSize, BBlockSize);
    MatrixMul(Ablock, Bblock, Cblock, ABlockSize, n2, BBlockSize);

    gatherMatrix(C, Cblock, ABlockSize, BBlockSize);

    if (rank == 0){
        double endTime = MPI_Wtime();
        printf("That took %lf seconds\n",endTime-startTime);
    }

    TerminateProcess(A, B, C, Ablock, Bblock, Cblock);
    MPI_Finalize();
    return 0;
}
