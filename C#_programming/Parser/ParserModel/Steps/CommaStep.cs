namespace ParserModel.Steps;

using static Text;
using static Tokens;

public class CommaStep : Step
{
    public CommaStep()
    {
        _tokens = new List<Token>() { LQuote, Minus, NotZero, LetterOr };
    }
    
    protected override int CheckInserts(MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(Comma.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(MyEnum.Argument), text.Text1));
            return Comma.next;
        }
        
        if (Contains(RScobe.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(MyEnum.Argument), text.Text1));
            return RScobe.next;
        }

        return 0;
    }
}