using System;
using System.Collections.Generic;
using System.Collections.ObjectModel;
using System.ComponentModel;
using System.IO;
using System.Linq;
using System.Runtime.CompilerServices;
using System.Threading.Tasks;
using System.Windows.Input;
using FileEditorModel;

namespace FileEditorViewModel;

public sealed class ViewModel : INotifyPropertyChanged
{
    private readonly IDispatcherService _dispatcherService;
    private readonly IFileDialogService _fileDialogService;
    
    private bool _processing;
    private string _outputDirectory = string.Empty;
    private FileContext? _selectedFile;
    private int _deleteWordLength;

    private const int BufferSize = 32;
    
    public int MaxRemovingWordLength => BufferSize - 1;

    public int DeleteWordLength
    {
        get => _deleteWordLength;
        set
        {
            _deleteWordLength = value;
            OnPropertyChanged();
        }
    }
    public bool DeletePunctuation { get; set; }

    public FileContext? SelectedFile
    {
        get => _selectedFile;
        set
        {
            _selectedFile = value;
            OnPropertyChanged();
        }
    }

    public string OutputDirectory
    {
        get => _outputDirectory;
        private set
        {
            _outputDirectory = value;
            OnPropertyChanged();
        }
    }

    public ViewModel(IFileDialogService fileDialogService, IDispatcherService dispatcherService)
    {
        _fileDialogService = fileDialogService;
        _dispatcherService = dispatcherService;
        
        AddFilesCommand = new RelayCommand(_ => AddFile());
        
        RemoveFileCommand = new RelayCommand(obj =>
            {
                if (obj is FileContext file) Files.Remove(file);
            }, 
            _ => Files.Count > 0 && !_processing);
        
        ChoiceDirectoryCommand = new RelayCommand(_ => ChoiceDirectory());
        
        ProcessFilesCommand = new RelayCommand(async _ => await ProcessFilesAsync(), 
            _ => Directory.Exists(OutputDirectory) && Files.Count > 0 && !_processing);
    }

    public ViewModel() : this(new FileDialogService(), new DispatcherService())
    {
    }

    public ObservableCollection<FileContext> Files { get; } = new();

    public ICommand AddFilesCommand { get; }
    public ICommand RemoveFileCommand { get; }
    public ICommand ChoiceDirectoryCommand { get; }
    public ICommand ProcessFilesCommand { get; }

    private void AddFile()
    {
        var fileNames = _fileDialogService.ShowOpenFileDialog(
            true,
            "Text files (*.txt)|*.txt|All files (*.*)|*.*");
        
        foreach (var filename in fileNames)
        {
            if (Files.All(obj => obj.InputPath != filename))
            {
                var outputName = Path.GetFileNameWithoutExtension(filename) + "_processed" + Path.GetExtension(filename);
                Files.Add(new FileContext {InputPath = filename, OutputPath = outputName});
            }
        }
    }

    private void ChoiceDirectory()
    {
        var directory = _fileDialogService.ShowSaveFileDialog("Folder Selection");
        if (!string.IsNullOrEmpty(directory))
        {
            OutputDirectory = directory;
        }
    }

    private async Task ProcessFilesAsync()
    {
        _processing = true;
        
        try
        {
            var tasks = new List<Task>();
                
            foreach (var file in Files)
            {
                var currentFile = file;
                var editor = new FileEditor(BufferSize);
                    
                editor.ProgressChanged += (s, e) =>
                {
                    _dispatcherService.Invoke(() => 
                        currentFile.Progress = e.Progress);
                };
                    
                tasks.Add(ProcessFileAsync(editor, currentFile));
            }
                
            await Task.WhenAll(tasks);
        }
        finally
        {
            _processing = false;
        }
    }

    private async Task ProcessFileAsync(FileEditor editor, FileContext file)
    {
        try
        {
            _dispatcherService.Invoke(() => file.Status = "Processing");
                
            await editor.Process(
                file.InputPath, 
                Path.Combine(OutputDirectory, file.OutputPath), 
                DeleteWordLength, 
                DeletePunctuation);
                
            _dispatcherService.Invoke(() => file.Status = "Success");
        }
        catch (Exception ex)
        {
            _dispatcherService.Invoke(() => 
            {
                file.Status = $"Failed: {ex.Message}";
                file.Progress = 0;
            });
        }
    }

    public event PropertyChangedEventHandler? PropertyChanged;

    private void OnPropertyChanged([CallerMemberName] string? propertyName = null)
    {
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
    }

    public sealed class FileContext : INotifyPropertyChanged
    {
        private readonly string _inputPath = string.Empty;
        private string _outputPath = string.Empty;
        private int _progress;
        private string _status = string.Empty;

        public string InputPath
        {
            get => _inputPath;
            init
            {
                _inputPath = value;
                OnPropertyChanged();
            }
        }

        public string OutputPath
        {
            get => _outputPath;
            set
            {
                _outputPath = value;
                OnPropertyChanged();
            }
        }

        public int Progress
        {
            get => _progress;
            set
            {
                _progress = value;
                OnPropertyChanged();
            }
        }

        public string Status
        {
            get => _status;
            set
            {
                _status = value;
                OnPropertyChanged();
            }
        }
        
        public event PropertyChangedEventHandler? PropertyChanged;

        private void OnPropertyChanged([CallerMemberName] string? propertyName = null)
        {
            PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(propertyName));
        }
    }
}