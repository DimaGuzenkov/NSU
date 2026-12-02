namespace Lab1.VisitCheckers;

public class AChecker(int A) : IVisitChecker
{
    private readonly int a = A;

    public bool IsChecking(bool[] prevQ)
    {
        return prevQ[a];
    }

    public override string ToString() => $"(A {a})";
}
