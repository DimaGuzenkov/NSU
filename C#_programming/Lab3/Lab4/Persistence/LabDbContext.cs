using Lab4.Persistence.Entities;
namespace Lab4.Persistence;

using Lab4.Persistence.Entities;
using Microsoft.EntityFrameworkCore;


public sealed class LabDbContext(DbContextOptions<LabDbContext> options) : DbContext(options)
{
    public DbSet<SessionEntity> Sessions => Set<SessionEntity>();
    public DbSet<TeacherConfigEntity> TeacherConfigs => Set<TeacherConfigEntity>();
    public DbSet<AskedRecordEntity> AskedRecords => Set<AskedRecordEntity>();

    protected override void OnModelCreating(ModelBuilder model)
    {
        model.Entity<SessionEntity>(e =>
        {
            e.ToTable("sessions");
            e.HasKey(x => x.Id);
            e.Property(x => x.Id).HasColumnName("id");
            e.Property(x => x.StudentId).HasColumnName("student_id").IsRequired();
            e.Property(x => x.CurrentDay).HasColumnName("current_day");
            e.Property(x => x.Utility).HasColumnName("utility");
            e.Property(x => x.Skips).HasColumnName("skips");
            e.Property(x => x.Expelled).HasColumnName("expelled");
            e.Property(x => x.Finished).HasColumnName("finished");
            e.Property(x => x.CreatedAt).HasColumnName("created_at");
            e.Property(x => x.UpdatedAt).HasColumnName("updated_at");

            e.HasIndex(x => x.StudentId)
             .HasFilter("\"finished\" = false")
             .HasDatabaseName("idx_sessions_active");
        });

        model.Entity<TeacherConfigEntity>(e =>
        {
            e.ToTable("teacher_configs");
            e.HasKey(x => new { x.SessionId, x.Subject });
            e.Property(x => x.SessionId).HasColumnName("session_id");
            e.Property(x => x.Subject).HasColumnName("subject");
            e.Property(x => x.RuleKind).HasColumnName("rule_kind");
            e.Property(x => x.Seed).HasColumnName("seed");
            e.Property(x => x.A).HasColumnName("a");
            e.Property(x => x.B).HasColumnName("b");
        });

        model.Entity<AskedRecordEntity>(e =>
        {
            e.ToTable("asked_records");
            e.HasKey(x => new { x.SessionId, x.Day });
            e.Property(x => x.SessionId).HasColumnName("session_id");
            e.Property(x => x.Day).HasColumnName("day");
            e.Property(x => x.Mask).HasColumnName("mask");
        });
    }
}