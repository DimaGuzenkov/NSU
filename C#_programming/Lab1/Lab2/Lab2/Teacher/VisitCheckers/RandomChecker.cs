namespace Lab2.VisitCheckers;

public class RandomChecker(int seed) : IVisitChecker
{
    private readonly Random _rnd = new(seed);

    public bool IsChecking(bool[] prevQ)
    {
        return _rnd.Next(2) == 1;
    }

    public override string ToString() => "(Random)";
}
