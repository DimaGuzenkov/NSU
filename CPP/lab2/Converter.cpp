#include "Converter.h"
#include "Exception.h"
#include <fstream>


class Mute : public Converter {
public:
    Mute(int l) : Converter("mut", l) {}
    Mute(int b, int e, int l) : Converter("mut", l), beg(b), end(e) {}

    std::istream& operator<<(std::istream& in) override;
    void convert(Data& files, unsigned int border) override;
    
    virtual std::unique_ptr<Converter> cut(std::unique_ptr<Converter>& c) override;

    virtual Time get_beg() const noexcept override { return beg; }
    virtual Time get_end() const noexcept override { return end; }
private:
    Time beg;
    Time end;
};


class Mix : public Converter {
public:
    Mix(int l) : Converter("mix", l) {}
    Mix(int ob, int oe, int i, int ib, int ie, int l) : Converter("mix", l), out_beg(ob), out_end(oe), id(i), in_beg(ib), in_end(ie) {}

    std::istream& operator<<(std::istream& in) override;
    void convert(Data& files, unsigned int border) override;
    virtual std::unique_ptr<Converter> cut(std::unique_ptr<Converter>& c) override;
    virtual int get_id() const noexcept override { return id; }

    virtual Time get_beg() const noexcept override { return out_beg; }
    virtual Time get_end() const noexcept override { return out_end; }
private:
    Time out_beg;
    Time out_end;
    int id;
    Time in_beg;
    Time in_end;
};


class Insert : public Converter {
public:
    Insert(int l) : Converter("ist", l, true) {}
    Insert(int p, int i, int b, int e, int l) : Converter("ist", l, true), pos(p), beg(b), end(e), id(i) {}

    std::istream& operator<<(std::istream& in) override;
    void convert(Data& files, unsigned int border) override;
    virtual std::unique_ptr<Converter> cut(std::unique_ptr<Converter>& c) override;
    virtual int get_id() const noexcept override { return id; }


    virtual Time get_beg() const noexcept override { return pos; }
    virtual Time get_end() const noexcept override { return pos + end - beg; }
private:
    Time pos;
    Time beg;
    Time end;
    int id;
};


std::unique_ptr<Converter> create_cmd(const std::string& cmd_name, int line);
void read_cmd(std::ifstream& in, std::vector<std::unique_ptr<Converter>>& cmds, size_t size);
void apply(std::vector<std::unique_ptr<Converter>>& cmds, Data& files);



std::istream& operator>>(std::istream& in, std::unique_ptr<Converter>& cmd) { return *cmd << in; }


std::istream& operator>>(std::istream& in, Converter::Time& time) {
    float temp;
    in >> temp;
    time.semp = (samples_per_second / 100) * static_cast<int>(temp * 100);
    return in;
}


std::istream& Mute::operator<<(std::istream& in) {
    in >> beg >> end;
    if (in.fail() || beg > end) {
        throw CommandException(inval_args, name, line);
    }
    return in;
}


std::unique_ptr<Converter> Mute::cut(std::unique_ptr<Converter>& c) {
    Time a = c->get_beg();
    Time b = c->get_end();
    if (a >= end) {
        return nullptr;
    }
    if (a > beg) {
        std::unique_ptr<Mute> temp = std::make_unique<Mute>(b, end + b - a, line);
        end = a;
        return temp;
    }
    beg += b - a;
    end += b - a;
    return nullptr;
}


void Mute::convert(Data& data, unsigned int border) {
    border = min(border, end);
    while (beg < border) {
        (*data.get_out())[beg++] = 0;
    }
}


std::istream& Mix::operator<<(std::istream& in) {
    in >> out_beg >> out_end >> id >> in_beg >> in_end;
    if (in.fail()) {
        throw CommandException(inval_args, name, line);
    }
    if (id < 1) {
        throw CommandException(inval_id, name, line);
    }
    if (in_beg > in_end || out_beg > out_end) {
        throw CommandException(inval_args, name, line);
    }
    return in;
}


