namespace Lab2;

public class StudentHistory : IReadOnlyStudentHistory
{
    private readonly List<bool?[]> days = [new bool?[6]];

    public bool Attended(int day, Subject subject)
    {
        if (day >= days.Count)
        {
            throw new IndexOutOfRangeException($"Have no such day in hystory: {day}");
        }
        return days[day][(int)subject] ?? false;
    }

    public bool? WasAsked(int day, Subject subject)
    {
        if (day >= days.Count)
        {
            throw new IndexOutOfRangeException($"Have no such day in hystory: {day}");
        }
        return days[day][(int)subject];
    }

    public void Record(int day, int subject, bool? asked)
    {
        if (day > days.Count)
        {
            throw new IndexOutOfRangeException($"Have no such day in hystory: {day}");
        }
        else if (day == days.Count)
        {
            days.Add(new bool?[6]);
        }

        days[day][subject] = asked;
    }
}
