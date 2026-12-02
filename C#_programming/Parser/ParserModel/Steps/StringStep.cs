namespace ParserModel.Steps;

using static Tokens;

public class StringStep : Step
{
    public StringStep()
    {
        _tokens = new List<Token>() { Char, RQuote };
        _endInsert = RQuote;
    }
    
    protected override int CheckInserts(Text.MyEnum type, Text text, List<CodeError> errors)
    {
        return 0;
    }
}