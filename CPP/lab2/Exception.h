#include <exception>
#include <string>


enum finish_code {
    no_except,
    open,
    missed_riff,
    missed_wave,
    inval_rate,
    read,
    write,
    args_count,
    unknown_op,
    no_args,
    unknown_cmd,
    inval_args,
    inval_id,
};


class Exception : public std::exception {
public:
    Exception(finish_code err = no_except) { errno = err; message = comment(err); }
    Exception(Exception& other) = default;

    virtual ~Exception() = default;

    const char* comment(finish_code error) const noexcept;
    const char* what() const noexcept override { return message.c_str(); }
protected:
    std::string message;
};


class FileException : public Exception {
public:
    FileException(finish_code err, const std::string& name);
    FileException(FileException& other) { file_name = other.file_name; message = other.message; }
private:
    std::string file_name;
};


class OptionException : public Exception {
public:
    OptionException(finish_code err, const std::string& name);
    OptionException(OptionException& other) { option_name = other.option_name; message = other.message; }
private:
    std::string option_name;
};


class CommandException : public Exception {
public:
    CommandException(finish_code err, const std::string& name, int line);
    CommandException(CommandException& other) : line(other.line) { cmd_name = other.cmd_name; message = other.message; }
private:
    int line;
    std::string cmd_name;
};
