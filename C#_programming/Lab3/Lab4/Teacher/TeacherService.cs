using Lab4.VisitCheckers;
using Lab4.Teacher;
using Lab4.Persistence.Repositories;

namespace Lab4;

public class TeacherService(
    Subject subject,
    IHistory history,
    ITeacherRepository repo,
    CheckerCreator creator
) : ITeacher
{
    private readonly Subject subject = subject;

    private readonly IHistory history = history;
    private readonly ITeacherRepository _repo = repo;
    private readonly CheckerCreator _creator = creator;
    public int NotAsked { get; private set; } = 0;

    public async Task<bool> WasAskedAsync(Guid sessionId, int day, CancellationToken ct)
    {
        var yesterday = await history.GetDayAsync(sessionId, day - 1, ct);
        var checker = await GetOrCreateCheckerAsync(sessionId, ct);
        var ask = checker.IsChecking(day, yesterday);
        if (!ask) NotAsked++;
        await history.RecordAsync(sessionId, day, subject, ask, ct);
        return ask;
    }

    private async Task<IVisitChecker> GetOrCreateCheckerAsync(Guid sessionId, CancellationToken ct)
    {
        var config = await _repo.LoadAsync(sessionId, (int)subject, ct);
        if (config is null)
        {
            config = _creator.CreateCheckerConfig();
            config.SessionId = sessionId;
            config.Subject = (int)subject;
            await _repo.SaveAsync(sessionId, config, ct);
        }
        return CheckerCreator.CreateByConfig(config);
    }
}
