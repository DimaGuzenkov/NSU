using System.Text;

namespace ParserModel;

using static Text;

public abstract class Step
{
    protected List<Tokens.Token> _tokens;
    protected Tokens.Token _endInsert;

    public int Process(Text text, List<CodeError> errors)
    {
        var next = 0;
        var index = text.Index + 1;
        var i = 0;
        
        for (; next == 0; ++i)
        {
            if (text.IsEof)
            {
                errors.Add(new CodeError(text.Index, GetMessage(_endInsert.type), text.Text1));
                return _endInsert.next;
            }

            var type = text.GetNextType();
            next = CheckSymbol(type);
            
            if (next == 0)
                next = CheckInserts(type, text, errors);
        }
        
        if (i != 1)
            errors.Add(new CodeError(index, i - 1, text.Text1));

        return next;
    }

    protected abstract int CheckInserts(MyEnum type, Text text, List<CodeError> errors);

    private int CheckSymbol(MyEnum type)
    {
        return (from s in _tokens where (s.type & type) == type select s.next).FirstOrDefault();
    }
}