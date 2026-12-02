namespace ParserModel;

public static class TerminalSymbolFuncs
{
    public enum MyEnum
    {
        Error = 0,
        NotZero = 1,
        Digit = 1 << 1 | NotZero, 
        Letter = 1 << 2, 
        Underscore = 1 << 3,
        Minus = 1 << 4,
        LScobe = 1 << 5,
        RScobe = 1 << 6,
        Special = 1 << 7 | Underscore | Minus | RScobe | LScobe, 
        Quote = 1 << 8,
        Print = 1 << 9,
        Char = Letter | Special | Digit,
    }

    public static MyEnum GetType(char c)
    {
        
    }
    
    public static bool IsDigit(char c)
    {
        return char.IsDigit(c);
    }

    public static bool IsLetterOr_(char c)
    {
        return char.IsLetter(c) || c == '_';
    }

    public static bool IsNotZero(char c)
    {
        return char.IsDigit(c) && c != '0';
    }

    public static bool IsNameChar(char c)
    {
        return char.IsLetterOrDigit(c) || c == '_';
    }

    public static bool IsChar(char c)
    {
        return char.IsLetterOrDigit(c) || " ~`!@#$%^&*()_-+={[]}|\\<>,.?/:;".Contains(c);
    }
}