#include "FlatMap.h"
#include <iostream>
#include <string>

void add_students(FlatMap<std::string, std::string>& group) {
    int n;
    std::cin >> n;
    std::string surname;
    for (int i = 0; i < n; ++i) {
        std::cin >> surname >> group[surname];
    }
}

void print_group(FlatMap<std::string, std::string>& group) {
    for (auto it = group.begin(); it != group.end(); ++it) {
        std::cout << it->first << " " << it->second << std::endl;
    }
}

void deduct_students(FlatMap<std::string, std::string>& group) {
    int n;
    std::cin >> n;
    if (n > group.size()) {
        std::cout << "This group has only " << group.size() << " students\n";
        return ;
    }
    std::string name, surname;
    for (int i = 0; i < n; ++i) {
        std::cin >> surname >> name;
        if (!group.contains(surname) || group[surname] != name) {
            std::cout << "Group has no student " << surname << " " << name << std::endl;
            continue;
        }
        group.erase(surname);
    }
}

void get_help() {
    
}

int main() {
    FlatMap<std::string, std::string> group;
    char command = 0;
    while (command != 'e') {
        std::cout << ">>>> ";
        std::cin >> command;
        switch (command) {
        case 'h':
            get_help();
            break;
        case 'a':
            add_students(group);
            break;
        case 'p':
            print_group(group);
            break;
        case 'd':
            deduct_students(group);
            break;
        case 'c':
            group.clear();
            break;
        case 'e':
            break;
        default:
            std::cout << "Invalid command name\n";
            break;
        }
    }
    return 0;
}