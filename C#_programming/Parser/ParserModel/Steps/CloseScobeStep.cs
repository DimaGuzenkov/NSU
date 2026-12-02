namespace ParserModel.Steps;

public class CloseScobeStep : Step
{
    public CloseScobeStep()
    {
        _tokens = new List<Tokens.Token>() { Tokens.RScobe };
        _endInsert = Tokens.RScobe;
    }
    protected override int CheckInserts(Text.MyEnum type, Text text, List<CodeError> errors)
    {
        return 0;
    }
}