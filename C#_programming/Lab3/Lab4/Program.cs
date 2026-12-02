using Lab4;
using Lab4.Core;
using Lab4.Persistence;
using Lab4.Persistence.Repositories;
using Lab4.Student;
using Lab4.Teacher;
using Lab4.Teacher.Random;
using Lab4.VisitCheckers;
using Microsoft.EntityFrameworkCore;

var resume = AskUserWantsToResume();

var builder = Host.CreateApplicationBuilder(args);

var connectionString = builder.Configuration.GetConnectionString("Lab4Db")
    ?? throw new InvalidOperationException("ConnectionStrings:Lab4Db отсутствует");

builder.Services.AddDbContextFactory<LabDbContext>(opt =>
    opt.UseNpgsql(connectionString));

builder.Services.AddSingleton<ISessionRepository, SessionRepository>();
builder.Services.AddSingleton<ITeacherRepository, TeacherRepository>();
builder.Services.AddSingleton<IHistoryRepository, HistoryRepository>();

builder.Services.AddSingleton<SemesterState>();
builder.Services.AddSingleton<IStudentHistory, StudentHistory>();
builder.Services.AddSingleton<ISkipStrategy, Strategy>();
builder.Services.AddSingleton<IHistory, HistoryService>();
builder.Services.AddSingleton<Random>();
builder.Services.AddSingleton<CheckerCreator>();
builder.Services.AddSingleton<IReadOnlyList<ITeacher>>(sp =>
{
    var history = sp.GetRequiredService<IHistory>();
    var repo = sp.GetRequiredService<ITeacherRepository>();
    var creator = sp.GetRequiredService<CheckerCreator>();

    return [.. Enum.GetValues<Subject>().Select(subject => (ITeacher)new TeacherService(subject, history, repo, creator))];
});

builder.Services.AddSingleton(new StartupOptions
{
    ResumeIfPossible = resume
});

builder.Services.AddSingleton<SessionService>();
builder.Services.AddSingleton<SemesterOrchestrator>();
builder.Services.AddHostedService<SemesterLoopService>();

var host = builder.Build();

using (var scope = host.Services.CreateScope())
{
    var factory = scope.ServiceProvider.GetRequiredService<IDbContextFactory<LabDbContext>>();
    await using var db = await factory.CreateDbContextAsync();
    await db.Database.MigrateAsync();
}

await host.RunAsync();

static bool AskUserWantsToResume()
{
    while (true)
    {
        Console.WriteLine("(N) Новый семестр или (R) Продолжить?");
        var line = Console.ReadLine()?.Trim().ToUpperInvariant();
        if (line == "N") return false;
        if (line == "R") return true;
    }
}

static string AskStudentId()
{
    while (true)
    {
        Console.Write("Введите ID студента: ");
        var input = Console.ReadLine()?.Trim();
        if (!string.IsNullOrWhiteSpace(input)) return input;
    }
}
