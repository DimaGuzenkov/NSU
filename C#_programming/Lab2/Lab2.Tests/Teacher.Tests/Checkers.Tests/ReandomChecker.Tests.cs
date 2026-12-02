using Lab21.VisitCheckers;
using Lab21;
using Lab2.Tests.Teacher_Tests;
namespace Lab2.Tests.Teacher.Tests.Checkers.Tests;

using Lab21.History;
using NUnit.Framework;


[TestFixture]
public class RandomCheckerTests
{
    [Test]
    public void AlwaysTrue_WhenStubAlwaysReturns1()
    {
        var snapshot = new DaySnapshot();
        var rng = new StubRandom(1, 1, 1, 1);
        var checker = new RandomChecker(rng);

        for (int day = 1; day <= 4; day++)
            Assert.That(checker.IsChecking(snapshot), Is.True);
    }

    [Test]
    public void AlwaysFalse_WhenStubAlwaysReturns0()
    {
        var snapshot = new DaySnapshot();
        var rng = new StubRandom(0, 0, 0, 0);
        var checker = new RandomChecker(rng);

        for (int day = 1; day <= 4; day++)
            Assert.That(checker.IsChecking(snapshot), Is.False);
    }

    [Test]
    public void Alternates_WhenStubAlternates()
    {
        var snapshot = new DaySnapshot();
        var rng = new StubRandom(0, 1, 0, 1);
        var checker = new RandomChecker(rng);

        Assert.That(checker.IsChecking(snapshot), Is.False);
        Assert.That(checker.IsChecking(snapshot), Is.True);
        Assert.That(checker.IsChecking(snapshot), Is.False);
        Assert.That(checker.IsChecking(snapshot), Is.True);
    }
}
