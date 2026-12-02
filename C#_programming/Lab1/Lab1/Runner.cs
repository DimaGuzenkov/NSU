namespace Lab1;

public sealed class SemesterResult
{
    public int Utility { get; init; }
    public bool Expelled { get; init; }
    public int DaysSurvived { get; init; }
    public int Skips { get; init; }
    public int Asked { get; init; }
}

public class Runner(Teacher[] teachers, IExpelled expelled)
{
    private readonly Teacher[] _teachers = teachers;
    private readonly IExpelled expelled = expelled;
    private const int SubjectCount = 6;
    private const int TotalDays = 100;

    public SemesterResult Run(ISkipStrategy strategy)
    {
        var history = new StudentHistory();

        int utility = 0;
        int skips = 0;
        int askedTotal = 0;

        for (int day = 1; day <= TotalDays; day++)
        {
            utility++;

            bool[] decisions = strategy.DecideDay(day, history);
            bool?[] bools = new bool?[6];

            for (int i = 0; i < SubjectCount; i++)
            {
                bool? asked = _teachers[i].WasAscked(day, decisions[i]);
                history.Record(day, i, asked);
                bools[i] = asked;
                if (asked is true) askedTotal++;

                bool attended = decisions[i];

                if (!attended)
                {
                    utility++;
                    skips++;
                }
            }
            if (expelled.Expelled)
            {
                return new SemesterResult
                    {
                        Utility = 0,
                        Expelled = true,
                        DaysSurvived = day,
                        Skips = skips,
                        Asked = askedTotal
                    };
            }
        }

        return new SemesterResult
        {
            Utility = utility,
            Expelled = false,
            DaysSurvived = TotalDays,
            Skips = skips,
            Asked = askedTotal
        };
    }
}
