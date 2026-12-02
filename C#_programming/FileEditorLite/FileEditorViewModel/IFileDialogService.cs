namespace FileEditorViewModel;

public interface IFileDialogService
{
    string[] ShowOpenFileDialog(bool multiselect, string filter);
    string ShowSaveFileDialog(string defaultFileName);
}