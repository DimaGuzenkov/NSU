#include "Bufffer.h"


Data::Data(size_t size, size_t count) : in(count) {
    for (auto& v : in) {
        v = std::make_unique<Buffer>(size);
    }
    out = std::make_unique<Buffer>(size);
}
