namespace Lab4.Teacher;

public interface ITeacher
{
    Task<bool> WasAskedAsync(Guid sessionId, int day, CancellationToken ct);
}
