using Lab21.History;

namespace Lab21.VisitCheckers;

public class RandomChecker(Random rnd) : IVisitChecker
{
    private readonly Random _rnd = rnd;

    public bool IsChecking(DaySnapshot _)
    {
        return _rnd.Next(2) == 1;
    }

    public override string ToString() => "(Random)";
}
