namespace ParserModel.Steps;

using static Tokens;

public class NameStep : ArgumentStep
{
    public NameStep()
    {
        _tokens = new List<Token>() { NameChar, Comma, RScobe };
        _endInsert = RScobe;
    }
}