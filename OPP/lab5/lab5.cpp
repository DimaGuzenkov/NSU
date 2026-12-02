#include <pthread.h>
#include <stdbool.h>
#include <stdlib.h>
#include <stdio.h>
#include <math.h>
#include <mpi.h>
#include <vector>

#define BUFFER_SIZE (30)
#define ITERATION (50)
#define CRITICAL_TASKS (5)

#define MPI_TAG_REQUEST (0)
#define MPI_TAG_ANSWER (1)
#define MPI_TAG_DATA (2)

#define TASK_REQUEST (1)
#define NO_TASKS (2)
#define HAVE_TASKS (3)
#define END_WORK_REQUEST (4)

pthread_mutex_t mutex;
pthread_cond_t change_tasks;
pthread_cond_t few_tasks;
pthread_cond_t search_tasks;
bool have_tasks;
std::vector<long> tasks;

long get_count_tasks() {
    long sum = 0;
    for (size_t i = 0; i < tasks.size(); ++i) {
        sum += tasks[i];
    }
    return sum;
}

void* controller (void* args) {
    pthread_mutex_lock(&mutex);
    while (true) {
        pthread_cond_wait(&change_tasks, &mutex);
        long sum_tasks = get_count_tasks();
        if (sum_tasks == -1) {
            break;
        }
        else if (sum_tasks <= CRITICAL_TASKS) {
            pthread_cond_signal(&few_tasks);
        }
    }
    pthread_mutex_unlock(&mutex);
}

void* loader (void* args) {
    int rank = ((int*)args)[0];
    int size = ((int*)args)[1];
    pthread_mutex_lock(&mutex);
    while (true) {
        pthread_cond_wait(&few_tasks, &mutex);
        if (tasks.data[0] == -1) {
            break;
        }
        if (!have_tasks) {
            continue;
        }
        pthread_mutex_unlock(&mutex);
        for (int i = 1; i < size; ++i) {
            int proc = (rank + i) % size;
            int request = TASK_REQUEST;
            MPI_Send(&request, 1, MPI_INT, proc, MPI_TAG_REQUEST, MPI_COMM_WORLD);
            int answer;
            MPI_Recv(&answer, 1, MPI_INT, proc, MPI_TAG_ANSWER, MPI_COMM_WORLD, MPI_STATUS_IGNORE);
            if (answer == HAVE_TASKS) {
                long new_task;
                MPI_Recv(&new_task, 1, MPI_LONG, proc, MPI_TAG_DATA, MPI_COMM_WORLD, MPI_STATUS_IGNORE);
                pthread_mutex_lock(&mutex);
                tasks.push_back(new_task);
                pthread_cond_signal(&change_tasks);
                pthread_cond_signal(&search_tasks);
                break;
            } else if (i == size - 1) {
                pthread_mutex_lock(&mutex);
                have_tasks = false;
                pthread_cond_signal(&search_tasks);
            }
        }
    }
    pthread_mutex_unlock(&mutex);
    return NULL;
}

long get_task() {
    if (tasks.empty()) {
        return -1;
    }
    long task = tasks.back();
    tasks.pop_back();
    pthread_cond_signal(&change_tasks);
    return task;
}

void* unloader (void* args) {
    MPI_Status status;
    while (true) {
        int request;
        MPI_Recv(&request, 1, MPI_INT, MPI_ANY_SOURCE, MPI_TAG_REQUEST, MPI_COMM_WORLD, &status);
        if (request == END_WORK_REQUEST) {
            break;
        }
        pthread_mutex_lock(&mutex);
        long count_tasks = get_count_tasks();
        if (count_tasks > CRITICAL_TASKS) {
            long last_task = get_task();
            pthread_mutex_unlock(&mutex);
            int send_msg = HAVE_TASKS;
            MPI_Send(&send_msg, 1, MPI_INT, status.MPI_SOURCE, MPI_TAG_ANSWER, MPI_COMM_WORLD);
            MPI_Send(&last_task, 1, MPI_LONG, status.MPI_SOURCE, MPI_TAG_DATA, MPI_COMM_WORLD);
        } else if (tasks.data[0] == -1) {
            pthread_mutex_unlock(&mutex);
            break;
        } else {
            pthread_mutex_unlock(&mutex);
            int send_msg = NO_TASKS;
            MPI_Send(&send_msg, 1, MPI_INT, status.MPI_SOURCE, MPI_TAG_ANSWER, MPI_COMM_WORLD);
        }
    }
    return NULL;
}

long double work(long task) {
    long double result = 0;
    for (long i = 1; i < task * 1e5; ++i) {
        result += sqrt(i);
    }
    return result;
}

