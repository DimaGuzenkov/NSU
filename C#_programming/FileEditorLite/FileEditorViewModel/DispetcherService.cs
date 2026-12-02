using System;
using System.Windows;

namespace FileEditorViewModel;

public class DispatcherService : IDispatcherService
{
    public void Invoke(Action action)
    {
        Application.Current.Dispatcher.Invoke(action);
    }
}