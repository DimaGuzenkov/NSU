namespace Lab4.Persistence.Entities;

public sealed class AskedRecordEntity
{
    public Guid SessionId { get; set; }
    public int Day { get; set; }
    public byte Mask { get; set; }
}
