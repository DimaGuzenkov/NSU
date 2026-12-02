using System.Collections.ObjectModel;
using System.ComponentModel;
using System.Runtime.CompilerServices;
using System.Windows.Input;
using ATMCore;

namespace ATMViewModel;

public sealed class ViewModel : INotifyPropertyChanged
{
    private readonly IAtm _atm;

    private Dictionary<uint, uint> _atmStatus = new  ();
    private Dictionary<uint, uint> _moneyToTake = new ();
    private uint _withdrawAmount;
    private string _statusMessage = string.Empty;
    
    public Dictionary<uint, uint> AtmStatus
    {
        get => _atmStatus;
        private set
        {
            _atmStatus = value;
            OnPropertyChanged();
        }
    }
    
    public Dictionary<uint, uint> MoneyToTake
    {
        get => _moneyToTake;
        private set
        {
            _moneyToTake = value;
            OnPropertyChanged();
        }
    }

    public ObservableCollection<DepositItem> Deposit { get; }

    public string StatusMessage
    {
        get => _statusMessage;
        private set
        {
            _statusMessage = value;
            OnPropertyChanged();
        }
    }

    public ulong TotalBalance => _atm.Balance;

    public uint WithdrawAmount
    {
        get => _withdrawAmount;
        set
        {
            _withdrawAmount = value;
            OnPropertyChanged();
        }
    }

    public ViewModel(IAtm atm, uint[] nominals)
    {
        _atm = atm;

        Deposit = new ObservableCollection<DepositItem>();
        foreach (var nominal in nominals)
        {
            Deposit.Add(new DepositItem { Nominal = nominal, Count = 0 });
        }
        
        RefreshStatusCommand = new RelayCommand(_ => RefreshStatus());
        WithdrawCommand = new RelayCommand(_ => WithdrawCash());
        TakeMoneyCommand = new RelayCommand(_ => TakeMoney(), _ => MoneyToTake.Count > 0);
        DepositCommand = new RelayCommand(_ => DepositCash());
    }

    public ViewModel() : this(
        new Atm(new uint[] {10,50,100,200,500,1000,2000,5000}, 100), 
        new uint[] {10,50,100,200,500,1000,2000,5000})
    {
    }

    public ICommand DepositCommand { get; }
    public ICommand WithdrawCommand { get; }
    public ICommand TakeMoneyCommand { get; }
    public ICommand RefreshStatusCommand { get; }
    
    private void RefreshStatus()
    {
        AtmStatus = _atm.GetStatus();
        StatusMessage = "Статус обновлен";
        OnPropertyChanged(nameof(TotalBalance));
    }

    private void WithdrawCash()
    {
        if (_atm.TryWithdrawCash(WithdrawAmount, out var cash))
        {
            MoneyToTake = cash;
            StatusMessage = $"Успешно списано {WithdrawAmount}р";
        }
        else
        {
            StatusMessage = $"Ошибка: не удалось списать {WithdrawAmount}р";
        }
        WithdrawAmount = 0;
    }
    
    private void TakeMoney()
    {
        MoneyToTake = new Dictionary<uint, uint>();
        StatusMessage = "Деньги забраны";
    }

    private void DepositCash()
    {
        var amounts = Deposit.ToDictionary(item => item.Nominal, item => item.Count);
        foreach (var item in Deposit)
        {
            item.Count = 0;
        }

        var balance = TotalBalance;
        _atm.TryDepositCash(amounts, out var returnedAmounts);
        StatusMessage = $"Внесено {TotalBalance - balance}р";
        MoneyToTake = returnedAmounts;
    }

    public event PropertyChangedEventHandler? PropertyChanged;

    private void OnPropertyChanged([CallerMemberName] string propertyName = "")
    {
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
    }

    public sealed class DepositItem : INotifyPropertyChanged
    {
        private readonly uint _nominal;
        private uint _count;

        public uint Nominal
        {
            get => _nominal;
            init
            {
                _nominal = value;
                OnPropertyChanged();
            }
        }

        public uint Count
        {
            get => _count;
            set
            {
                _count = value;
                OnPropertyChanged();
            }
        }

        public event PropertyChangedEventHandler? PropertyChanged;

        private void OnPropertyChanged([CallerMemberName] string propertyName = "")
        {
            PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
        }
    }
}