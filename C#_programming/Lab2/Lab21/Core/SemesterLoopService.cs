using Lab21.Student;
namespace Lab21.Core;

public sealed class SemesterLoopService(
    SemesterOrchestrator orchestrator,
    SemesterState state,
    IHostApplicationLifetime lifetime,
    ILogger<SemesterLoopService> logger) : BackgroundService
{
    private readonly SemesterOrchestrator _orchestrator = orchestrator;
    private readonly SemesterState _state = state;
    private readonly IHostApplicationLifetime _lifetime = lifetime;
    private readonly ILogger<SemesterLoopService> _logger = logger;

    private static readonly TimeSpan DayInterval = TimeSpan.FromSeconds(0.1);

    protected override async Task ExecuteAsync(CancellationToken ct)
    {
        _logger.LogInformation("Семестр начался. Стратегия: {Name}", _orchestrator.GetType().Name);

        while (!ct.IsCancellationRequested)
        {
            bool continues = _orchestrator.RunDay();
            PrintStatus();

            if (!continues)
            {
                _logger.LogInformation("Семестр завершён за {Day} дней. Utility={Utility}",
                    _state.Day, _state.Utility);


                _lifetime.StopApplication();
                return;
            }

            try
            {
                await Task.Delay(DayInterval, ct);
            }
            catch (OperationCanceledException)
            {
                return;
            }
        }
    }

    private void PrintStatus()
    {
        Console.WriteLine(
            $"Day {_state.Day,3}: utility={_state.Utility,6}, " +
            $"avg/day={_state.AveragePerDay,6:F2}, skips={_state.Skips}, " +
            $"expelled={_state.Expelled}");
    }
}
