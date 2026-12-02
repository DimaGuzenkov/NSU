using FileEditorUI;

namespace FileEditorCore;
using MMFUtilities;
using static TextProcesser;

public class FileEditor
{
    public FileEditor(string sourceFilePath, string destinationFilePath, int deleteWordLength, bool deletePunctuation)
    {
        var reader = new MMFReader(sourceFilePath);
        var writer = new MMFWriter(destinationFilePath, reader.FileSize);

        long wordLength = 0;
        var copyStartPos = reader.Seek;
        long copyEndPos = -1;
        var lastPos = reader.Seek;
        unsafe
        {
            while (reader.TryReadSymbol(out var symbol))
            {
                var curPos = reader.Seek;
                var type = GetSymbolType(symbol);
                switch (type)
                {
                    case SymbolType.NotSymbol: break;
                    case SymbolType.Letter: wordLength++; break;
                    case SymbolType.Separator:
                        if (wordLength > 0 && wordLength < deleteWordLength)
                        {
                            if (copyEndPos >= 0)
                            {
                                writer.TryWrite(reader, copyStartPos, copyEndPos - copyStartPos);
                            }

                            copyStartPos = lastPos;
                        }

                        wordLength = 0;
                        copyEndPos = curPos;
                        break;
                    case SymbolType.Punctuation:
                        if (wordLength > 0 && wordLength < deleteWordLength)
                        {
                            if (copyEndPos >= 0)
                            {
                                writer.TryWrite(reader, copyStartPos, copyEndPos - copyStartPos);
                            }

                            copyStartPos = lastPos;
                            copyEndPos = -1;
                        }

                        wordLength = 0;

                        if (deletePunctuation)
                        {
                            if (copyEndPos >= 0)
                            {
                                writer.TryWrite(reader, copyStartPos, copyEndPos - copyStartPos);
                            }

                            copyStartPos = curPos;
                        } else copyEndPos = curPos;
                        break;
                }

                lastPos = curPos;
            }
        }
        
    }
    
    
    // public FileEditor(string sourceFilePath, string destinationFilePath, int deleteWordLength, bool deletePunctuation)
    // {
    //     _reader = new MMFReader(sourceFilePath);
    //     _writer = new MMFWriter(destinationFilePath, _reader.FileSize);
    //
    //     long bytesInWord = 0;
    //     long wordLength = 0;
    //     long copyStartPos = 0;
    //     long copyEndPos = -1;
    //     unsafe
    //     {
    //         while (_reader.TryReadSymbol(out var symbol))
    //         {
    //             var symbolLength = GetUtf8SymbolLength(*symbol);
    //             var type = GetSymbolType(symbol);
    //             switch (type)
    //             {
    //                 case SymbolType.NotSymbol: bytesInWord += symbolLength; continue;
    //                 case SymbolType.Letter:
    //                     wordLength++;
    //                     // bytesInWord += symbolLength;
    //                     break;
    //                 case SymbolType.Separator:
    //                     // if (wordLength > 0 && wordLength <= deleteWordLength)
    //                     // {
    //                     //     MMFMemoryCopier.TryCopyMMF(_reader, _writer);
    //                     //     bytesInWord = 0;
    //                     //     wordLength = 0;
    //                     // }
    //                     // else _reader.CopyLength += bytesInWord;
    //                     //
    //                     // _reader.CopyLength += symbolLength;
    //                     if (wordLength > 0 && wordLength < deleteWordLength)
    //                     {
    //                         if (copyEndPos >= 0)
    //                         {
    //                             _writer.TryWrite(_reader, copyStartPos, copyEndPos - copyStartPos);
    //                         }
    //
    //                         copyStartPos = _reader.Seek - symbolLength;
    //                     }
    //
    //                     copyEndPos = _reader.Seek;
    //                     break;
    //                 case SymbolType.Punctuation:
    //                     if (wordLength > 0 && wordLength < deleteWordLength)
    //                     {
    //                         if (copyEndPos >= 0)
    //                         {
    //                             _writer.TryWrite(_reader, copyStartPos, copyEndPos - copyStartPos);
    //                         }
    //
    //                         copyStartPos = _reader.Seek - symbolLength;
    //                         copyEndPos = -1;
    //                     }
    //
    //                     if (deletePunctuation)
    //                     {
    //                         if (copyEndPos >= 0)
    //                         {
    //                             _writer.TryWrite(_reader, copyStartPos, copyEndPos - copyStartPos);
    //                         }
    //
    //                         copyStartPos = _reader.Seek;
    //                     } else copyEndPos = _reader.Seek;
    //                     // if (wordLength > 0 && wordLength <= deleteWordLength)
    //                     // {
    //                     //     MMFMemoryCopier.TryCopyMMF(_reader, _writer);
    //                     //     bytesInWord = 0;
    //                     //     wordLength = 0;
    //                     // }
    //                     // else _reader.CopyLength += bytesInWord;
    //                     //
    //                     // if (deletePunctuation && wordLength > 0)
    //                     // {
    //                     //     MMFMemoryCopier.TryCopyMMF(_reader, _writer);
    //                     //     bytesInWord = 0;
    //                     //     wordLength = 0;
    //                     // }
    //                     // else _reader.CopyLength += symbolLength;
    //                     break;
    //             }
    //         }
    //     }
    //     
    // }
}