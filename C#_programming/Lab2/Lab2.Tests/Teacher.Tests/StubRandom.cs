namespace Lab2.Tests.Teacher_Tests;

public sealed class StubRandom(params int[] values) : Random
{
    private readonly Queue<int> _values = new(values);
    private readonly int _fallback = values.Length > 0 ? values[^1] : 0;

    public override int Next(int maxValue) => Next() % maxValue;

    public override int Next()
    {
        return _values.TryDequeue(out var result) ? result : _fallback;
    }

}
