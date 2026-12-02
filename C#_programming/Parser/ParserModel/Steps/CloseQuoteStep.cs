namespace ParserModel.Steps;

using static Tokens;

public class CloseQuoteStep : ArgumentStep
{
    public CloseQuoteStep()
    {
        _tokens = new List<Token>() { Comma, RScobe };
        _endInsert = RScobe;
    }
}