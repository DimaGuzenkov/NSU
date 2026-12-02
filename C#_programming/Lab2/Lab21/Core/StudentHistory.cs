using Lab21.History;

namespace Lab21.Core;

public class StudentHistory : IStudentHistory
{
    private readonly DaySnapshot[] attended = new DaySnapshot[101];
    private readonly DaySnapshot[] asked = new DaySnapshot[101];

    public bool Attended(int day, Subject subject)
    {
        return attended[day][subject];
    }

    public bool? WasAsked(int day, Subject subject)
    {
        return attended[day][subject] ? asked[day][subject] : null;
    }

    public void Record(int day, Subject subject, bool attended, bool asked)
    {
        this.attended[day] = this.attended[day].With(subject, attended);
        this.asked[day] = this.asked[day].With(subject, asked);
    }

    public void Restore()
    {
        
    }
}
