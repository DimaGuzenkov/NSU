namespace Lab2.VisitCheckers;

public class CheckerCreator
{
    private const int SubjectCount = 6;
    private readonly Random _rnd = new();

    public IVisitChecker Generate()
    {
        int rule = _rnd.Next(3);
        switch (rule)
        {
            case 0:
                return new RandomChecker(_rnd.Next(100));
            case 1:
            {
                int a = _rnd.Next(SubjectCount);
                return new AChecker(a);
            }
            default:
            {
                int a = _rnd.Next(SubjectCount);
                int b;
                do { b = _rnd.Next(SubjectCount); } while (b == a);
                return new ABChecker(a, b);
            }
        }
    }
}
