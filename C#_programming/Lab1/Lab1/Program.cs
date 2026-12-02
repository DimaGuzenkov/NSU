using System.IO.Pipelines;
using Lab1;
using Lab1.VisitCheckers;

int utility = 0;
int expelled = 0;
int skips = 0;
for (int i = 0; i < 100000; ++i)
{
    var result = iter();
    utility += result.Utility;
    if (result.Expelled) expelled++;
    skips += result.Skips;
}
Console.WriteLine($"Utility: {utility}");
Console.WriteLine($"Expelled: {expelled}");
Console.WriteLine($"Skips: {skips}");


static SemesterResult iter()
{
    var history = new HistoryService();
    var creator = new CheckerCreator();
    var teachers = new Teacher[6];
    for (int i = 0; i < 6; ++i)
    {
        teachers[i] = new Teacher((Subject)i, creator.Generate(), history);
    }
    var runner = new Runner(teachers, history);
    var strategy = new Strategy();
    var result = runner.Run(strategy);
    // if (result.Expelled)
    //     Console.WriteLine($"Rules: {string.Join(", ", teachers.Select(t => t.ToString()))}");
    return result;
}
