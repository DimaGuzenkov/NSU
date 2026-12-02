using Lab4.History;
using Lab4.Persistence.Repositories;
using Lab4;

namespace Lab4;

public class HistoryService(IHistoryRepository repo) : IHistory
{
    private readonly IHistoryRepository _repo = repo;
    private readonly DaySnapshot[] asked = new DaySnapshot[101];
    private int currentDay;
    private Guid currentSession;

    public async Task<List<DaySnapshot>> GetAllDays(Guid sessionId, CancellationToken ct)
    {
        var days = await _repo.FindAllAsync(sessionId, ct);
        return [.. days.Select(d => new DaySnapshot(d.Mask))];
    }


    public async Task<DaySnapshot> GetDayAsync(Guid sessionId, int day, CancellationToken ct)
    {
        if (currentDay != day || (currentSession != sessionId && day > 0))
        {
            currentDay = day;
            currentSession = sessionId;
            asked[day] = await _repo.FindAsync(sessionId, day, ct);
        }

        return asked[day];
    }

    public async Task RecordAsync(Guid sessionId, int day, Subject subject, bool asked, CancellationToken ct)
    {
        if (!asked)
        {
            return;
        }
        this.asked[day] = this.asked[day].With(subject, asked);
        await _repo.SaveAsync(sessionId, day, this.asked[day], ct);
    }
}
