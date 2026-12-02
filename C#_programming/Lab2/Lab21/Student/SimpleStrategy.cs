namespace Lab21.Student;

public class SimpleStrategy : ISkipStrategy
{
    public string Name => "Simple";
    private readonly bool[] _decision = { true, true, true, true, true, true};

    public bool[] DecideDay(int day, IReadOnlyStudentHistory history)
    {
        return _decision;
    }

}
