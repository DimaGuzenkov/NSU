using Lab4.History;
using Lab4.Student;

namespace Lab4.VisitCheckers;

public class AChecker(Subject A) : IVisitChecker
{
    private readonly Subject a = A;

    public bool IsChecking(int _, DaySnapshot prevQ)
    {
        return prevQ[a];
    }

    public override string ToString() => $"(A {a})";
}
