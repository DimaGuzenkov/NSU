#include <stdio.h>

struct point_position {
    float x;
    float y;
};

float distance_to_origin(struct point_position point) {
    return point.x * point.x + point.y * point.y;
}

int main() {
    struct point_position point = {0, 0};
    printf("Set point's position: ");
    scanf("%f %f", &point.x, &point.y);
    float distance = distance_to_origin(point);
    printf("Distance from point to origin: %f", distance);
}