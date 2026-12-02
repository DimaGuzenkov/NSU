#include "Converter.h"
#include "Exception.h"
#include "Terminal.h"
#include "WAV.h"
#include <iostream>


int main(int argc, char *argv[]) {
    if (argc == 1) {
        usage();
        return 0;
    }
    if (argc == 2 && argv[1][0] == '-' && argv[1][1] == 'h') {
        help();
        return 0;
    }
    try {
        FilesNames args(argc, argv);
        FileData data(args.output_file_name, args.input_file_name, args.files);
        convert(args.cmd_file_name, data);
    }
    catch (std::exception& ex) {
        std::cerr << ex.what();
        return errno;
    }
    return 0;
}
