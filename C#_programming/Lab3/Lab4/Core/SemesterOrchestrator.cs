using Lab4.History;
using Lab4.Persistence.Entities;
using Lab4.Persistence.Repositories;
using Lab4.Student;
using Lab4.Teacher;
using Mono.TextTemplating;

namespace Lab4.Core;

public sealed class SemesterOrchestrator(
    IReadOnlyList<ITeacher> teachers,
    ISkipStrategy strategy,
    IStudentHistory studentHistory)
{
    private readonly IReadOnlyList<ITeacher> _teachers = teachers;
    private readonly ISkipStrategy _strategy = strategy;
    private readonly IStudentHistory _studentHistory = studentHistory;
    private SemesterState? _state;

    public async Task LoadHistoryAsync(SemesterState state, IHistory history, CancellationToken ct)
    {
        _state = state;
        var days = await history.GetAllDays(state.SessionId, ct);
        _studentHistory.Record(days);
    }

    public async Task RunDayAsync(CancellationToken ct)
    {
        if (_state is null) return;
        if (_state.Finished) return;

        _state.NextDay();
        _state.AddPie();

        int day = _state.Day;

        bool[] decisions = _strategy.DecideDay(day, _studentHistory);
        var dayAsked = new DaySnapshot();

        foreach (var subject in Enum.GetValues<Subject>())
        {
            int i = (int)subject;
            bool attended = decisions[i];
            bool asked = await _teachers[i].WasAskedAsync(_state.SessionId, day, ct);

            dayAsked = dayAsked.With(subject, asked);
            _studentHistory.Record(day, subject, attended, asked);

            if (attended) continue;

            if (asked)
            {
                _state.Expel();
                // return;
            }

            _state.AddSkip();
        }
    }
}
