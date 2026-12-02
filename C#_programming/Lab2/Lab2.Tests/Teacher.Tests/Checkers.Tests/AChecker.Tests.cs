using Lab21;
using Lab21.VisitCheckers;
using Lab21.History;
namespace Lab2.Tests.Teacher_Tests.Checkers_Tests;

[TestFixture]
public class ACheckerTests
{
    [TestCase(0)]
    [TestCase(1)]
    [TestCase(2)]
    [TestCase(3)]
    [TestCase(4)]
    [TestCase(5)]
    public void ReturnsYesterdayBitA_WhenSet(Subject a)
    {
        var checker = new AChecker(a);
        var snapshot = new DaySnapshot().With(a, true);
        Assert.That(checker.IsChecking(snapshot), Is.True);
    }

    [TestCase(0)]
    [TestCase(1)]
    [TestCase(2)]
    [TestCase(3)]
    [TestCase(4)]
    [TestCase(5)]
    public void ReturnsFalse_WhenBitAClear(Subject a)
    {
        var checker = new AChecker(a);
        var snapshot = new DaySnapshot();
        Assert.That(checker.IsChecking(snapshot), Is.False);
    }
}