void init_iteration(int rank, int size, int iter_count) {
    have_tasks = true;
    for (int i = 0; i < BUFFER_SIZE; ++i) {
        tasks[i] = abs(rank + 1 - (iter_count % size)) * 10;
    }
    tasks.resize(BUFFER_SIZE);
}

void end_work(int rank) {
    have_tasks = false;
    tasks[0] = -1;
    tasks.resize(1);
    pthread_cond_signal(&change_tasks);
    pthread_cond_signal(&few_tasks);
    int end_work_request = END_WORK_REQUEST;
    MPI_Send(&end_work_request, 1, MPI_INT, rank, MPI_TAG_REQUEST, MPI_COMM_WORLD);
}

bool try_search_task(void) {
    if (!have_tasks) {
        return false;
    } else {
        pthread_cond_wait(&search_tasks, &mutex);
    }
    return have_tasks;
}

int init_all() {
    if (pthread_mutex_init(&mutex, NULL) != 0) {
        perror("Error init mutex");
        return 1;
    }
    if (pthread_cond_init(&change_tasks, NULL) != 0 ||
        pthread_cond_init(&few_tasks, NULL) != 0 ||
        pthread_cond_init(&search_tasks, NULL) != 0) {
        perror("Error init condition");
        return 1;
    }
    have_tasks = true;
    tasks = std::vector<long>(BUFFER_SIZE);
    pthread_attr_t attrs;
    if (pthread_attr_init(&attrs) != 0) {
        perror("Cannot initialize attributes");
        return 1;
    }
    if (pthread_attr_setdetachstate(&attrs, PTHREAD_CREATE_JOINABLE) != 0) {
        perror("Error in setting attributes");
        return 1;
    }
}

void destroy_all() {
    pthread_mutex_destroy(&mutex);
    pthread_cond_destroy(&few_tasks);
    pthread_cond_destroy(&search_tasks);
    pthread_cond_destroy(&change_tasks);
}

long double main_loop() {
    long double result = 0.;
    for (int it = 0; it < ITERATION; ++it) {
        pthread_mutex_lock(&mutex);
        init_iteration(info[0], info[1], it);
        long cur_task = get_task();
        pthread_mutex_unlock(&mutex);
        while (cur_task != -1) {
            result += work(cur_task);
            pthread_mutex_lock(&mutex);
            cur_task = get_task();
            if (cur_task == -1) {
                if (!try_search_task()) {
                    pthread_mutex_unlock(&mutex);
                    break;
                } else {
                    cur_task = get_task();
                }
            }
            pthread_mutex_unlock(&mutex);
        }
        MPI_Barrier(MPI_COMM_WORLD);
    }
    return result;
}

int main(int argc, char **argv) {
    int provided;
    MPI_Init_thread(&argc, &argv, MPI_THREAD_MULTIPLE, &provided);
    if (provided != MPI_THREAD_MULTIPLE) {
        puts("Invalid implementation MPI\n");
        return 1;
    }
    int info[2];
    MPI_Comm_rank(MPI_COMM_WORLD, info);
    MPI_Comm_size(MPI_COMM_WORLD, info + 1);
    int ret = 0;
    
    if (init_all()) {
        ret = 1;
        goto: exit;
    }

    pthread_t task_controller, task_loader, task_unloader;
    if (pthread_create(&task_controller, NULL, controller, info) != 0 ||
        pthread_create(&task_loader, NULL, loader, info) != 0 ||
        pthread_create(&task_unloader, NULL, unloader, info) != 0) {
        perror("Cannot create threads");
        ret = 1;
        goto exit;
    }

    double start = MPI_Wtime();
    long double result = main_loop();
    double finish = MPI_Wtime();

    long double red_res;
    MPI_Allreduce(&red_res, &result, 1, MPI_LONG_DOUBLE, MPI_SUM, MPI_COMM_WORLD);
    if (info[0] == 0) {
        printf("time: %f\n", finish - start);
        printf("result: %Le\n", red_res);
    }

    pthread_mutex_lock(&mutex);
    end_work(info[0]);
    pthread_mutex_unlock(&mutex);

    if (pthread_join(task_loader, NULL) != 0) {
        perror("Cannot join threads");
        ret = 1;
    }
    if (pthread_join(task_controller, NULL) != 0) {
        perror("Cannot join threads");
        ret = 1;
    }
    if (pthread_join(task_unloader, NULL) != 0) {
        perror("Cannot cancel thread");
        ret = 1;
    }
    exit:
    destroy_all()
    MPI_Finalize();
    return ret;
}
