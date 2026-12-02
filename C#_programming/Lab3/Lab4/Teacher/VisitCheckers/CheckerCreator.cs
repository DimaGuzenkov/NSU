using Lab4.Persistence.Entities;
using Lab4.Teacher.Random;
using Lab4.VisitCheckers;
namespace Lab4.VisitCheckers;

public class CheckerCreator(Random rnd)
{
    private const int SubjectCount = 6;
    private readonly Random _rnd = rnd;
    private static readonly Subject[] subjects = Enum.GetValues<Subject>();

    public TeacherConfigEntity CreateCheckerConfig()
    {
        var config = new TeacherConfigEntity
        {
            RuleKind = _rnd.Next(3)
        };

        switch (config.RuleKind)
        {
            case 0: config.Seed = (ulong)_rnd.Next(); break;
            case 1: config.A = _rnd.Next(SubjectCount); break;
            default:
                config.A = _rnd.Next(SubjectCount);
                do { config.B = _rnd.Next(SubjectCount); } while (config.B == config.A);
                break;
        }

        return config;
    }

    public static IVisitChecker CreateByConfig(TeacherConfigEntity conf) => conf.RuleKind switch
    {
        0 => new RandomChecker(new CounterRandom(conf.Seed)),
        1 => new AChecker(subjects[conf.A]),
        _ => new ABChecker(subjects[conf.A], subjects[conf.B])
    };
}
