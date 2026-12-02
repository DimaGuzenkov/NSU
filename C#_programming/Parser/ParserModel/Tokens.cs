namespace ParserModel;

using static Text;

public static class Tokens
{
    public struct Token
    {
        public MyEnum type;
        public int next;

        public Token(MyEnum type, int next)
        {
            this.type = type;
            this.next = next;
        }
    }
    
    public static readonly Token Print = new(MyEnum.Print, 1);
    public static readonly Token LScobe = new(MyEnum.LScobe, 2);
    public static readonly Token RScobe = new(MyEnum.RScobe, 10);
    public static readonly Token LQuote = new(MyEnum.Quote, 4);
    public static readonly Token RQuote = new(MyEnum.Quote, 8);
    public static readonly Token Minus = new(MyEnum.Minus, 5);
    public static readonly Token NotZero = new(MyEnum.NotZero, 6);
    public static readonly Token Comma = new(MyEnum.Comma, 3);
    public static readonly Token Char = new(MyEnum.Char, 4);
    public static readonly Token NameChar = new(MyEnum.NameChar, 7);
    public static readonly Token LetterOr = new(MyEnum.LetterOrUnderscore, 7);
    public static readonly Token Digit = new(MyEnum.Digit, 6);
}