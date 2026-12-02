using Lab21.VisitCheckers;
namespace Lab21.Teacher;

public sealed class TeacherFactory(CheckerCreator checkerCreator, IHistory history)
{
    private readonly CheckerCreator _checkerCreator = checkerCreator;
    private readonly IHistory _history = history;

    public IReadOnlyList<ITeacher> CreateAll()
    {
        var teachers = new List<ITeacher>(6);

        foreach (Subject subject in Enum.GetValues<Subject>())
        {
            var checker = _checkerCreator.Generate();
            teachers.Add(new TeacherService(subject, checker, _history));
        }

        return teachers;
    }
}
