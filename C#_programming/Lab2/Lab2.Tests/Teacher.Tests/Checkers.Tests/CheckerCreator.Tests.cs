using Lab21.VisitCheckers;
namespace Lab2.Tests.Teacher_Tests.Checkers_Tests;

using Lab21;
using Lab21.History;
using NUnit.Framework;

[TestFixture]
public class CheckerCreatorTests
{
    [Test]
    public void Generate_Rule0_ReturnsRandomChecker()
    {
        var rng = new StubRandom(0, 42);
        var creator = new CheckerCreator(rng);

        var checker = creator.Generate();

        Assert.That(checker, Is.InstanceOf<RandomChecker>());
    }

    [Test]
    public void Generate_Rule0_DoesNotConsumeExtraValues()
    {
        var rng = new StubRandom(0, 42, 1, 2);
        var creator = new CheckerCreator(rng);

        var c1 = creator.Generate();
        var c2 = creator.Generate();

        using (Assert.EnterMultipleScope())
        {
            Assert.That(c1, Is.InstanceOf<RandomChecker>());
            Assert.That(c2, Is.InstanceOf<AChecker>());
        }
    }

    [TestCase(0)]
    [TestCase(1)]
    [TestCase(2)]
    [TestCase(3)]
    [TestCase(4)]
    [TestCase(5)]
    public void Generate_Rule1_ReturnsAChecker_WithExpectedA(int expectedA)
    {
        var rng = new StubRandom(1, expectedA);
        var creator = new CheckerCreator(rng);

        var checker = creator.Generate();

        Assert.That(checker, Is.InstanceOf<AChecker>());

        var snapshot = new DaySnapshot().With((Subject)expectedA, true);

        using (Assert.EnterMultipleScope())
        {
            Assert.That(checker.IsChecking(snapshot), Is.True);
            Assert.That(checker.IsChecking(snapshot.With((Subject)expectedA, false)), Is.False);
        }

    }

    [Test]
    public void Generate_Rule2_ReturnsABChecker_WithExpectedAandB()
    {
        var rng = new StubRandom(2, 1, 4);
        var creator = new CheckerCreator(rng);
        var snapshot = new DaySnapshot();

        var checker = creator.Generate();

        Assert.That(checker, Is.InstanceOf<ABChecker>());

        using (Assert.EnterMultipleScope())
        {
            Assert.That(checker.IsChecking(snapshot), Is.False);
            Assert.That(checker.IsChecking(snapshot.With(Subject.LinearAlgebra, true)), Is.True);
            Assert.That(checker.IsChecking(snapshot.With(Subject.Physics, true)), Is.True);
            Assert.That(checker.IsChecking(snapshot.With(Subject.LinearAlgebra, true).With(Subject.Physics, true)), Is.False);
        }
    }

    [Test]
    public void Generate_Rule2_RetriesWhenBEqualsA()
    {
        var rng = new StubRandom(2, 1, 1, 4);
        var creator = new CheckerCreator(rng);
        var snapshot = new DaySnapshot();

        var checker = creator.Generate();

        using (Assert.EnterMultipleScope())
        {
            Assert.That(checker.IsChecking(snapshot.With(Subject.LinearAlgebra, true)), Is.True);
            Assert.That(checker.IsChecking(snapshot.With(Subject.Physics, true)), Is.True);
            Assert.That(checker.IsChecking(snapshot.With(Subject.LinearAlgebra, true).With(Subject.Physics, true)), Is.False);
        }

    }

    [Test]
    public void Generate_RepeatedCalls_YieldDifferentRules()
    {
        var rng = new StubRandom(
            0, 42,
            1, 3,
            2, 0, 1);
        var creator = new CheckerCreator(rng);

        var c1 = creator.Generate();
        var c2 = creator.Generate();
        var c3 = creator.Generate();

        using (Assert.EnterMultipleScope())
        {
            Assert.That(c1, Is.InstanceOf<RandomChecker>());
            Assert.That(c2, Is.InstanceOf<AChecker>());
            Assert.That(c3, Is.InstanceOf<ABChecker>());
        }

    }

    [Test]
    public void Generate_AllReturnIVisitChecker()
    {
        var rng = new StubRandom(0, 1, 1, 2, 2, 0, 1);
        var creator = new CheckerCreator(rng);

        for (int i = 0; i < 3; i++)
        {
            var checker = creator.Generate();
            Assert.That(checker, Is.AssignableTo<IVisitChecker>());
        }
    }
}
