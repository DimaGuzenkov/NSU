#include "WAV.h"
#include "Exception.h"
#include <fstream>


struct Chunk {
    char chunk[4] = {0,0,0,0};
    inline bool operator==(const char* name) const;
    bool operator!=(const char* name) const { return !(*this == name); }
    operator char*() { return chunk; }
};


bool Chunk::operator==(const char* name) const {
    return (chunk[0] == name[0]) && (chunk[1] == name[1]) && (chunk[2] == name[2]) && (chunk[3] == name[3]);
}


struct Header {
    int16_t audio_format = 0;
    int16_t num_channels = 0;
    int32_t sample_rate = 0;
    int32_t byte_rate = 0;
    int16_t block_align = 0;
    int16_t bits_per_sample = 0;
};


class WAVFile {
public:
    virtual ~WAVFile() = default;
    virtual int16_t& get(std::vector<int16_t>& buffer, size_t i) = 0;
    uint32_t get_size() const noexcept { return size; }
    const uint32_t get_count() const { return count / sizeof(int16_t); }
    virtual void pred_destr(std::vector<int16_t>& buffer) = 0;
protected:
    uint32_t size;
    uint32_t count = 0;
};


class InputFile : public WAVFile {
public:
    struct Chunk_head{
        Chunk id;
        uint32_t count;
    };
    InputFile(const std::string& name);

    void read_s(char* buf, size_t buf_size);
    void seek(unsigned int pos)  { file.seekg(pos); }

    virtual int16_t& get(std::vector<int16_t>& buffer, size_t i) override;
    virtual void pred_destr(std::vector<int16_t>& buffer) override {}

    std::streampos get_data_ptr() const noexcept { return data_ptr; }
private:
    std::streampos data_ptr;
    std::streampos lread_ptr;
    std::ifstream file;
    std::string file_name;
};


class OutputFile : public WAVFile {
public:
    OutputFile(const std::string& output_file_name, std::unique_ptr<InputFile>& in);
    ~OutputFile();

    virtual int16_t& get(std::vector<int16_t>& buffer, size_t i) override;
    virtual void pred_destr(std::vector<int16_t>& buffer) override;
    
    void write_s(char* buf, size_t buf_size);
private:
    std::streampos data_ptr;
    std::ofstream file;
    std::string file_name;
    std::streampos lread_ptr;
};


class FileBuffer : public Buffer {
public:
    FileBuffer(std::unique_ptr<WAVFile> f) : file(std::move(f)), Buffer(f->get_size()) {}
    ~FileBuffer() { file->pred_destr(buf); }
    virtual int16_t& operator[](size_t i) { return file->get(buf, i); }
    uint32_t get_count() const noexcept override { return file->get_count(); }
private:
    std::unique_ptr<WAVFile> file;
};


InputFile::InputFile(const std::string& name) {
    file.open(name, std::ios::binary);
    if (!file.is_open()) {
        throw FileException(open, name);
    }
    Chunk_head chunk;
    Header header;
    file_name = name;
    read_s(reinterpret_cast<char*>(&chunk), sizeof(chunk));
    if (chunk.id != "RIFF") {
        throw FileException(missed_riff, name);
    }
    read_s(reinterpret_cast<char*>(&chunk), sizeof(chunk.id));
    if (chunk.id != "WAVE") {
        throw FileException(missed_wave, name);
    }
    read_s(reinterpret_cast<char*>(&chunk), sizeof(chunk));
    while (chunk.id != "data") {
        if (chunk.id == "fmt ") {
            read_s(reinterpret_cast<char*>(&header), sizeof(header));
            if (header.sample_rate != sample_rate || header.bits_per_sample != bits_per_sample) {
                throw FileException(inval_rate, name);
            }
        } else {
            file.seekg(chunk.count, std::ios::cur);
        }
        read_s(reinterpret_cast<char*>(&chunk), sizeof(chunk));
    }
    count = chunk.count;
    size = sample_rate;
    data_ptr = file.tellg();
    lread_ptr = data_ptr;
}


int16_t& InputFile::get(std::vector<int16_t>& buffer, size_t i) {
    int pos = (i - i % size) * 2;
    if (pos + size * 2 != lread_ptr - data_ptr) {
        unsigned int buf_size = std::min(count - pos, 2 * size);
        file.seekg(pos + data_ptr, std::ios::beg);
        read_s(reinterpret_cast<char*>(buffer.data()), buf_size);
        lread_ptr += size * sizeof(int16_t);
    }
    return buffer[i % size];
}


int16_t& OutputFile::get(std::vector<int16_t>& buffer, size_t i) {
    int pos = (i - i % size) * 2;
    count = i * 2 > count ? i * 2 : count;
    if (pos != lread_ptr - data_ptr) {
        file.seekp(lread_ptr, std::ios::beg);
        write_s(reinterpret_cast<char*>(buffer.data()), size * sizeof(int16_t));
        lread_ptr += size * sizeof(int16_t);
    }
    return buffer[i % size];
}


void OutputFile::pred_destr(std::vector<int16_t>& buffer) {
    file.seekp(lread_ptr, std::ios::beg);
    write_s(reinterpret_cast<char*>(buffer.data()), count - lread_ptr + data_ptr);
}


OutputFile::~OutputFile() {
    data_ptr -= sizeof(int32_t);
    file.seekp(data_ptr, std::ios::beg);
    write_s(reinterpret_cast<char*>(&count), sizeof(int32_t));
    count += static_cast<int>(data_ptr) - sizeof(Chunk);
    file.seekp(sizeof(Chunk), std::ios::beg);
    write_s(reinterpret_cast<char*>(&count), sizeof(int32_t));
}


OutputFile::OutputFile(const std::string& name, std::unique_ptr<InputFile>& in) {
    file.open(name, std::ios::binary);
    if (!file.is_open()) {
        throw FileException(open, name);
    }
    std::string buf(in->get_data_ptr(), '\0');
    in->seek(0);
    in->read_s(buf.data(), in->get_data_ptr());
    write_s(buf.data(), in->get_data_ptr());
    data_ptr = in->get_data_ptr();
    lread_ptr = data_ptr;
    size = sample_rate;
    file_name = name;
}


void OutputFile::write_s(char* buf, size_t buf_size) {
    file.write(buf, buf_size);
    if (!file) {
        throw FileException(write, file_name);
    }
}


void InputFile::read_s(char* buf, size_t buf_size) {
    file.read(buf, buf_size);
    if (!file) {
        throw FileException(read, file_name);
    }
}


FileData::FileData(const std::string& out_name, const std::string& in_name, std::vector<std::string>& names) {
    std::unique_ptr<InputFile> temp = std::make_unique<InputFile>(in_name);
    out = std::make_unique<FileBuffer>(std::make_unique<OutputFile>(out_name, temp));
    in.push_back(std::make_unique<FileBuffer>(std::move(temp)));
    for (auto& name : names) {
        in.push_back(std::make_unique<FileBuffer>(std::make_unique<InputFile>(name)));
    }
}
