#include "Terminal.h"
#include "Exception.h"
#include <iostream>


FilesNames::FilesNames(int argc, char *argv[]) {
    for (int i = 1; i < argc; ++i) {
        if (argv[i][0] == '-' && argv[i][1] == 'o') {
            if (i + 1 == argc) {
                throw OptionException(no_args, argv[i]);
            }
            output_file_name = argv[++i];
        } else if (argv[i][0] == '-' && argv[i][1] == '-') {
            for (++i; i < argc; ++i) {
                files.push_back(argv[i]);
            }
        } else if (input_file_name.empty()) {
            input_file_name = argv[i];
        } else if (cmd_file_name.empty()) {
            cmd_file_name = argv[i];
        } else {
            throw OptionException(unknown_op, argv[i]);
        }
    }
    if (input_file_name.empty() || cmd_file_name.empty()) {
        throw Exception(args_count);
    }
}


void usage() noexcept {
    std::cout << "Useage: sound_processor [options] input_file cmd_file [-- auxiliary_file...]\n";
}


void help() noexcept {
    usage();
    std::cout << 
"Options:\n\
    -h       \tDisplay this information.\n\
    -o <file>\tPlace the output into <file>.\n\
Converters:\n\
Time points is counted with accurate to hundredths of a second. The auxiliary file numbering starts from 1.\n\
    cut <beg> <end>                       Cuts out from <beg> second to <end> second.\n\
    ist <pos> <id> <beg> <end>           Insert from the auxiliary file with <id> number from <beg> second to <end> second in <pos> second.\n\
    mix <beg1> <end1> <id> <beg2> <end2> Mix part of input_file from <beg1> second to <end1> second with part <id> numbered file from <beg2> to <end2>.\
Length of parts must be equeal.\n\
    mut <beg> <end>                       Mute from <beg> second to <end> second.\n";
}
