namespace Lab2.VisitCheckers;

public class ABChecker(int A, int B) : IVisitChecker
{
    private readonly int a = A;
    private readonly int b = B;

    public bool IsChecking(bool[] prevQ)
    {
        return prevQ[a] ^ prevQ[b];
    }

    public override string ToString() => $"(A {a}, B {b})";
}
