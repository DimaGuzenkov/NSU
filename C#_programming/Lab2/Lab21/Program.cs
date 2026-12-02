using Lab21;
using Lab21.Core;
using Lab21.Teacher;
using Lab21.VisitCheckers;
using Lab21.Student;
using static Microsoft.Extensions.Hosting.Host;

var builder = CreateApplicationBuilder(args);

builder.Services.AddSingleton<Random>();
builder.Services.AddSingleton<ISkipStrategy, SimpleStrategy>();
builder.Services.AddSingleton<IHistory, HistoryService>();
builder.Services.AddSingleton<IStudentHistory, StudentHistory>();
builder.Services.AddSingleton<CheckerCreator>();
builder.Services.AddSingleton<TeacherFactory>();
builder.Services.AddSingleton<SemesterState>();
builder.Services.AddSingleton<SemesterOrchestrator>();
builder.Services.AddSingleton<SemesterLoopService>();
builder.Services.AddHostedService<SemesterLoopService>();

builder.Services.AddSingleton(sp => sp.GetRequiredService<TeacherFactory>().CreateAll());

var host = builder.Build();
host.Run();
