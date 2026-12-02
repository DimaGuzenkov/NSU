using Lab4.Student;
using Lab4.Persistence.Entities;
using Humanizer;
namespace Lab4.Core;

public sealed class SemesterState
{
    public const int TotalDays = 100;
    public const int SubjectCount = 6;

    public Guid SessionId { get; private set; }
    public int Day { get; private set; }
    public int Utility { get; private set; }
    public int Skips { get; private set; }
    public bool Expelled { get; private set; }
    public bool Finished => Expelled || Day == TotalDays;
    public int NotAsked { get; private set; }

    public void AddPie() => Utility++;
    public void AddSkip() { Utility++; Skips++; }
    public void Expel() { Expelled = true; Utility = 0; }
    public void NextDay() => Day++;
    public void AddNotAsked() => NotAsked++;

    public void Reset()
    {
        Day = 0;
        Utility = 0;
        Skips = 0;
        Expelled = false;
        NotAsked = 0;
    }

    public void Restore(SessionEntity entity)
    {
        SessionId = entity.Id;
        Day = entity.CurrentDay;
        Utility = entity.Utility;
        Skips = entity.Skips;
        Expelled = entity.Expelled;
    }

    public SessionEntity ToEntity() => new()
    {
        Id = SessionId,
        CurrentDay = Day,
        Utility = Utility,
        Skips = Skips,
        Expelled = Expelled,
        Finished = Finished,
        UpdatedAt = DateTimeOffset.UtcNow
    };

    public double AveragePerDay => Day > 0 ? (double)Utility / Day : 0;
}
