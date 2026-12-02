using Antlr4.Runtime;
using System.Collections.Generic;

namespace ParserModel.Antlr;

public static class AntlrParser
{
    public static List<CodeError> Parse(string code)
    {
        var input = new AntlrInputStream(code);

        var lexer = new PrintGrammarLexer(input);
        var tokens = new CommonTokenStream(lexer);
        var parser = new PrintGrammarParser(tokens);

        var errors = new List<CodeError>();

        lexer.RemoveErrorListeners();
        parser.RemoveErrorListeners();

        lexer.AddErrorListener(new ErrorCollector(errors));
        parser.AddErrorListener(new ErrorCollector(errors));

        parser.printStmt(); // запуск парсера

        return errors;
    }
}