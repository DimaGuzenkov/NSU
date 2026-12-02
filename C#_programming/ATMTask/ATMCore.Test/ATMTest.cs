using ATMCore;

namespace ATMCoreTest;

public class AtmTest
{
    private static readonly uint[] Nominals = new uint[]{10, 50, 100, 500, 1000, 5000};
    private IAtm _atm;
    private const uint Capacity = 10;

    [SetUp]
    public void Setup()
    {
        _atm = new Atm(Nominals, Capacity);
    }

    [Test]
    public void Deposit_CorrectAmounts_ReturnZero()
    {
        var amounts = new Dictionary<uint, uint>();
        foreach (var nominal in Nominals)
        {
            amounts[nominal] = Capacity / 2;
        }
        
        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryDepositCash(amounts, out var returnedAmounts), Is.True);
            Assert.That(returnedAmounts, Is.Empty);
        });
    }

    [Test]
    public void Deposit_BigAmounts_ReturnRemainder()
    {
        var amounts = new Dictionary<uint, uint>();
        var moneyBack = new Dictionary<uint, uint>();
        foreach (var nominal in Nominals)
        {
            amounts[nominal] = Capacity + 1;
            moneyBack[nominal] = 1;
        }

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryDepositCash(amounts, out var returnedAmounts), Is.True);
            Assert.That(returnedAmounts, Is.EqualTo(moneyBack));
        });
    }
    
    [Test]
    public void Deposit_IncorrectAmounts_ReturnIncorrectCash()
    {
        uint newNominal = 200;
        
        var amounts = new Dictionary<uint, uint>();
        var moneyBack = new Dictionary<uint, uint> { {newNominal, 1} };
        foreach (var nominal in Nominals)
        {
            amounts[nominal] = Capacity;
        }
        amounts[newNominal] = 1;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryDepositCash(amounts, out var returnedAmounts), Is.True);
            Assert.That(returnedAmounts, Is.EqualTo(moneyBack));
        });
    }

    [Test]
    public void GetStatus_ReturnNominalsAndCounts()
    {
        var amounts = new Dictionary<uint, uint>();
        foreach (var nominal in Nominals)
        {
            amounts[nominal] = Capacity / 2;
        }

        _atm.TryDepositCash(amounts, out _);
        
        Assert.That(_atm.GetStatus(), Is.EqualTo(amounts));
    }

    [Test]
    public void Withdraw_MoneyBackIsNotEmpty_ReturnFalse()
    {
        var amounts = new Dictionary<uint, uint>{ {150, 1} };
        _atm.TryDepositCash(amounts, out _);
        Assert.That(_atm.TryWithdrawCash(100, out _), Is.False);
    }
    
    [Test]
    public void Withdraw_ExactAmount_ReturnsCorrectCash()
    {
        var deposit = new Dictionary<uint, uint>();
        uint amount = 0;
        var returnedCash = new Dictionary<uint, uint>();
        foreach (var nominal in Nominals)
        {
            deposit[nominal] = Capacity;
            amount += nominal;
            returnedCash[nominal] = 1;
        }
        _atm.TryDepositCash(deposit,  out _);
        
        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount, out var cash), Is.True);
            Assert.That(cash, Is.EqualTo(returnedCash));
        });
    }

    [Test]
    public void Withdraw_AmountWithLimitedNotes_ReturnsOptimalCash()
    {
        var deposit = new Dictionary<uint, uint>
        {
            {5000, 1},
            {1000, 3},
            {500, 1},
            {100, 5},
            {50, 10},
            {10, 10}
        };
        _atm.TryDepositCash(deposit, out _);

        var returnedCash = new Dictionary<uint, uint>
        {
            {1000, 3}, {500, 1}, {100, 1}, {50, 1}
        };
        uint amount = 3650;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount, out var cash), Is.True);
            Assert.That(cash, Is.EqualTo(returnedCash));
        });
    }

    [Test]
    public void Withdraw_AmountTooLarge_ReturnsFailure()
    {
        var deposit = new Dictionary<uint, uint>
        {
            {100, 5}
        };
        _atm.TryDepositCash(deposit, out _);

        uint amount = 1000;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount, out var cash), Is.False);
            Assert.That(cash, Is.Empty);
        });
    }

    [Test]
    public void Withdraw_AmountNotMultipleOfMinNote_ReturnsFailure()
    {
        var deposit = new Dictionary<uint, uint>
        {
            {100, 10}, {50, 10}
        };
        _atm.TryDepositCash(deposit, out _);

        uint amount = 125;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount, out var cash), Is.False);
            Assert.That(cash, Is.Empty);
        });
    }

    [Test]
    public void Withdraw_AfterWithdrawal_StatusUpdatedCorrectly()
    {
        var deposit = new Dictionary<uint, uint>
        {
            {1000, 5}, {500, 5}, {100, 5}
        };
        _atm.TryDepositCash(deposit, out _);

        var newStatus = new Dictionary<uint, uint>
        {
            {5000, 0}, {1000, 3}, {500, 4}, {100, 3}, {50, 0}, {10, 0}
        };
        uint amount = 2700;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount, out _), Is.True);
            Assert.That(_atm.GetStatus(), Is.EqualTo(newStatus));
        });
    }

    [Test]
    public void Withdraw_MultipleWithdrawals_CorrectBehavior()
    {
        var deposit = new Dictionary<uint, uint>
        {
            {1000, 10},
            {500, 10},
            {100, 10}
        };
        _atm.TryDepositCash(deposit, out _);

        var newStatus = new Dictionary<uint, uint>
        {
            {5000, 0}, { 1000, 7 }, { 500, 9 }, { 100, 7 }, {50, 0}, {10, 0}
        };
        
        uint amount1 = 1500;
        uint amount2 = 2300;

        Assert.Multiple(() =>
        {
            Assert.That(_atm.TryWithdrawCash(amount1, out _), Is.True);
            Assert.That(_atm.TryWithdrawCash(amount2, out _), Is.True);
            Assert.That(_atm.GetStatus(), Is.EqualTo(newStatus));
        });
    }
}