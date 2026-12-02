using System;
using System.IO;
using Microsoft.Win32;

namespace FileEditorViewModel;

public class FileDialogService : IFileDialogService
{
    public string[] ShowOpenFileDialog(bool multiselect, string filter)
    {
        var dialog = new OpenFileDialog
        {
            Multiselect = multiselect,
            Filter = filter,
            CheckFileExists = true,
            CheckPathExists = true
        };

        return dialog.ShowDialog() == true ? dialog.FileNames : Array.Empty<string>();
    }

    public string ShowSaveFileDialog(string defaultFileName)
    {
        var dialog = new SaveFileDialog
        {
            ValidateNames = false,
            CheckFileExists = false,
            CheckPathExists = true,
            FileName = defaultFileName
        };

        return dialog.ShowDialog() == true ? Path.GetDirectoryName(dialog.FileName) ?? string.Empty : string.Empty;
    }
}