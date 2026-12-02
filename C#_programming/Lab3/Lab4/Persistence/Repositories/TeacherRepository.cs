namespace Lab4.Persistence.Repositories;

using Lab4.Persistence.Entities;
using Microsoft.EntityFrameworkCore;


public interface ITeacherRepository
{
    Task SaveAsync(Guid sessionId, TeacherConfigEntity config, CancellationToken ct);
    Task<List<TeacherConfigEntity>> LoadAllAsync(Guid sessionId, CancellationToken ct);
    Task<TeacherConfigEntity?> LoadAsync(Guid sessionId, int subject, CancellationToken ct);
}

public sealed class TeacherRepository(IDbContextFactory<LabDbContext> factory) : ITeacherRepository
{
    private readonly IDbContextFactory<LabDbContext> _factory = factory;

    public async Task SaveAsync(Guid sessionId, TeacherConfigEntity config, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        db.TeacherConfigs.Add(config);
        await db.SaveChangesAsync(ct);
    }

    public async Task<TeacherConfigEntity?> LoadAsync(Guid sessionId, int subject, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        return await db.TeacherConfigs
                  .AsNoTracking()
                  .FirstOrDefaultAsync(t => t.SessionId == sessionId && t.Subject == subject, ct);
    }

    public async Task<List<TeacherConfigEntity>> LoadAllAsync(Guid sessionId, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        return await db.TeacherConfigs
                  .AsNoTracking()
                  .Where(t => t.SessionId == sessionId)
                  .OrderBy(t => t.Subject)
                  .ToListAsync(ct);
    }
}
