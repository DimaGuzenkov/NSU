using Antlr4.Runtime;
using System.IO;
using System.Collections.Generic;

namespace ParserModel.Antlr;

public class ErrorCollector : IAntlrErrorListener<IToken>, IAntlrErrorListener<int>
{
    private readonly List<CodeError> _errors;

    public ErrorCollector(List<CodeError> errors)
    {
        _errors = errors;
    }

    public void SyntaxError(
        TextWriter output,
        IRecognizer recognizer,
        IToken offendingSymbol,
        int line,
        int charPositionInLine,
        string msg,
        RecognitionException e)
    {
        _errors.Add(new CodeError(
            line,
            charPositionInLine + 1, 1,
            msg
        ));
        Console.WriteLine(output + " " + offendingSymbol + ": " + msg);
    }

    public void SyntaxError(
        TextWriter output,
        IRecognizer recognizer,
        int offendingSymbol,
        int line,
        int charPositionInLine,
        string msg,
        RecognitionException e)
    {
        _errors.Add(new CodeError(
            line,
            charPositionInLine + 1,
            msg
        ));
    }
}