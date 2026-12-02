using Utf8SymbolUtilities;
using static Utf8SymbolUtilities.Utf8SymbolsTools;
using static Utf8SymbolUtilities.SymbolsContainer;

namespace FileEditorUI;

public static class TextProcesser
{
    private const string Separators = " \n\t😊";
    private const string PunctuationMarks = ".,?:;!";
    
    private static readonly SymbolsContainer PunctuationContainer = new SymbolsContainer(PunctuationMarks);
    private static readonly SymbolsContainer SeparatorsContainer = new SymbolsContainer(Separators);
    
    public enum SymbolType
    {
        NotSymbol, Separator, Punctuation, Letter
    }

    public static unsafe SymbolType GetSymbolType(byte* symbol)
    {
        if (!IsUtf8Symbol(symbol)) return SymbolType.NotSymbol;
        if (PunctuationContainer.Contains(symbol)) return SymbolType.Punctuation;
        if (SeparatorsContainer.Contains(symbol)) return SymbolType.Separator;
        return SymbolType.Letter;
    }
}
