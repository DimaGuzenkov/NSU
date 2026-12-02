using Lab4.Persistence.Entities;
namespace Lab4.Persistence.Repositories;

using Lab4.Persistence.Entities;
using Microsoft.EntityFrameworkCore;

public interface ISessionRepository
{
    Task<SessionEntity?> GetActiveAsync(string studentId, CancellationToken ct);
    Task<SessionEntity> CreateAsync(string studentId, CancellationToken ct);
    Task UpdateProgressAsync(SessionEntity entity, CancellationToken ct);
}

public sealed class SessionRepository(IDbContextFactory<LabDbContext> factory) : ISessionRepository
{
    private readonly IDbContextFactory<LabDbContext> _factory = factory;

    public async Task<SessionEntity?> GetActiveAsync(string studentId, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        return await db.Sessions
            .AsNoTracking()
            .Where(s => s.StudentId == studentId && !s.Finished)
            .OrderByDescending(s => s.UpdatedAt)
            .FirstOrDefaultAsync(s => s.StudentId == studentId && !s.Finished, ct);
    }

    public async Task<SessionEntity> CreateAsync(string studentId, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        var session = new SessionEntity
        {
            Id = Guid.NewGuid(),
            StudentId = studentId,
            CurrentDay = 0,
            Utility = 0,
            Skips = 0,
            Expelled = false,
            Finished = false,
            CreatedAt = DateTimeOffset.UtcNow,
            UpdatedAt = DateTimeOffset.UtcNow
        };

        db.Sessions.Add(session);
        await db.SaveChangesAsync(ct);
        return session;
    }

    public async Task UpdateProgressAsync(SessionEntity entity, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        _ = await db.Sessions
            .Where(s => s.Id == entity.Id && s.CurrentDay < entity.CurrentDay)
            .ExecuteUpdateAsync(s => s
                .SetProperty(x => x.CurrentDay, entity.CurrentDay)
                .SetProperty(x => x.Utility, entity.Utility)
                .SetProperty(x => x.Skips, entity.Skips)
                .SetProperty(x => x.Expelled, entity.Expelled)
                .SetProperty(x => x.Finished, entity.Finished)
                .SetProperty(x => x.UpdatedAt, DateTimeOffset.UtcNow), ct);
    }
}
