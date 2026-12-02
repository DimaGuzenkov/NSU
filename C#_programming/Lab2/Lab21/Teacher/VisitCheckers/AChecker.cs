using Lab21.History;
using Lab21.Student;

namespace Lab21.VisitCheckers;

public class AChecker(Subject A) : IVisitChecker
{
    private readonly Subject a = A;

    public bool IsChecking(DaySnapshot prevQ)
    {
        return prevQ[a];
    }

    public override string ToString() => $"(A {a})";
}
