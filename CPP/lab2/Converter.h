#include "Bufffer.h"
#include <string>

const int samples_per_second = 44100;


class Converter {
public:
    struct Time {
        Time(const unsigned int a = 0) noexcept { semp = a; };
        friend std::istream& operator>>(std::istream& in, Time& cmd);
        unsigned int semp;
        operator unsigned int() const noexcept { return semp; }
        Time& operator=(int t) noexcept { semp = t; return *this; }
        Time operator++() noexcept { return ++semp; }
        Time operator++(int) noexcept { return semp++; }
        Time operator+=(unsigned int a) noexcept { return semp += a; }
        Time operator-=(unsigned int a) noexcept { return semp -= a; }
    };

    const int line;
    const bool change_size;
    const std::string name;

    Converter(const std::string& name, int l, bool c = false) : name(name), change_size(c), line(l) {}
    virtual ~Converter() = default;
    
    virtual void convert(Data& files, unsigned int border) = 0;
    virtual std::unique_ptr<Converter> cut(std::unique_ptr<Converter>& c) = 0;
    virtual std::istream& operator<<(std::istream& in) = 0;

    virtual int get_id() const noexcept { return 0; };

    virtual Time get_beg() const noexcept = 0;
    virtual Time get_end() const noexcept = 0;

    static Time min(const Time& a, const Time& b) noexcept { return a < b ? a : b; }
private:
    
};


void convert(const std::string& file_name, Data& files);
