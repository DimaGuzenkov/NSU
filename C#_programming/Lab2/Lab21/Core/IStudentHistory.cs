using Lab21.Student;

namespace Lab21.Core;

public interface IStudentHistory : IReadOnlyStudentHistory
{
    void Record(int day, Subject subject, bool attended, bool asked);
    void Restore();
}
