using System.Globalization;
using System.Windows.Data;

namespace ATMViewModel;

public class NominalToSumConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, CultureInfo culture)
    {
        if (value is KeyValuePair<uint, uint> item)
        {
            return item.Key * item.Value;
        }
        return 0;
    }

    public object ConvertBack(object value, Type targetType, object parameter, CultureInfo culture)
    {
        throw new NotImplementedException();
    }
}