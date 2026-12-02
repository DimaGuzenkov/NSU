using Lab21;
using Lab21.VisitCheckers;
using Lab21.History;
namespace Lab2.Tests.Teacher_Tests.Checkers_Tests;

[TestFixture]
public class ABCheckerTests
{
    [TestCase(0, 1, false, false, false)]
    [TestCase(0, 1, true, false, true)]
    [TestCase(0, 1, false, true, true)]
    [TestCase(0, 1, true, true, false)]
    [TestCase(2, 4, true, false, true)]
    [TestCase(2, 4, false, true, true)]
    [TestCase(2, 4, true, true, false)]
    [TestCase(2, 4, false, false, false)]
    [TestCase(3, 5, false, false, false)]
    [TestCase(3, 5, true, true, false)]
    public void ReturnsXorOfAAndB(Subject a, Subject b, bool qa, bool qb, bool expected)
    {
        var checker = new ABChecker(a, b);
        var snapshot = new DaySnapshot().With(a, qa).With(b, qb);

        Assert.That(checker.IsChecking(snapshot), Is.EqualTo(expected));
    }
}
