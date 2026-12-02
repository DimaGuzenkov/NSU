using ParserModel;

namespace TestProject1;

public class Tests
{

    [Test]
    public void Test1()
    {
        // int a = 0, b = 0, c, d = 0;
        // Console.sdfWriteLinesdf(mgj\$$a" sdsdf sf, f"b,,000000124234.");
        // var str = @"print(mgj\$" + "$nhvjh\" sdsdf sf, \"sjfhskjf\",,000000124234.\")";
        // Assert.IsTrue(Parser.Parse(str));
    }
    
    [Test]
    public void Test2()
    {
        // int a = 0, b = 0, c, d = 0;
        // Console.sdfWriteLinesdf(mgj\$$a" sdsdf sf, f"b,,000000124234.");
        var str = @"printf(1var.""word""""word""3;&,,)something_garbage";
        Assert.That(Parser.Parse(str), Is.Empty);
    }
}