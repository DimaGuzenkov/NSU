namespace ParserModel;

using static Text;

public class CodeError
{
    public int Line { get; set; }
    public int Column { get; set; }
    public int Length { get; set; }
    public string Message { get; set; }

    private string _errorCode;
    public string ErrorCode
    {
        get => _errorCode;
        set => _errorCode = value + "\n" + new string('-', Column - 1) + "^";
    }
    
    public CodeError(int column, string message, string errorCode)
    {
        Column = column;
        Message = message;
        ErrorCode = errorCode;
    }

    public CodeError(int line, int column, int length, string message)
    {
        Column = column;
        Message = message;
        Length = length;
        // ErrorCode = errorCode + "\n" + new String('-', Column - 1) + "^";
    }

    public CodeError(int column, int length, string errorCode)
    {
        Column = column;
        Message = $"Неожиданная последовательность: '{errorCode.Substring(column - 1, length)}'";
        ErrorCode = errorCode;
    }
    
    public override string ToString()
    {
        return $"Ошибка {Line + 1}:{Column}:  {Message}\n{ErrorCode}\n" + new String('-', Column - 1) + "^\n";
    }
}