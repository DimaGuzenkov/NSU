#include "Exception.h"
#include <sstream>


const char* Exception::comment(finish_code error) const noexcept {
    switch (error) {
    case open:
        return "Failed to open the file.\n";
    case read:
        return "File reading error.\n";
    case write:
        return "File writeing error.\n";
    case args_count:
        return "Input file and command file are required.\n";
    case unknown_op:
        return "Unknown option.\n";
    case no_args:
        return "Option requires an argument.\n";
    case unknown_cmd:
        return "Unknown command.\n";
    case inval_args:
        return "Invalid set of arguments.\n";
    case inval_id:
        return "No auxiliary file with such id.\n";
    case missed_riff:
        return "File requires \"RIFF\" header.\n";
    case missed_wave:
        return "File requires \"WAVE\" header.\n";
    case inval_rate:
        return "File must have a sample rate equeal to 44100 and 16 bites per second.\n";
    }
    return "";
}


FileException::FileException(finish_code err, const std::string& name) { 
    file_name = name;
    std::stringstream ss;
    ss << "FileException \"" << file_name << "\": " << comment(err);
    message = ss.str();
}


OptionException::OptionException(finish_code err, const std::string& name) {
    option_name = name;
    std::stringstream ss;
    ss << "OptionException \"" << option_name << "\": " << comment(err);
    message = ss.str();
}


CommandException::CommandException(finish_code err, const std::string& name, int l = 0) {
    cmd_name = name;
    line = l;
    std::stringstream ss;
    ss << "CommandException \"" << cmd_name << "\" (line:" << line << "): " << comment(err);
    message = ss.str();
}
