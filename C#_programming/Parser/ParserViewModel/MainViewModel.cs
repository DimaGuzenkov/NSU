using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Input;
using Microsoft.Win32;
using ParserModel;
using System.Collections.ObjectModel;
using System.Linq;
using System.Windows.Documents;
using ParserModel.Antlr;
using Process = System.Diagnostics.Process;

namespace ParserViewModel
{
    public class MainViewModel : ObservableObject
    {
        private string _codeText = "";
        private string _currentFilePath = "";
        private string _statusMessage = "Готов";
        private double _editorFontSize = 14;
        private bool _isModified;
        private ObservableCollection<CodeError> _errors = new ObservableCollection<CodeError>();
        
        public bool IsModified
        {
            get => _isModified;
            set => SetField(ref _isModified, value);
        }

        public string CodeText
        {
            get => _codeText;
            set
            {
                if (SetField(ref _codeText, value))
                {
                    IsModified = true;
                }
            }
        }

        public ObservableCollection<CodeError> Errors
        {
            get => _errors;
            set => SetField(ref _errors, value);
        }

        public string StatusMessage
        {
            get => _statusMessage;
            set => SetField(ref _statusMessage, value);
        }

        public double EditorFontSize
        {
            get => _editorFontSize;
            private set => SetField(ref _editorFontSize, value);
        }

        public ICommand NewCommand { get; }
        public ICommand OpenCommand { get; }
        public ICommand SaveCommand { get; }
        public ICommand SaveAsCommand { get; }
        public ICommand RunCommand { get; }
        public ICommand OpenDocCommand { get; }
        public ICommand IncreaseFontCommand { get; }
        public ICommand DecreaseFontCommand { get; }
        public ICommand ClearCodeCommand { get; }
        public ICommand RunAntlrCommand { get; }

        public MainViewModel()
        {
            NewCommand = new RelayCommand(NewFile);
            OpenCommand = new RelayCommand(OpenFile);
            SaveCommand = new RelayCommand(SaveFile);
            SaveAsCommand = new RelayCommand(SaveAsFile);
            RunCommand = new RelayCommand(RunCode);
            OpenDocCommand = new RelayCommand<string>(OpenDocumentation);
            IncreaseFontCommand = new RelayCommand(IncreaseFont);
            DecreaseFontCommand = new RelayCommand(DecreaseFont);
            ClearCodeCommand = new RelayCommand(ClearCode);
            RunAntlrCommand = new RelayCommand(RunAntlrCode);
        }
        
        private bool CheckSaveBeforeAction()
        {
            if (!IsModified) return true;
            var result = MessageBox.Show("Сохранить изменения перед продолжением?", "Сохранение", 
                MessageBoxButton.YesNoCancel, MessageBoxImage.Question);
                
            switch (result)
            {
                case MessageBoxResult.Yes:
                    SaveFile();
                    return true;
                case MessageBoxResult.Cancel:
                    return false;
                default:
                    return true;
            }
        }
        
        private void NewFile()
        {
            if (!CheckSaveBeforeAction()) return;
            IsModified = false;
            CodeText = "";
            _currentFilePath = "";
            Errors.Clear();
            StatusMessage = "Создан новый файл";
        }

        private void OpenFile()
        {
            if (!CheckSaveBeforeAction()) return;
            
            var dialog = new OpenFileDialog();
            if (dialog.ShowDialog() == true)
            {
                try
                {
                    CodeText = File.ReadAllText(dialog.FileName);
                    _currentFilePath = dialog.FileName;
                    IsModified = false;
                    Errors.Clear();
                    StatusMessage = $"Загружен файл: {Path.GetFileName(dialog.FileName)}";
                }
                catch (Exception ex)
                {
                    StatusMessage = $"Ошибка загрузки: {ex.Message}";
                }
            }
        }

        private void SaveFile()
        {
            if (string.IsNullOrEmpty(_currentFilePath))
            {
                SaveAsFile();
                return;
            }
            
            try
            {
                File.WriteAllText(_currentFilePath, CodeText);
                StatusMessage = $"Файл сохранен: {Path.GetFileName(_currentFilePath)}";
                IsModified = false;
            }
            catch (Exception ex)
            {
                StatusMessage = $"Ошибка сохранения: {ex.Message}";
            }
        }

        private void SaveAsFile()
        {
            var dialog = new SaveFileDialog();
            if (dialog.ShowDialog() == true)
            {
                _currentFilePath = dialog.FileName;
                SaveFile();
            }
        }
        
        private void RunAntlrCode()
        {
            StatusMessage = "Анализ кода...";
            Errors.Clear();
            
            try
            {
                var strs = CodeText.Split(Environment.NewLine);
                for (var i = 0; i < strs.Length; ++i)
                {
                    if (strs[i].Length == 0) continue;
                    var errors = AntlrParser.Parse(strs[i]).OrderBy(err => err.Column).ToList();
                    foreach (var error in errors)
                    {
                        error.Line = i + 1;
                        error.ErrorCode = strs[i];
                        Errors.Add(error);
                    }
                }
                // var errors = AntlrParser.Parse(CodeText).OrderBy(err => err.Column).ToList();
                // foreach (var error in errors)
                // {
                //     Errors.Add(error);
                // }
                StatusMessage = Errors.Count == 0 ? "Анализ завершен. Ошибок не найдено." : $"Анализ завершен. Найдено ошибок: {Errors.Count}";
            }
            catch (Exception ex)
            {
                StatusMessage = $"Ошибка выполнения: {ex.Message}";
            }
        }

        private void RunCode()
        {
            StatusMessage = "Анализ кода...";
            Errors.Clear();
            
            try
            {
                var strs = CodeText.Split(Environment.NewLine);
                for (var i = 0; i < strs.Length; ++i)
                {
                    if (strs[i].Length == 0) continue;
                    var errors = Parser.Parse(strs[i]).OrderBy(err => err.Column).ToList();
                    foreach (var error in errors)
                    {
                        error.Line = i + 1;
                        Errors.Add(error);
                    }
                }
                
                StatusMessage = Errors.Count == 0 ? "Анализ завершен. Ошибок не найдено." : $"Анализ завершен. Найдено ошибок: {Errors.Count}";
            }
            catch (Exception ex)
            {
                StatusMessage = $"Ошибка выполнения: {ex.Message}";
            }
        }

        private void OpenDocumentation(string fileName)
        {
            var docPath = Path.Combine("C:\\Docs", fileName);
            if (File.Exists(docPath))
            {
                try
                {
                    Process.Start(new ProcessStartInfo
                    {
                        FileName = docPath,
                        UseShellExecute = true
                    });
                    StatusMessage = $"Открыта документация: {fileName}";
                }
                catch (Exception ex)
                {
                    StatusMessage = $"Ошибка открытия: {ex.Message}";
                }
            }
            else
            {
                StatusMessage = $"Файл документации не найден: {fileName}";
            }
        }

        private void IncreaseFont()
        {
            if (EditorFontSize < 40)
                EditorFontSize += 2;
        }

        private void DecreaseFont()
        {
            if (EditorFontSize > 8)
                EditorFontSize -= 2;
        }

        private void ClearCode()
        {
            CodeText = "";
            Errors.Clear();
            StatusMessage = "Код очищен";
        }
    }
}