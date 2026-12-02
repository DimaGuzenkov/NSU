using Lab4.Persistence.Repositories;
namespace Lab4.Core;

using Lab4.Persistence;
using Lab4.Persistence.Entities;
using Lab4.Persistence.Repositories;
using Lab4.Student;
using Lab4.Teacher;
using Lab4.VisitCheckers;

public sealed class StartupOptions
{
    public bool ResumeIfPossible { get; init; }
    public string StudentId { get; init; } = "default";
}

public sealed class SessionService(
    ISessionRepository repo,
    SemesterState state,
    StartupOptions options)
{
    private readonly ISessionRepository _repo = repo;
    public SemesterState State { get; init; } = state;
    private readonly StartupOptions _options = options;

    private bool _initialized;

    public async Task LoadSessionStateAsync(CancellationToken ct)
    {
        if (_initialized) return;

        var session = _options.ResumeIfPossible
            ? await _repo.GetActiveAsync(_options.StudentId, ct)
            : null;

        session ??= await _repo.CreateAsync(_options.StudentId, ct);

        State.Restore(session);
        _initialized = true;
    }

    public Task SaveSessionAsync(CancellationToken ct)
    {
        return _repo.UpdateProgressAsync(State.ToEntity(), ct);
    }
}

