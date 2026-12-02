using Lab21.History;

namespace Lab21.VisitCheckers;

public interface IVisitChecker
{
    bool IsChecking(DaySnapshot prevQ);
}
