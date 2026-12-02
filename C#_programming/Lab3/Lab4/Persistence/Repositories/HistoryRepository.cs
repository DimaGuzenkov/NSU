namespace Lab4.Persistence.Repositories;

using Lab4.History;
using Lab4.Persistence.Entities;
using Microsoft.EntityFrameworkCore;


public interface IHistoryRepository
{
    Task<DaySnapshot> FindAsync(Guid sessionId, int day, CancellationToken ct);
    Task SaveAsync(Guid sessionId, int day, DaySnapshot daySnapshot, CancellationToken ct);
    Task<List<AskedRecordEntity>> FindAllAsync(Guid sessionId, CancellationToken ct);
}

public sealed class HistoryRepository(IDbContextFactory<LabDbContext> factory) : IHistoryRepository
{
    private readonly IDbContextFactory<LabDbContext> _factory = factory;

    public async Task<DaySnapshot> FindAsync(Guid sessionId, int day, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        var record = await db.AskedRecords
            .AsNoTracking()
            .FirstOrDefaultAsync(r => r.SessionId == sessionId
                                   && r.Day == day, ct);
        return new DaySnapshot(record?.Mask ?? 0);
    }

    public async Task SaveAsync(Guid sessionId, int day, DaySnapshot daySnapshot, CancellationToken ct)
{
    await using var db = await _factory.CreateDbContextAsync(ct);
    await db.Database.ExecuteSqlRawAsync(@"
        INSERT INTO asked_records (session_id, day, mask)
        VALUES ({0}, {1}, {2})
        ON CONFLICT (session_id, day) DO UPDATE
        SET mask = EXCLUDED.mask",
        [sessionId, day, daySnapshot.Mask], ct);
    }

    public async Task<List<AskedRecordEntity>> FindAllAsync(Guid sessionId, CancellationToken ct)
    {
        await using var db = await _factory.CreateDbContextAsync(ct);
        return await db.AskedRecords
              .AsNoTracking()
              .Where(r => r.SessionId == sessionId)
              .OrderBy(r => r.Day)
              .ToListAsync(ct);
    }
}
