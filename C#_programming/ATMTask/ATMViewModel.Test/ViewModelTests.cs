using ATMCore;
using NSubstitute;

namespace ATMViewModel.Test
{
    [TestFixture]
    public class ViewModelTests
    {
        private IAtm _atmMock;
        private ViewModel _viewModel;
        private uint[] _nominals;

        [SetUp]
        public void Setup()
        {
            _nominals = new uint[] { 10, 50, 100, 200, 500, 1000, 2000, 5000 };
            _atmMock = Substitute.For<IAtm>();
            _viewModel = new ViewModel(_atmMock, _nominals);
        }

        [Test]
        public void Constructor_InitializesPropertiesCorrectly()
        {
            Assert.Multiple(() =>
            {
                Assert.That(_viewModel.Deposit, Is.Not.Null);
                Assert.That(_viewModel.Deposit, Has.Count.EqualTo(_nominals.Length));
                Assert.That(_viewModel.AtmStatus, Is.Empty);
                Assert.That(_viewModel.MoneyToTake, Is.Empty);
                Assert.That(_viewModel.StatusMessage, Is.EqualTo(string.Empty));
                Assert.That(_viewModel.WithdrawAmount, Is.EqualTo(0u));
            });
        }

        [Test]
        public void RefreshStatusCommand_UpdatesAtmStatusAndBalance()
        {
            var expectedStatus = new Dictionary<uint, uint>
            {
                { 100, 5 },
                { 500, 2 }
            };
            
            _atmMock.GetStatus().Returns(expectedStatus);
            _atmMock.Balance.Returns(1500u);

            _viewModel.RefreshStatusCommand.Execute(null);
            
            Assert.Multiple(() =>
            {
                Assert.That(_viewModel.AtmStatus, Is.EqualTo(expectedStatus));
                Assert.That(_viewModel.TotalBalance, Is.EqualTo(1500u));
                Assert.That(_viewModel.StatusMessage, Is.EqualTo("Статус обновлен"));
            });
        }

        [Test]
        public void WithdrawCommand_WithValidAmount_UpdatesMoneyToTake()
        {
            uint withdrawAmount = 500;
            var expectedCash = new Dictionary<uint, uint> { { 500, 1 } };
            
            _atmMock.TryWithdrawCash(withdrawAmount, out Arg.Any<Dictionary<uint, uint>>())
                .Returns(x =>
                {
                    x[1] = expectedCash;
                    return true;
                });

            _viewModel.WithdrawAmount = withdrawAmount;

            _viewModel.WithdrawCommand.Execute(null);
            
            Assert.Multiple(() =>
            {
                Assert.That(_viewModel.MoneyToTake, Is.EqualTo(expectedCash));
                Assert.That(_viewModel.StatusMessage, Is.EqualTo($"Успешно списано {withdrawAmount}р"));
                Assert.That(_viewModel.WithdrawAmount, Is.EqualTo(0u));
            });
        }

        [Test]
        public void WithdrawCommand_WithInvalidAmount_ShowsErrorMessage()
        {
            uint withdrawAmount = 1000;
            
            _atmMock.TryWithdrawCash(withdrawAmount, out Arg.Any<Dictionary<uint, uint>>())
                .Returns(x =>
                {
                    x[1] = new Dictionary<uint, uint>();
                    return false;
                });

            _viewModel.WithdrawAmount = withdrawAmount;

            _viewModel.WithdrawCommand.Execute(null);
            
            Assert.Multiple(() =>
            {
                Assert.That(_viewModel.MoneyToTake, Is.Empty);
                Assert.That(_viewModel.StatusMessage, Is.EqualTo($"Ошибка: не удалось списать {withdrawAmount}р"));
            });
        }

        [Test]
        public void TakeMoneyCommand_ClearsMoneyToTake()
        {
            var returnedAmounts = new Dictionary<uint, uint> { { 100, 2 } };
            
            _atmMock.When(x => x.TryDepositCash(Arg.Any<Dictionary<uint, uint>>(), out Arg.Any<Dictionary<uint, uint>>()))
                .Do(x => x[1] = returnedAmounts);

            _viewModel.DepositCommand.Execute(null);
            Assert.That(_viewModel.MoneyToTake, Is.EqualTo(returnedAmounts));
            
            _viewModel.TakeMoneyCommand.Execute(null);
            
            Assert.Multiple(() =>
            {
                Assert.That(_viewModel.MoneyToTake, Is.Empty);
                Assert.That(_viewModel.StatusMessage, Is.EqualTo("Деньги забраны"));
            });
        }

        [Test]
        public void DepositCommand_WithValidAmounts_UpdatesStatus()
        {
            var initialBalance = 1000u;
            
            foreach (var item in _viewModel.Deposit)
            {
                if (item.Nominal == 100) item.Count = 3;
                if (item.Nominal == 500) item.Count = 1;
            }

            _atmMock.Balance.Returns(initialBalance, initialBalance + 800);

            _viewModel.DepositCommand.Execute(null);

            Assert.That(_viewModel.StatusMessage, Is.EqualTo($"Внесено 800р"));
            
            foreach (var item in _viewModel.Deposit)
            {
                Assert.That(item, Has.Count.Zero);
            }
        }

        [Test]
        public void DepositCommand_WithReturnedAmounts_UpdatesMoneyToTake()
        {
            var returnedAmounts = new Dictionary<uint, uint> { { 50, 2 } };
            
            foreach (var item in _viewModel.Deposit)
            {
                if (item.Nominal == 50) item.Count = 2;
            }

            _atmMock.When(x => x.TryDepositCash(Arg.Any<Dictionary<uint, uint>>(), out Arg.Any<Dictionary<uint, uint>>()))
                .Do(x => x[1] = returnedAmounts);

            _viewModel.DepositCommand.Execute(null);

            Assert.That(_viewModel.MoneyToTake, Is.EqualTo(returnedAmounts));
        }

        [Test]
        public void PropertyChanged_IsRaisedForProperties()
        {
            var changedProperties = new List<string>();
            _viewModel.PropertyChanged += (_, args) =>
            {
                if (args.PropertyName != null) changedProperties.Add(args.PropertyName);
            };
            
            _viewModel.WithdrawAmount = 100;

            Assert.That(changedProperties, Does.Contain("WithdrawAmount"));
        }

        [Test]
        public void DepositItem_PropertyChanged_IsRaised()
        {
            var depositItem = new ViewModel.DepositItem { Nominal = 100 };
            var changedProperties = new List<string>();
            depositItem.PropertyChanged += (sender, args) =>
            {
                if (args.PropertyName != null) changedProperties.Add(args.PropertyName);
            };

            depositItem.Count = 5;

            Assert.That(changedProperties, Does.Contain("Count"));
        }
    }
}