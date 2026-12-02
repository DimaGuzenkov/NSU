using Lab21.Student;
namespace Lab21.VisitCheckers;

public class CheckerCreator(Random rnd)
{
    private const int SubjectCount = 6;
    private readonly Random _rnd = rnd;
    private readonly Subject[] subjects = Enum.GetValues<Subject>();

    public IVisitChecker Generate()
    {
        int rule = _rnd.Next(3);
        return rule switch
        {
            0 => new RandomChecker(CreateRandom()),
            1 => CreateAChecker(),
            _ => CreateABChecker(),
        };

    }

    private Random CreateRandom() => new(_rnd.Next());
    private AChecker CreateAChecker() => new(subjects[_rnd.Next(SubjectCount)]);
    private ABChecker CreateABChecker()
    {
        Subject a = subjects[_rnd.Next(SubjectCount)];
        Subject b;
        do { b = subjects[_rnd.Next(SubjectCount)]; } while (b == a);
        return new ABChecker(a, b);
    }
}
