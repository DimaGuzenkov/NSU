#include <vector>
#include <memory>
#include <cstdint>
#ifndef BUFFER_H
#define BUFFER_H


class Buffer {
public:
    Buffer(uint32_t size) : buf(size), size(size) {}
    virtual ~Buffer() = default;
    virtual int16_t& operator[](size_t i) { return buf[i]; }
    virtual uint32_t get_count() const noexcept { return size; }
    uint32_t get_size() const noexcept { return size; }
protected:
    std::vector<int16_t> buf;
    uint32_t size;
};


class Data {
public:
    Data() = default;
    Data(size_t size, size_t count);

    size_t size() const noexcept { return in.size(); }
    std::unique_ptr<Buffer>& get_out() { return out; }

    std::unique_ptr<Buffer>& operator[](int i) { return in[i]; }
protected:
    std::unique_ptr<Buffer> out;
    std::vector<std::unique_ptr<Buffer>> in;
};

#endif