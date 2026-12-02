namespace ParserModel.Steps;

using static Tokens;

public class DigitStep : ArgumentStep
{
    public DigitStep()
    {
        _tokens = new List<Token>() {Digit, Comma, RScobe};
        _endInsert = RScobe;
    }
}