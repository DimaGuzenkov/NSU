#include "Bufffer.h"
#include <string>


const int sample_rate = 44100;
const int bits_per_sample = 16;


class FileData : public Data {
public:
    FileData(const std::string& out_name, const std::string& in_name, std::vector<std::string>& names);
};
