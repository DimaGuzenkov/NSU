using Lab4.History;

namespace Lab4;

public interface IHistory
{
    Task<DaySnapshot> GetDayAsync(Guid sessionId, int day, CancellationToken ct);
    Task RecordAsync(Guid sessionId, int day, Subject subject, bool asked, CancellationToken ct);
    Task<List<DaySnapshot>> GetAllDays(Guid seeionId, CancellationToken ct);
}
