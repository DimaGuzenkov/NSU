using ATMCore.CashBox;

namespace ATMCoreTest;

public class CashBoxTest
{
    private const uint Capacity = 10;
    private const uint Count = 6;
    private CashBox _cashBox;

    [SetUp]
    public void Setup()
    {
        _cashBox = new CashBox(Capacity);
    }
    
    [Test]
    public void Withdraw_LessThenCount_CorrectlyWithdraw()
    {
        _cashBox.DepositCash(Capacity);
        Assert.Multiple(() =>
        {
            Assert.That(_cashBox.WithdrawCash(Count), Is.True);
            Assert.That(_cashBox, Has.Count.EqualTo(Capacity - Count));
        });
    }
    
    [Test]
    public void Withdraw_MoreThenCount_DontWithdraw()
    {
        _cashBox.DepositCash(Capacity);
        Assert.Multiple(() =>
        {
            Assert.That(_cashBox.WithdrawCash(Capacity + Count), Is.False);
            Assert.That(_cashBox, Has.Count.EqualTo(Capacity));
        });
    }

    [Test]
    public void Deposit_LessThenCapacity_CorrectlyDepositAndReturnZero()
    {
        Assert.Multiple(() =>
        {
            Assert.That(_cashBox.DepositCash(Count), Is.Zero);
            Assert.That(_cashBox, Has.Count.EqualTo(Count));
        });
    }
    
    [Test]
    public void Deposit_MoreThenCapacity_CorrectlyDepositAndReturnRemainder()
    {
        Assert.Multiple(() =>
        {
            Assert.That(_cashBox.DepositCash(Capacity + Count), Is.EqualTo(Count));
            Assert.That(_cashBox, Has.Count.EqualTo(Capacity));
        });
    }
}