std::unique_ptr<Converter> Mix::cut(std::unique_ptr<Converter>& c) {
    Time a = c->get_beg();
    Time b = c->get_end();
    if (a >= out_end) {
        return nullptr;
    }
    if (a > out_beg) {
        std::unique_ptr<Mix> temp = std::make_unique<Mix>(b, out_end + b - a, id, in_end, in_beg + a - out_beg, line);
        out_end = a;
        in_end = in_beg + a - out_beg;
        return temp;
    }
    out_beg += b - a;
    out_end += b - a;
    return nullptr;
}


void Mix::convert(Data& data, unsigned int border) {
    border = min(border, out_end);
    for (; out_beg < border; ++out_beg) {
        (*data.get_out())[out_beg] = (*data.get_out())[out_beg] / 2 + (*data[id])[in_beg++] / 2;
    }
}


std::istream& Insert::operator<<(std::istream& in) {
    in >> pos >> id >> beg >> end;
    if (in.fail() || beg > end) {
        throw CommandException(inval_args, name, line);
    }
    if (id < 1) {
        throw CommandException(inval_id, name, line);
    }
    return in;
}


std::unique_ptr<Converter> Insert::cut(std::unique_ptr<Converter>& c) {
    Time a = c->get_beg();
    Time b = c->get_end();
    if (a >= get_end()) {
        return nullptr;
    }
    if (a > pos) {
        std::unique_ptr<Insert> temp = std::make_unique<Insert>(b, id, beg + a - pos, end, line);
        end = beg + a - pos;
        return temp;
    }
    pos += b - a;
    return nullptr;
}


void Insert::convert(Data& data, unsigned int border) {
    border = min(border, get_end());
    while (pos < border) {
        (*data.get_out())[pos++] = (*data[id])[beg++];
    }
}


void cut_cmds(std::vector<std::unique_ptr<Converter>>& cmds, std::unique_ptr<Converter>& cmd) {
    for (int i = 0; i < cmds.size(); ++i) {
        auto temp = cmds[i]->cut(cmd);
        if (temp) {
            cmds.insert(cmds.begin() + i++, std::move(temp));
        }
    }
}


void read_cmd(std::ifstream& in, std::vector<std::unique_ptr<Converter>>& cmds, size_t size) {
    std::string cmd_name;
    for (int line = 1; in >> cmd_name; ++line) {
        auto cmd = create_cmd(cmd_name, line);
        in >> cmd;
        if (cmd->get_id() >= size) {
            throw CommandException(inval_id, cmd->name, cmd->line);
        }
        if (cmd->change_size) {
            cut_cmds(cmds, cmd);
        }
        cmds.push_back(std::move(cmd));
    }
}


void apply(std::vector<std::unique_ptr<Converter>>& cmds, Data& data) {
    unsigned int size = (*data.get_out()).get_size();
    for (unsigned int part = size; ; part += size) {
        for (auto it = cmds.begin(); it != cmds.end();) {
            if (part > (*it)->get_beg()) {
                (*it)->convert(data, part);
            }
            if ((*it)->get_end() <= part) {
                if (it == cmds.begin()) return;
                it = cmds.erase(it);
            } else {
                ++it;
            }
        }
    }
}


void convert(const std::string& file_name, Data& data) {
    std::ifstream in(file_name);
    if (!in.is_open()) {
        throw FileException(open, file_name);
    }
    std::vector<std::unique_ptr<Converter>> cmds;
    cmds.push_back(std::make_unique<Insert>(0, 0, 0, data[0]->get_count(), 0));
    read_cmd(in, cmds, data.size());
    apply(cmds, data);
}


std::unique_ptr<Converter> create_cmd(const std::string& cmd_name, int line) {
    if (cmd_name == "mut") {
        return std::make_unique<Mute>(line);
    }
    if (cmd_name == "mix") {
        return std::make_unique<Mix>(line);
    }
    if (cmd_name == "ist") {
        return std::make_unique<Insert>(line);
    }
    throw CommandException(unknown_cmd, cmd_name, line);
}
