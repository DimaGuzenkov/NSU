// #include <iostream>
// #include <omp.h>
// #include <vector>


// int main() {
//     std::vector<int> v(10);
//     int id = -1;
//     #pragma omp parallel num_threads(8), private(id)
//     {
//         id = omp_get_thread_num();
//         for (int i = 0; i < 10; i++) {
//             // std::cout << v[0] << " ";
//             // #pragma omp single
//             // {
//                 v[i] = id;
//             // }
            
//         }
//         // #pragma omp barrier
//         std::cout << id << " sjfg\n";
//         // #pragma omp barrier
//     }
//     for (int i = 0; i < 10; i++) {
//         std::cout << v[i] << " ";
//     }
// }

#include <omp.h>
#include <iostream>
using namespace std;
int main() {
    int num_threads = 10;
    omp_set_num_threads(num_threads);
    //директива OpenMP:
    //объявление параллельной области
    #pragma omp parallel
    {
        int size = omp_get_num_threads();
        int id = omp_get_thread_num();
        for(int i = 0; i < size; i++) {
            if(i == id) {
                cout << "Number of threads = " << size << "\n";
                cout << "Hello World from thread " << id << "\n";
                cout.flush();
            }
            #pragma omp barrier
        }
    }
    return 0;
}