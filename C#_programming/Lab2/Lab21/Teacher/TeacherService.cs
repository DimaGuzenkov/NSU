using Lab21.VisitCheckers;
using Lab21.Teacher;

namespace Lab21;

public class TeacherService(
    Subject subject,
    IVisitChecker checker,
    IHistory history
) : ITeacher
{
    private readonly Subject subject = subject;

    private readonly IVisitChecker checker = checker;
    private readonly IHistory history = history;
    public int NotAsked { get; private set; } = 0;

    public bool WasAsked(int day, bool attended)
    {
        var ask = checker.IsChecking(history.GetDay(day - 1));
        if (!ask) NotAsked++;
        history.Record(day, subject, attended, ask);
        return ask;
    }

    public override string ToString() => checker.ToString();
}
