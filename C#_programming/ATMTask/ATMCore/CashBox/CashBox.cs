namespace ATMCore.CashBox;

public class CashBox
{
    private uint Capacity { get; }
    public uint Count { get; private set; }

    public CashBox(uint capacity)
    {
        Capacity = capacity;
    }

    public bool WithdrawCash(uint count)
    {
        if (count >= Count) return false;
        Count -= count;
        return true;
    }

    public uint DepositCash(uint count)
    {
        uint returnedCash = 0;
        if (count + Count >= Capacity)
        {
            returnedCash = count - (Capacity - Count);
            count -= returnedCash;
        }
        Count += count;
        return returnedCash;
    }
}