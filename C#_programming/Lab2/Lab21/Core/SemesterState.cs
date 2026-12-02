using Lab21.Student;
namespace Lab21.Core;

public sealed class SemesterState
{
    public const int TotalDays = 100;
    public const int SubjectCount = 6;

    public int Day { get; private set; }
    public int Utility { get; private set; }
    public int Skips { get; private set; }
    public bool Expelled { get; private set; }
    public bool Finished { get; private set; }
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
        Finished = false;
        NotAsked = 0;
    }

    public void MarkFinished() => Finished = true;

    public double AveragePerDay => Day > 0 ? (double)Utility / Day : 0;
}
