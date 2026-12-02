namespace ParserModel.Steps;

using static Text;
using static Tokens;

public class MinusStep : Step
{
    public MinusStep()
    {
        _tokens = new List<Token>() { NotZero };
        _endInsert = NotZero;
    }

    protected override int CheckInserts(MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(RScobe.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Digit.type), text.Text1));
            return RScobe.next;
        }

        if (Contains(Comma.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Digit.type), text.Text1));
            return Comma.next;
        }
        
        if (Contains(LQuote.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Digit.type), text.Text1));
            return LQuote.next;
        }
        
        if (Contains(LetterOr.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Digit.type), text.Text1));
            return LetterOr.next;
        }

        return 0;
    }
}