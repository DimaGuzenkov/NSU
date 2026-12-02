namespace ParserModel.Steps;

using static Tokens;
using static Text;

public class OpenScobeStep : Step
{
    public OpenScobeStep()
    {
        _tokens = new List<Tokens.Token>() { LScobe };
        _endInsert = LScobe;
    }
    
    protected override int CheckInserts(Text.MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(RScobe.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            return RScobe.next;
        }

        if (Contains(Comma.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            errors.Add(new CodeError(text.Index, GetMessage(MyEnum.Argument), text.Text1));
            return Comma.next;
        }
        
        if (Contains(LQuote.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            return LQuote.next;
        }

        return 0;
    }
}