using System.Numerics;

namespace FileEditorUI;

public class Program
{
    public static void Main(string[] args)
    {
        string s = "asdfs";
        byte[] bytes = System.Text.Encoding.UTF8.GetBytes(s);
        unsafe
        {
            fixed (byte* ptr = bytes)
            {
                Console.WriteLine(ptr[2] << 8 | ptr[1]);
                Console.WriteLine(*(short*)(ptr+1));
            }
        }
        Console.Write("Enter the source file path: ");
        var sourceFilePath = Console.ReadLine();
        if (!File.Exists(sourceFilePath))
        {
            Console.WriteLine("File does not exist: ${sourceFilePath}");
            return;
        }
        
        Console.Write("Enter the destination file path: ");
        var destinationFilePath = Console.ReadLine();
        if (destinationFilePath is null) return;
        try
        {
            File.Create(destinationFilePath).Close();
        }
        catch (Exception ex)
        {
            Console.WriteLine(ex.Message);
        }
        
        
    }
}

