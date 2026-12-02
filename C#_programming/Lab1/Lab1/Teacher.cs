using Lab1.VisitCheckers;

namespace Lab1;

public class Teacher(Subject subject, IVisitChecker checker, IHistory hystory)
{
    private readonly Subject subject = subject;

    private readonly IVisitChecker checker = checker;
    private readonly IHistory hystory = hystory;

    public bool? WasAscked(int day, bool attended)
    {
        var ask = checker.IsChecking(hystory.GetAsked(day - 1));
        hystory.Record(day, subject, attended, ask);
        return attended ? ask : null;
    }

    public override string ToString() => checker.ToString();
}
