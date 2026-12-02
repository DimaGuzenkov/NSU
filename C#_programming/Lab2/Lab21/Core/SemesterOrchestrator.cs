using Lab21.Teacher;
using Lab21.Student;

namespace Lab21.Core;

public sealed class SemesterOrchestrator(
    IReadOnlyList<ITeacher> teachers,
    ISkipStrategy strategy,
    IStudentHistory studentHistory,
    SemesterState state)
{
    private readonly IReadOnlyList<ITeacher> _teachers = teachers;
    private readonly ISkipStrategy _strategy = strategy;
    private readonly IStudentHistory _studentHistory = studentHistory;
    private readonly SemesterState _state = state;
    private readonly Subject[] subjects = Enum.GetValues<Subject>();


    public bool RunDay()
    {
        if (_state.Finished) return false;
        _state.NextDay();

        int day = _state.Day;
        _state.AddPie();

        bool[] decisions = _strategy.DecideDay(day, _studentHistory);

        foreach (var subject in subjects)
        {
            ProcessSubject(day, subject, decisions[(int)subject]);
        }

        if (day >= SemesterState.TotalDays || _state.Expelled)
        {
            _state.MarkFinished();
            return false;
        }

        return true;
    }

    private void ProcessSubject(int day, Subject subject, bool attended)
    {
        bool asked = _teachers[(int)subject].WasAsked(day, attended);

        if (!asked) _state.AddNotAsked();

        _studentHistory.Record(day, subject, attended, asked);

        if (attended) return;

        if (asked) _state.Expel();
        _state.AddSkip();
    }

    public void ResetForNewSemester()
    {
        _state.Reset();
    }
}
