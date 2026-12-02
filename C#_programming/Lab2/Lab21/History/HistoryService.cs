using Lab21.History;

namespace Lab21;

public interface IExpelled
{
    public bool Expelled { get; }
}

public class HistoryService : IHistory, IExpelled
{
    // private readonly DaySnapshot[] attended = new DaySnapshot[101];
    private readonly DaySnapshot[] asked = new DaySnapshot[101];
    public bool Expelled { get; private set; } = false;

    public DaySnapshot GetDay(int day)
    {
        return asked[day];
    }

    public void Record(int day, Subject subject, bool attended, bool asked)
    {
        // this.attended[day, (int)subject] = attended;
        this.asked[day] = this.asked[day].With(subject, asked);
        if (!attended && asked) Expelled = true;
    }
}
