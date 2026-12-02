using ParserModel.Steps;

namespace ParserModel;

using static Text;

public static class Parser
{
    private static readonly List<Step> Steps = new()
    {
        new PrintStep(), new OpenScobeStep(), new AfterOpenScobeStep(), 
        new CommaStep(), new StringStep(), new MinusStep(), new DigitStep(),
        new NameStep(), new CloseQuoteStep(), new CloseScobeStep(),
    };

    public static List<CodeError> Parse(string str)
    {
        var step = 0;
        var text = new Text(str);
        var errors = new List<CodeError>();
        while (step != 10)
        {
            step = Steps[step].Process(text, errors);
        }

        if (!text.IsEof)
        {
            errors.Add(new CodeError(text.Index + 1, text.Text1.Length - text.Index - 1, text.Text1));
        }

        return errors;
    }
}