namespace ATMCore;

public class Atm: IAtm
{
    private readonly Dictionary<uint, CashBox.CashBox> _cashBoxes = new Dictionary<uint, CashBox.CashBox>();
    
    private readonly uint[] _nominals;

    public ulong Balance { get; private set; }
    public Atm(uint[] nominals, uint capacity)
    {
        foreach (var nominal in nominals)
        {
            _cashBoxes.Add(nominal, new CashBox.CashBox(capacity));
        }
        _nominals = nominals;
        Array.Sort(_nominals);
        Array.Reverse(_nominals);
    }

    public bool TryWithdrawCash(uint amount, out Dictionary<uint, uint> cash)
    {
        cash = new Dictionary<uint, uint>();
        
        if (amount > Balance) return false;
        
        if (!TryFindOptimalNominals(amount, out var nominals))
            return false;
        
        try
        {
            for (var i = amount; i > 0;)
            {
                _cashBoxes[nominals[i].Item1].WithdrawCash(nominals[i].Item2);
                if (!cash.TryAdd(nominals[i].Item1, nominals[i].Item2))
                {
                    cash[nominals[i].Item1] += nominals[i].Item2;
                }

                i -= nominals[i].Item1 * nominals[i].Item2;
            }
            
            return true;
        }
        catch (Exception)
        {
            return false;
        }
    }

    private bool TryFindOptimalNominals(uint amount, out Tuple<uint, uint>[] nominals)
    {
        try
        {
            nominals = new Tuple<uint, uint>[amount + 1];
            var dp = new uint[amount + 1];
        
            for (int i = 1; i < amount + 1; i++)
            {
                dp[i] = uint.MaxValue;
            }
            
            foreach (var nominal in _nominals)
            {
                var count = _cashBoxes[nominal].Count;
                for (uint group = 1; count > 0; group *= 2)
                {
                    if (count < group) group = count;
                    count -= group;

                    var groupValue = group * nominal;
                    for (var s = amount; s >= groupValue; s--)
                    {
                        if (dp[s - groupValue] == uint.MaxValue || dp[s - groupValue] + group >= dp[s])
                            continue;

                        dp[s] = dp[s - groupValue] + group;
                        nominals[s] = new Tuple<uint, uint>(nominal, group);

                        if (s == amount) return true;
                    }
                }
            }

            if (dp[amount] != uint.MaxValue) Balance -= amount;
            return dp[amount] != uint.MaxValue;
        }
        catch (Exception)
        {
            nominals = Array.Empty<Tuple<uint, uint>>();
            return false;
        }
        
    }

    public bool TryDepositCash(in Dictionary<uint, uint> amounts, out Dictionary<uint, uint> returnedAmounts)
    {
        returnedAmounts = new Dictionary<uint, uint>(amounts);
        try
        {
            foreach (var amount in amounts)
            {
                if (!_cashBoxes.TryGetValue(amount.Key, out var cashBox)) continue;

                var returnedCash = cashBox.DepositCash(amount.Value);
                Balance += amount.Key * (amount.Value - returnedCash);
                
                if (returnedCash == 0)
                {
                    returnedAmounts.Remove(amount.Key);
                }
                else
                {
                    returnedAmounts[amount.Key] = returnedCash;
                }
            }

            return true;
        }
        catch (Exception)
        {
            return false;
        }
        
    }

    public Dictionary<uint, uint> GetStatus()
    {
        var status = new Dictionary<uint, uint>();
        foreach (var cashBox in _cashBoxes)
        {
            status[cashBox.Key] = cashBox.Value.Count;
        }
        return status;
    }
}