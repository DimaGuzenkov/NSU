using System;
using System.Globalization;
using System.IO;
using System.Windows.Data;

namespace FileEditorViewModel;

public class OutputFileNameConvert : IValueConverter
{
    public object? Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        var path = string.Empty;
        if (parameter is string dir && value is ViewModel.FileContext cxt)
        {
            if (dir == string.Empty) dir = Path.GetDirectoryName(cxt.InputPath) ?? string.Empty;
            Path.Combine(dir, Path.GetFileNameWithoutExtension(cxt.InputPath) + "_processed" + Path.GetExtension(cxt.InputPath));
        }

        return path;
    }

    public object? ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        throw new NotImplementedException();
    }
}