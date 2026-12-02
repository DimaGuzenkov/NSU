namespace ATMCore;

public interface IAtm
{
    public bool TryWithdrawCash(uint amount, out Dictionary<uint, uint> cash);
    public bool TryDepositCash(in Dictionary<uint, uint> cash, out Dictionary<uint, uint> returnedAmounts);
    public Dictionary<uint, uint> GetStatus();
    public ulong Balance { get; }
}