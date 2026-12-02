namespace ParserModel.Steps;

using static Text;
using static Tokens;

public class ArgumentStep : Step
{
    protected override int CheckInserts(MyEnum type, Text text, List<CodeError> errors)
    {
        if (Contains(LQuote.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Comma.type), text.Text1));
            return LQuote.next;
        }
        
        if (Contains(LetterOr.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Comma.type), text.Text1));
            return LetterOr.next;
        }
        
        if (Contains(NotZero.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Comma.type), text.Text1));
            return NotZero.next;
        }
        
        if (Contains(Minus.type, type))
        {
            errors.Add(new CodeError(text.Index, GetMessage(Comma.type), text.Text1));
            return Minus.next;
        }

        return 0;
    }
}