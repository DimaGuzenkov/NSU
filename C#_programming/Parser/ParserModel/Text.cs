namespace ParserModel;

public class Text
{
    [Flags]
    public enum MyEnum
    {
        Error = 0,
        NotZero = 1,
        Digit = 1 << 1 | NotZero,
        Letter = 1 << 2 | Print,
        Underscore = 1 << 3,
        Minus = 1 << 4,
        LScobe = 1 << 5,
        RScobe = 1 << 6,
        Comma = 1 << 7,
        Special = 1 << 8 | Underscore | Minus | RScobe | LScobe | Comma,
        Quote = 1 << 9,
        Print = 1 << 10,
        Char = Letter | Special | Digit,
        LetterOrUnderscore = Letter | Underscore,
        NameChar = LetterOrUnderscore | Digit,
        Argument = Quote | NameChar | Minus,
    }
    
    private readonly string _text;
    private int _index;
    
    public bool IsEof => _index == _text.Length;
    public int Index => _index;

    public string Text1 => _text;

    public Text(string text)
    {
        _text = text;
    }
    
    public MyEnum GetNextType()
    {
        if (string.Compare(_text, _index, "print", 0, 5, StringComparison.Ordinal) == 0)
        {
            _index += 5;
            return MyEnum.Print;
        }
        var c = _text[_index++];
        switch (c)
        {
            case '(': return MyEnum.LScobe;
            case ')': return MyEnum.RScobe;
            case '_': return MyEnum.Underscore;
            case '-': return MyEnum.Minus;
            case ',': return MyEnum.Comma;
            case '"': return MyEnum.Quote;
        }
        if (char.IsDigit(c) && c != '0') return MyEnum.NotZero;
        if (char.IsDigit(c)) return MyEnum.Digit;
        if (char.IsLetter(c)) return MyEnum.Letter;
        if (" ~`!@#$%^&*+={[]}|\\<>.?/:;".Contains(c)) return MyEnum.Special;
        
        return MyEnum.Error;
    }
    
    public static string GetMessage(MyEnum type)
    {
        return (type) switch
        {
            MyEnum.Print => "Ожидалось имя функции 'print'",
            MyEnum.LScobe => "Ожидалась открывающаяся скобка",
            MyEnum.Digit => "Ожидалось число",
            MyEnum.RScobe => "Ожидалась закрывающаяся скобка",
            MyEnum.Quote => "Ожидались закрывающиеся кавычки",
            MyEnum.Argument => "Ожидался аргумент",
            MyEnum.Comma => "Ожидалась запятая",
            _ => ""
        };
    }

    public static bool Contains(MyEnum type1, MyEnum type2)
    {
        return (type1 & type2) == type2;
    }
}