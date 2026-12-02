using Lab21.VisitCheckers;
using Lab21.History;
namespace Lab2.Tests.Teacher_Tests;

using Lab21;
using NUnit.Framework;

[TestFixture]
public class TeacherServiceTests
{
    // ---------- Возврат значения ----------

    [Test]
    public void WasAsked_ReturnsCheckerAnswer_True()
    {
        var checker = CreateChecker(1);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        Assert.That(teacher.WasAsked(1, attended: true), Is.True);
    }

    [Test]
    public void WasAsked_ReturnsCheckerAnswer_False()
    {
        var checker = CreateChecker(0);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        Assert.That(teacher.WasAsked(1, attended: true), Is.False);
    }

    [TestCase(true,  1,  true)]
    [TestCase(true,  0, false)]
    [TestCase(false, 1,  true)]
    [TestCase(false, 0, false)]
    public void WasAsked_ReturnValue_IndependentOfAttended(
        bool attended, int ask, bool expected)
    {
        var checker = CreateChecker(ask);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        Assert.That(teacher.WasAsked(1, attended), Is.EqualTo(expected));
    }

    [Test]
    public void WasAsked_UsesDayMinusOne()
    {
        var history = new FakeHistory();
        history.SetupDay(4, new DaySnapshot().With(Subject.Physics, true));
        var checker = CreateChecker(1);
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        teacher.WasAsked(5, attended: true);

        Assert.That(history.GetDayCalls, Is.EqualTo([4]));
    }

    [Test]
    public void WasAsked_Day1_RequestsDay0()
    {
        var history = new FakeHistory();
        var checker = CreateChecker(1);
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        teacher.WasAsked(1, attended: true);

        Assert.That(history.GetDayCalls, Is.EqualTo([0]));
    }

    // ---------- Проверка записи в историю ----------

    [Test]
    public void WasAsked_RecordsInHistory()
    {
        var checker = CreateChecker(1, 0, 1);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Physics, checker, history);

        teacher.WasAsked(1, attended: true);
        teacher.WasAsked(2, attended: false);
        teacher.WasAsked(3, attended: true);

        Assert.That(history.Records, Has.Count.EqualTo(3));

        using (Assert.EnterMultipleScope())
        {
            Assert.That(history.Records[0],
                    Is.EqualTo((1, Subject.Physics, true, true)));
            Assert.That(history.Records[1],
                Is.EqualTo((2, Subject.Physics, false, false)));
            Assert.That(history.Records[2],
                Is.EqualTo((3, Subject.Physics, true, true)));
        }

    }

    [Test]
    public void WasAsked_RecordsCorrectSubject()
    {
        var checker = CreateChecker(1);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.English, checker, history);

        teacher.WasAsked(1, attended: true);

        Assert.That(history.Records[0].Subject, Is.EqualTo(Subject.English));
    }

    [Test]
    public void WasAsked_RecordsBeforeReturning()
    {
        // Если checker бросает исключение — запись не должна произойти.
        // А если не бросает — должна произойти до возврата управления.
        var checker = CreateChecker(1);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        var result = teacher.WasAsked(1, attended: true);

        using (Assert.EnterMultipleScope())
        {
            Assert.That(history.Records, Has.Count.EqualTo(1));
            Assert.That(result, Is.True);
        }

    }

    // ---------- NotAsked counter ----------

    [Test]
    public void NotAsked_IncrementsOnlyWhenCheckerReturnsFalse()
    {
        var checker = CreateChecker(1,0,0,1,0);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        Assert.That(teacher.NotAsked, Is.EqualTo(0));

        teacher.WasAsked(1, true);
        Assert.That(teacher.NotAsked, Is.EqualTo(0));

        teacher.WasAsked(2, true);
        Assert.That(teacher.NotAsked, Is.EqualTo(1));

        teacher.WasAsked(3, true);
        Assert.That(teacher.NotAsked, Is.EqualTo(2));

        teacher.WasAsked(4, true);
        Assert.That(teacher.NotAsked, Is.EqualTo(2));

        teacher.WasAsked(5, true);
        Assert.That(teacher.NotAsked, Is.EqualTo(3));
    }

    [Test]
    public void NotAsked_DoesNotDependOnAttended()
    {
        var checker = CreateChecker(0,0);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        teacher.WasAsked(1, attended: true);
        teacher.WasAsked(2, attended: false);

        Assert.That(teacher.NotAsked, Is.EqualTo(2));
    }

    private static readonly int[] expected = [0, 1, 2];


    [Test]
    public void WasAsked_SequenceOfCalls_UsesIncreasingDays()
    {
        var checker = CreateChecker(1,1,1);
        var history = new FakeHistory();
        var teacher = new TeacherService(Subject.Calculus, checker, history);

        teacher.WasAsked(1, true);
        teacher.WasAsked(2, true);
        teacher.WasAsked(3, true);

        Assert.That(history.GetDayCalls, Is.EqualTo(expected));
    }

    private static RandomChecker CreateChecker(params int[] ints) => new(new StubRandom(ints));
}
