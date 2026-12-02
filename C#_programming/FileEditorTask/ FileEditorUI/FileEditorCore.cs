using System.IO.MemoryMappedFiles;
using static Utf8SymbolUtilities.Utf8SymbolsTools;
using static FileEditorUI.TextProcesser;

namespace FileEditorUI;

public class FileEditorCore
{
    private const int BlockSize = 0x0400_0000; //64 Mb
    private const int Offset = 4;
    
    private readonly bool _isPunctuationDelete;
    private readonly int _deleteWordLength;
    
    // private Span<byte> _buffer;

    public FileEditorCore(int deleteWordLength, bool isPunctuationDelete)
    {
        _deleteWordLength = deleteWordLength;
        _isPunctuationDelete = isPunctuationDelete;
    }
    
    public void ProcessFile(string sourceFilePath, string destinationFilePath)
    {
        using var mmfIn = MemoryMappedFile.CreateFromFile(sourceFilePath, FileMode.Open);
        var fileSize = new FileInfo(sourceFilePath).Length;
        using var mmfOut = MemoryMappedFile.CreateFromFile(destinationFilePath, FileMode.Create, null, fileSize);

        long inStart = 0;
        long outStart = 0;
        for (; inStart < fileSize; inStart += BlockSize)
        {
            using var accessorIn = mmfIn.CreateViewAccessor(inStart, BlockSize, MemoryMappedFileAccess.Read);
            using var accessorOut = mmfOut.CreateViewAccessor(outStart, BlockSize, MemoryMappedFileAccess.Write);
            unsafe
            {
                byte* src = null;
                byte* dst = null;
                accessorIn.SafeMemoryMappedViewHandle.AcquirePointer(ref src);
                accessorOut.SafeMemoryMappedViewHandle.AcquirePointer(ref dst);
                try
                {
                    src += accessorIn.PointerOffset;
                    dst += accessorOut.PointerOffset;

                    var input = new ReadOnlySpan<byte>(src, BlockSize);
                    var output = new Span<byte>(dst, BlockSize);
                    
                    outStart += ProcessSpan(input, output);
                }
                finally
                {
                    accessorIn.SafeMemoryMappedViewHandle.ReleasePointer();
                    accessorOut.SafeMemoryMappedViewHandle.ReleasePointer();
                }
            }
        }
        
    }

    private int ProcessBlock(MemoryMappedFile mmfIn, MemoryMappedFile mmfOut)
    {
        return 0;
    }

    private unsafe long ProcessSpan(ReadOnlySpan<byte> input, Span<byte> output)
    {
        var wordLength = 0;
        var bytesInWord = 0;
        var bytesToCopy = 0;
        fixed (byte* inputPtr = input)
        fixed (byte* outputPtr = output)
        {
            var src =  inputPtr;
            var dst = outputPtr;
            var dstEnd = dst + output.Length;
            var srcEnd =  src + input.Length;
            var copyStart = src;
            int symbolLength;
            for (; src < srcEnd; src += symbolLength)
            {
                symbolLength = GetUtf8SymbolLength(*src);
                if (src + symbolLength > srcEnd) break;
                var type = GetSymbolType(src);
                switch (type)
                {
                    case SymbolType.Letter:
                        wordLength++;
                        bytesInWord += symbolLength;
                        continue;
                    case SymbolType.NotSymbol:
                        bytesInWord++;
                        symbolLength = 1;
                        continue;
                    case SymbolType.Punctuation or SymbolType.Separator
                        when wordLength < _deleteWordLength && wordLength > 0:
                        Buffer.MemoryCopy(copyStart, dst, dstEnd - dst, bytesToCopy);
                        dst += bytesToCopy;
                        copyStart += bytesToCopy + bytesInWord;
                        bytesToCopy = 0;
                        bytesInWord = 0;
                        wordLength = 0;
                        break;
                    case SymbolType.Punctuation or SymbolType.Separator:
                        bytesToCopy += bytesInWord;
                        bytesInWord = 0;
                        wordLength = 0;
                        break;
                }

                if (type is SymbolType.Punctuation && _isPunctuationDelete)
                {
                    Buffer.MemoryCopy(copyStart, dst, dstEnd - dst, bytesToCopy);
                    dst += bytesToCopy;
                    copyStart += bytesToCopy + symbolLength;
                    bytesToCopy = 0;
                }
                bytesToCopy += symbolLength;
            }

            return dst - outputPtr;
        }
    }

    private bool IsDelete(SymbolType type, int wordLength)
    {
        return type switch
        {
            SymbolType.Punctuation when _isPunctuationDelete => true,
            SymbolType.Separator or SymbolType.Punctuation 
                when wordLength < _deleteWordLength && wordLength > 0 => true,
            _ => false
        };
    }

    private void ProcessData()
    {
        
    }
}