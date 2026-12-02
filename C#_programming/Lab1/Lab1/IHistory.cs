namespace Lab1;

public interface IHistory
{
    bool[] GetAsked(int day);
    void Record(int day, Subject subject, bool attended, bool asked);
}
