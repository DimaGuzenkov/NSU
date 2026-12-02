using Lab2.VisitCheckers;

namespace Lab2;

public class TeacherService(Subject subject, IVisitChecker checker, IHistory hystory)
{
    private readonly Subject subject = subject;

    private readonly IVisitChecker checker = checker;
    private readonly IHistory hystory = hystory;
    public int NotAsked { get; private set; } = 0;

    public bool? WasAscked(int day, bool attended)
    {
        var ask = checker.IsChecking(hystory.GetAsked(day - 1));
        if (!ask) NotAsked++;
        hystory.Record(day, subject, attended, ask);
        return attended ? ask : null;
    }

    public override string ToString() => checker.ToString();
}
