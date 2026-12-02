using Lab4.Persistence.Repositories;
using Lab4.Student;
namespace Lab4.Core;

public sealed class SemesterLoopService(
    SemesterOrchestrator orchestrator,
    SessionService sessionService,
    IHostApplicationLifetime lifetime,
    IHistory history,
    ILogger<SemesterLoopService> logger) : BackgroundService
{
    protected override async Task ExecuteAsync(CancellationToken ct)
    {
        await sessionService.LoadSessionStateAsync(ct);
        await orchestrator.LoadHistoryAsync(sessionService.State, history, ct);

        while (!ct.IsCancellationRequested)
        {
            await orchestrator.RunDayAsync(ct);
            await sessionService.SaveSessionAsync(ct);
            var state = sessionService.State;
            PrintStatus(state);

            if (state.Finished)
            {
                logger.LogInformation("Семестр завершён: utility={U}, expelled={E}",
                    state.Utility, state.Expelled);
                lifetime.StopApplication();
                return;
            }

            await Task.Delay(TimeSpan.FromSeconds(0.5), ct);
        }
    }

    private static void PrintStatus(SemesterState state)
    {
        Console.WriteLine(
            $"Day {state.Day,3}: utility={state.Utility,6}, " +
            $"avg/day={state.AveragePerDay,6:F2}, skips={state.Skips}, " +
            $"expelled={state.Expelled}");
    }
}
