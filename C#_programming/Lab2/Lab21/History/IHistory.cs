using Lab21.History;

namespace Lab21;

public interface IHistory
{
    DaySnapshot GetDay(int day);
    void Record(int day, Subject subject, bool attended, bool asked);
}
