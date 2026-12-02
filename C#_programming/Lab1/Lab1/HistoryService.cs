using System.Collections;

namespace Lab1;

public interface IExpelled
{
    public bool Expelled { get; }
}

public class HistoryService : IHistory, IExpelled
{
    private readonly List<bool[]> attended = [new bool[6]];
    private readonly List<bool[]> asked = [new bool[6]];
    public bool Expelled { get; private set; } = false;

    public bool[] GetAsked(int day)
    {
        if (day >= asked.Count)
        {
            throw new IndexOutOfRangeException($"Have no such day in hystory: {day}");
        }
        return asked[day];
    }

    public void Record(int day, Subject subject, bool attended, bool asked)
    {
        if (day > this.attended.Count)
        {
            throw new IndexOutOfRangeException($"Have no such day in hystory: {day}");
        }
        else if (day == this.attended.Count)
        {
            this.attended.Add(new bool[6]);
            this.asked.Add(new bool[6]);
        }

        this.attended[day][(int)subject] = attended;
        this.asked[day][(int)subject] = asked;
        if (!attended && asked) Expelled = true;
    }
}
