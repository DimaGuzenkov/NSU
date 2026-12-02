namespace FileEditorModel;

public class FileEditor
{
    private readonly int _bufferSize;
    private readonly Func<char, bool> _isSeparator;
    private readonly Func<char, bool> _isPunctuation;
    
    public event EventHandler<ProgressEventArgs>? ProgressChanged;

    public FileEditor(int bufferSize = 4096, Func<char, bool>? isSeparator = null, Func<char, bool>? isPunctuation = null)
    {
        _isSeparator = isSeparator ?? char.IsWhiteSpace;
        _isPunctuation = isPunctuation ?? char.IsPunctuation;
        
        if (bufferSize <= 0)
            throw new ArgumentOutOfRangeException(nameof(bufferSize));
        
        _bufferSize = bufferSize;
    }
    
    public async Task Process(string inputPath, string outputPath, int deleteWordLength, bool deletePunctuation)
    {
        if (deleteWordLength < 0 || deleteWordLength >= _bufferSize)
        {
            throw new ArgumentOutOfRangeException(nameof(deleteWordLength));
        }

        if (!File.Exists(inputPath))
        {
            throw new FileNotFoundException("File not found", inputPath);
        }

        if (!Directory.Exists(Path.GetDirectoryName(outputPath)))
        {
            throw new DirectoryNotFoundException("Directory not found: " + Path.GetDirectoryName(outputPath));
        }
        
        var fileSize = new FileInfo(inputPath).Length;
        var fileProcessed = 0;
        
        var buf = new char[_bufferSize];
        var curWordLength = 0;
        var copyWordFlag = false;  // for separated by buffer words, that exactly should be copied
        
        using var reader = new StreamReader(inputPath);
        using var writer = new StreamWriter(outputPath);
        
        while (!reader.EndOfStream)
        {
            var readCount = await reader.ReadAsync(buf, curWordLength, buf.Length - curWordLength);
            var deletedLength = 0;
            var curSize = readCount + curWordLength;
            fileProcessed += readCount;
            
            for (var i = curWordLength; i < curSize; i++)
            {
                if (_isSeparator(buf[i]) || _isPunctuation(buf[i]))
                {
                    if (curWordLength < deleteWordLength && !copyWordFlag) deletedLength += curWordLength;
                    curWordLength = 0;
                    copyWordFlag = false;
                }
                else curWordLength++;

                if (deletedLength != 0)
                    buf[i - deletedLength] = buf[i];
                
                if (deletePunctuation && _isPunctuation(buf[i])) deletedLength++;
                if (!char.IsAscii(buf[i])) fileProcessed++;
            }

            if (curWordLength >= deleteWordLength)
            {
                copyWordFlag = true;
                curWordLength = 0;
            }
            curSize -= curWordLength + deletedLength;
            
            await writer.WriteAsync(buf, 0, curSize);
            
            for (var i = 0; i < curWordLength; i++)
            {
                buf[i] = buf[curSize + i];
            }
            
            ProgressChanged?.Invoke(this, new ProgressEventArgs((int)(fileProcessed * 100 / fileSize)));
        }
    }
    
    public class ProgressEventArgs : EventArgs
    {
        public int Progress { get; }
        
        public ProgressEventArgs(int progress)
        {
            Progress = progress;
        }
    }
}