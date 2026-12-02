using System.Text;
using FileEditorModel;

namespace TextEditorModel.Test;

[TestFixture]
public class Tests
{
    private const string TestDir = "TestData";
    private const string InputFile = "input.txt";
    private const string OutputFile = "output.txt";
    private FileEditor _editor;
    private int _bufferSize = 10;
    
    [SetUp]
    public void Setup()
    {
        Directory.CreateDirectory(TestDir);
        _editor = new FileEditor(_bufferSize);
    }
    
    [TearDown]
    public void Cleanup()
    {
        if (Directory.Exists(TestDir))
        {
            Directory.Delete(TestDir, true);
        }
    }

    [Test]
    public async Task Process_RemovesShortWords_KeepsLongWords()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "a ab abc abcd abcde");
        
        await _editor.Process(inputPath, outputPath, 3, false);
        var result = await File.ReadAllTextAsync(outputPath);
        
        Assert.That(result, Is.EqualTo("  abc abcd abcde"));
    }
    
    [Test]
    public async Task Process_RemovesPunctuationAndShortWords()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "Hello, world! How's it going?");
        
        await _editor.Process(inputPath, outputPath, 2, true);
        var result = await File.ReadAllTextAsync(outputPath);
        
        Assert.That(result, Is.EqualTo("Hello world How it going"));
    }

    [Test]
    public async Task Process_LargeFile_HandlesCorrectly()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
            
        var sb = new StringBuilder();
        for (int i = 0; i < 100000; i++)
            sb.Append("test ");
        await File.WriteAllTextAsync(inputPath, sb.ToString());
        
        await _editor.Process(inputPath, outputPath, 3, false);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result.Trim(), Is.EqualTo(sb.ToString().Trim()));
    }
    
    [Test]
    public async Task Process_LargeFileWithPunctuation_RemovesShortWordsAndPunctuation()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
            
        var inputSb = new StringBuilder();
        var expectedSb = new StringBuilder();
        for (int i = 0; i < 100000; i++)
        {
            inputSb.Append("test - tee ");
            expectedSb.Append("test   ");
        }
        await File.WriteAllTextAsync(inputPath, inputSb.ToString());
        
        await _editor.Process(inputPath, outputPath, 4, true);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result.Trim(), Is.EqualTo(expectedSb.ToString().Trim()));
    }

    [Test]
    public async Task Process_EmptyFile_ReturnsEmptyFile()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "");
        
        await _editor.Process(inputPath, outputPath, 3, true);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo(""));
    }

    [Test]
    public async Task Process_OnlyPunctuation_RemovesAllPunctuation()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, ".,!?;:");
        
        await _editor.Process(inputPath, outputPath, 1, true);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo(""));
    }

    [Test]
    public async Task Process_OnlyShortWords_RemovesAllWords()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "a b c d e f");
        
        await _editor.Process(inputPath, outputPath, 2, false);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo("     "));
    }

    [Test]
    public async Task Process_MixedContent_CorrectlyProcesses()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "a, bc! def? ghij. klmno...");
        
        await _editor.Process(inputPath, outputPath, 3, true);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo("  def ghij klmno"));
    }

    [Test]
    public async Task Process_WordBoundaries_HandlesCorrectly()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        await File.WriteAllTextAsync(inputPath, "word1,word2;word3.word4");
        
        await _editor.Process(inputPath, outputPath, 5, true);
        
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo("word1word2word3word4"));
    }

    [Test]
    public void Process_DeleteWordLengthOutOfRange_ArgumentOutOfRangeException()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        Assert.Multiple(() =>
        {
            Assert.That(() => _editor.Process(inputPath, outputPath, -1, true), Throws.TypeOf<ArgumentOutOfRangeException>());
            Assert.That(() => _editor.Process(inputPath, outputPath, 1000000, true), Throws.TypeOf<ArgumentOutOfRangeException>());
        });
    }

    [Test]
    public async Task Process_OneBigWord_CopyAllWord()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        var text = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        await File.WriteAllTextAsync(inputPath, text);
        await _editor.Process(inputPath, outputPath, 3, true);
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo(text));
    }

    [Test]
    public async Task Process_AnyAsyncFiles_ProcessCorrectly()
    {
        var count = 10;
        var inputPaths = new string[count];
        var outputPaths = new string[count];
        var tasks = new Task[count];
        var text = "a, bc! def? ghij. klmno...";
        for (int i = 0; i < count; i++)
        {
            inputPaths[i] = Path.Combine(TestDir, i + InputFile);
            outputPaths[i] = Path.Combine(TestDir, i + OutputFile);
            await File.WriteAllTextAsync(inputPaths[i], text);
        }
        for (int i = 0; i < count; i++)
        {
            var inputPath = inputPaths[i];
            var outputPath = outputPaths[i];
            tasks[i] = Task.Run(async () => await _editor.Process(inputPath, outputPath, 3, true));
        }
        await Task.WhenAll(tasks);
        for (var i = 0; i < count; i++)
        {
            var result = await File.ReadAllTextAsync(outputPaths[i]);
            Assert.That(result, Is.EqualTo("  def ghij klmno"));
        }
    }
    
    [Test]
    public async Task Process_WithProgress_ProgressIsOneHundred()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        var text = "a, bc! def? ghij. klmno...привет";
        await File.WriteAllTextAsync(inputPath, text);
        var p = 0;
        _editor.ProgressChanged += (s, e) =>
        {
            p = e.Progress;
        };
        await _editor.Process(inputPath, outputPath, 3, true);
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.Multiple(() =>
        {
            Assert.That(result, Is.EqualTo("  def ghij klmnoпривет"));
            Assert.That(p, Is.EqualTo(100));
        });
    }
    
    [Test]
    public async Task Process_WithCustomPunctuation_ProcessCorrectly()
    {
        var inputPath = Path.Combine(TestDir, InputFile);
        var outputPath = Path.Combine(TestDir, OutputFile);
        var text = "a, bc! def? ghij. klmno...";
        await File.WriteAllTextAsync(inputPath, text);
        var editor = new FileEditor(_bufferSize, null, c => c == '.');
        await editor.Process(inputPath, outputPath, 3, true);
        var result = await File.ReadAllTextAsync(outputPath);
        Assert.That(result, Is.EqualTo(" bc! def? ghij klmno"));
    }
}