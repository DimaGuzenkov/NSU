using Lab21.History;
using Lab21.Student;

namespace Lab21.VisitCheckers;

public class ABChecker(Subject A, Subject B) : IVisitChecker
{
    private readonly Subject a = A;
    private readonly Subject b = B;

    public bool IsChecking(DaySnapshot prevQ)
    {
        return prevQ[a] ^ prevQ[b];
    }

    public override string ToString() => $"(A {a}, B {b})";
}
