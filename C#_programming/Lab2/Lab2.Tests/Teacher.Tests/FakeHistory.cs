using Lab21;
using Lab21.History;
namespace Lab2.Tests.Teacher_Tests;

public sealed class FakeHistory : IHistory
    {
        private readonly Dictionary<int, DaySnapshot> _days = [];
        public List<(int Day, Subject Subject, bool Attended, bool Ask)> Records { get; } = [];
        public List<int> GetDayCalls { get; } = [];

        public DaySnapshot GetDay(int day)
        {
            GetDayCalls.Add(day);
            return _days.TryGetValue(day, out var s) ? s : new DaySnapshot(0);
        }

        public void Record(int day, Subject subject, bool attended, bool ask)
        {
            Records.Add((day, subject, attended, ask));

            var current = _days.TryGetValue(day, out var s) ? s : new DaySnapshot(0);
            _days[day] = current.With(subject, ask);
        }

        public void SetupDay(int day, DaySnapshot snapshot) => _days[day] = snapshot;
    }
