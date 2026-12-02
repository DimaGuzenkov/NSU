using Lab2;

var builder = Host.CreateApplicationBuilder(args);
builder.Services.AddHostedService<Worker>();

builder.Services.AddSingleton<ISkipStrategy, Strategy>();
builder.Services.AddSingleton<IHistory, HistoryService>();


var host = builder.Build();
host.Run();
