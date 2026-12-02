using System;

namespace FileEditorViewModel;

public interface IDispatcherService
{
    void Invoke(Action action);
}