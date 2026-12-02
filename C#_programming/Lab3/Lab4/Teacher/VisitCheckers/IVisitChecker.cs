using Lab4.History;

namespace Lab4.VisitCheckers;

public interface IVisitChecker
{
    bool IsChecking(int day, DaySnapshot prevQ);
}
