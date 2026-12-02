namespace ParserModel.Steps;

using static Tokens;
using static Text;

public class PrintStep : Step
{
    public PrintStep()
    {
        _tokens = new List<Token>() {Print};
        _endInsert = Print;
    }

    protected override int CheckInserts(MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(LScobe.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Print.type), text.Text1));
            return LScobe.next;
        }

        if (Contains(RScobe.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Print.type), text.Text1));
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            return RScobe.next;
        }

        if (Contains(Comma.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Print.type), text.Text1));
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            errors.Add(new CodeError(text.Index, GetMessage(MyEnum.Argument), text.Text1));
            return Comma.next;
        }
        
        if (Contains(LQuote.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Print.type), text.Text1));
            errors.Add(new CodeError(text.Index, GetMessage(LScobe.type), text.Text1));
            return LQuote.next;
        }

        return 0;
    }
}