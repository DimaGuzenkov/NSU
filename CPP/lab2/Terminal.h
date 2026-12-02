#include <vector>
#include <string>


struct FilesNames {
    std::string output_file_name = "out.wav";
    std::string input_file_name;
    std::string cmd_file_name;
    std::vector<std::string> files;

    FilesNames(int argc, char *argv[]);
};


void help() noexcept;
void usage() noexcept;
