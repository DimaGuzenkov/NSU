namespace Lab4.Persistence.Entities;

public sealed class TeacherConfigEntity
{
    public Guid SessionId { get; set; }
    public int Subject { get; set; }
    public int RuleKind { get; set; }   // 0=Random, 1=DependsOn, 2=Xor
    public ulong Seed { get; set; }
    public int A { get; set; } = -1;
    public int B { get; set; } = -1;
}