namespace ParserModel.Steps;

using static Text;
using static Tokens;

public class AfterOpenScobeStep : Step
{
    public AfterOpenScobeStep()
    {
        _tokens = new List<Token>() { RScobe, LQuote, Minus, NotZero, LetterOr };
        _endInsert = RScobe;
    }

    protected override int CheckInserts(MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(Comma.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(MyEnum.Argument), text.Text1));
            return Comma.next;
        }

        return 0;
    }
}