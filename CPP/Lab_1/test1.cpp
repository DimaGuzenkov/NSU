#include "FlatMap.h"
#include "gtest/gtest.h"
#include <string>
#include <utility>
#include <vector>

struct FlatMapTest : public testing::Test {
    FlatMap<std::string, std::string>* map;

    void SetUp() { map = new FlatMap<std::string, std::string>; }
    void TearDown() { delete map; }
};

TEST_F(FlatMapTest, add) {
    std::vector<std::pair<std::string, std::string>> m = {{"Ivan", "Borisovich"}, 
                    {"Stepan", "Petrovich"}, 
                    {"Odin", "Zevsovich"}, 
                    {"Vpole", "Nevoinov"}, 
                    {"Grek", "Rim"}, 
                    {"up", "down"}};
    for (auto it = m.begin(); it != m.end(); ++it) {
        (*map)[it->first] = it->second;
    }
    for (auto it = m.begin(); it != m.end(); ++it) {
        EXPECT_TRUE(map->contains(it->first));
    }
}

TEST_F(FlatMapTest, erase) {
    std::pair<std::string, std::string> p = {"Ivan", "Borisovich"};
    (*map)[p.first] = p.second;
    map->erase(p.first);
    EXPECT_FALSE(map->contains(p.first));
}

TEST_F(FlatMapTest, clear) {
    std::vector<std::pair<std::string, std::string>> m = {{"Ivan", "Borisovich"}, 
                    {"Stepan", "Petrovich"}, 
                    {"Odin", "Zevsovich"}, 
                    {"Vpole", "Nevoinov"}, 
                    {"Grek", "Rim"}, 
                    {"up", "down"}};
    for (auto it = m.begin(); it != m.end(); ++it) {
        (*map)[it->first] = it->second;
    }
    map->clear();
    for (auto it = m.begin(); it != m.end(); ++it) {
        EXPECT_FALSE(map->contains(it->first));
    }
    EXPECT_EQ(map->size(), 0);
}

int main(int argc, char **argv)
{
  ::testing::InitGoogleTest(&argc, argv);

  return RUN_ALL_TESTS();
}