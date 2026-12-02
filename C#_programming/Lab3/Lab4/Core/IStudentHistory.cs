using Lab4.Student;
using Lab4.History;

namespace Lab4.Core;

public interface IStudentHistory : IReadOnlyStudentHistory
{
    void Record(int day, Subject subject, bool attended, bool asked);
    void Record(List<DaySnapshot> days);
    int CurrentDay { get; }
}
