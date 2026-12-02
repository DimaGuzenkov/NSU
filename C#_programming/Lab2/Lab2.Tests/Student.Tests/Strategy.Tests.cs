using static Lab2.Tests.Student_Tests.StrategyTests.HistoryBuilder;
using Lab21;
namespace Lab2.Tests.Student_Tests;

using Lab21.Core;
using Lab21.Student;
using NUnit.Framework;

[TestFixture]
public class StrategyTests
{
    private const int SubjectCount = 6;

    private static Strategy NewStrategy() => new();

    [Test]
    public void DecideDay_Day1EmptyHistory_AllGo()
    {
        var strategy = NewStrategy();
        var history = new StudentHistory();

        var decisions = strategy.DecideDay(1, history);

        Assert.That(decisions, Has.Length.EqualTo(SubjectCount));
        Assert.That(decisions, Is.All.True);
    }

    [Test]
    public void DecideDay_FewZeroDays_AllGo()
    {
        var history = HistoryBuilder.AllDays(3, (_, _) => false);

        var strategy = NewStrategy();
        var decisions = strategy.DecideDay(4, history);

        Assert.That(decisions, Is.All.True,
            "После 3 дней нулей уверенности ещё нет, идём на всё");
    }

    [Test]
    public void DecideDay_ManyZeroDays_AllSkip()
    {
        var history = HistoryBuilder.AllDays(7, (_, _) => false);

        var strategy = NewStrategy();
        var decisions = strategy.DecideDay(8, history);

        Assert.That(decisions, Is.All.False,
            "После 15 дней нулей стратегия должна уверенно прогуливать");
    }

    [Test]
    public void DecideDay_ThresholdCrossesAroundDay7()
    {
        // До 6-го дня — go, с 7-го — skip (проверяем обе стороны порога)
        for (int totalDays = 3; totalDays <= 15; totalDays++)
        {
            var history = HistoryBuilder.AllDays(totalDays, (_, _) => false);
            var strategy = NewStrategy();
            var decisions = strategy.DecideDay(totalDays + 1, history);

            if (totalDays <= 5)
            {
                Assert.That(decisions, Is.All.True,
                    $"День {totalDays + 1}: рано прогуливать");
            }

            else if (totalDays >= 10)
            {
                Assert.That(decisions, Is.All.False,
                    $"День {totalDays + 1}: пора прогуливать");
            }
        }
    }

    [Test]
    public void DecideDay_RandomHistory_AllGo()
    {
        var rng = new Random(42);
        var history = HistoryBuilder.AllDays(30, (_, _) => rng.Next(2) == 1);

        var strategy = NewStrategy();
        var decisions = strategy.DecideDay(31, history);

        Assert.That(decisions, Is.All.True,
            "На случайной истории детерминированные гипотезы вымирают, " +
            "остаётся Random → прогуливать нельзя");
    }

    // ---------- Независимость предметов ----------

    [Test]
    public void DecideDay_SubjectIndependence()
    {
        // Calculus:      всегда 0 (детерминированное — прогуливать)
        // LinearAlgebra: всегда 1 (вчера был 1 → сегодня идём)
        // Остальные:     всегда 0 (прогуливать)
        const int N = 20;
        var history = new StudentHistory();
        for (int d = 1; d <= N; d++)
        {
            history.Record(d, Subject.Calculus,      true, false);
            history.Record(d, Subject.LinearAlgebra, true, true);
            history.Record(d, Subject.DiscreteMath,  true, false);
            history.Record(d, Subject.Programming,   true, false);
            history.Record(d, Subject.Physics,       true, false);
            history.Record(d, Subject.English,       true, false);
        }

        var strategy = NewStrategy();
        var decisions = strategy.DecideDay(N + 1, history);

        using (Assert.EnterMultipleScope())
        {
            Assert.That(decisions[(int)Subject.Calculus], Is.False,
                    "Calculus: всё нули — прогуливаем");
            Assert.That(decisions[(int)Subject.LinearAlgebra], Is.True,
                "LinearAlgebra: вчера был 1 — идём");
            Assert.That(decisions[(int)Subject.DiscreteMath], Is.False);
            Assert.That(decisions[(int)Subject.Programming], Is.False);
            Assert.That(decisions[(int)Subject.Physics], Is.False);
            Assert.That(decisions[(int)Subject.English], Is.False);
        }

    }

    // ---------- Идемпотентность ----------

    [Test]
    public void DecideDay_SameInputTwice_SameOutput()
    {
        var history = HistoryBuilder.AllDays(10, (_, _) => false);

        var strategy = NewStrategy();
        var first  = strategy.DecideDay(11, history);
        var second = strategy.DecideDay(11, history);

        Assert.That(second, Is.EqualTo(first),
            "Повторный вызов на том же дне не должен менять решение");
    }

    [Test]
    public void DecideDay_CatchesUpFromDay1()
    {
        var history = AllDays(20, (_, _) => false);

        var strategy = NewStrategy();
        strategy.DecideDay(1, history);
        var decisions = strategy.DecideDay(21, history);

        Assert.That(decisions, Is.All.False);
    }

    [Test]
    public void Name_IsNotEmpty()
    {
        var strategy = NewStrategy();
        Assert.That(strategy.Name, Is.Not.Null.And.Not.Empty);
    }

    internal static class HistoryBuilder
    {
        public static StudentHistory AllDays(
            int days,
            Func<int, Subject, bool> valueProvider)
        {
            var h = new StudentHistory();
            foreach (Subject s in Enum.GetValues<Subject>())
            {

                for (int d = 1; d <= days; d++)
                {

                    h.Record(d, s, true, valueProvider(d, s));
                }
            }

            return h;
        }
    }
}
