using System.IO.MemoryMappedFiles;

namespace MMFUtilities;

public unsafe class MMFWriter : IDisposable
{
    private readonly MemoryMappedFile _mmf;
    private MemoryMappedViewAccessor? _accessor;

    private byte* _ptr;
    
    private long _pasteStart = 0;
    private uint _pasteLength = 0;
    private long _offset = 0;
    private long _positionInBlock;
    private long _blockOffset;
    
    private static readonly int PageSize = Environment.SystemPageSize;
    private static readonly int BlockSize = PageSize << 16;
    
    public long FileSize { get; private set; }
    public long Size => _accessor?.Capacity - _pasteStart ?? 0;
    internal byte* PasteStartPtr => _ptr + _pasteStart;
    public MMFWriter(string filepath, long filesize)
    {
        _mmf = MemoryMappedFile.CreateFromFile(filepath, FileMode.Create, null, filesize);
        FileSize = filesize;
        _accessor = _mmf.CreateViewAccessor();

        if (!TryLoadNextBlock(0))
            throw new Exception("Could not load MMF file");
    }

    private bool TryLoadNextBlock(long position)
    {
        _accessor?.Dispose();
        
        var globalPosition = _blockOffset + _positionInBlock;
        if (globalPosition >=  FileSize) return false;
        
        _blockOffset = AlignToPageSize(globalPosition);
        var accessorSize = Math.Min(BlockSize, FileSize - _blockOffset);
        
        _accessor = _mmf.CreateViewAccessor(_blockOffset, accessorSize, MemoryMappedFileAccess.Read);
        _accessor.SafeMemoryMappedViewHandle.AcquirePointer(ref _ptr);
        
        _ptr += _accessor.PointerOffset;
        _positionInBlock = globalPosition - _blockOffset;

        return true;
    }

    internal bool IsReadyToPaste()
    {
        if (_accessor == null) return false;
        return true;
    }

    public bool TryWrite(MMFReader src, long srcStart, long srcLength)
    {
        if (_accessor == null) return false;
        if (srcLength == 0) return true;
        if (_blockOffset + _positionInBlock + srcLength > FileSize) return false;
        var pos = src.Seek;
        for (var i = 0; i < srcLength; i += BlockSize)
        {
            src.TryLoadBlock(srcStart + i);
            
        }
        src.TryLoadBlock(srcStart);
        
        return true;
    }

    // public bool TryReadSymbol(out byte* symbol)
    // {
    //     symbol = null;
    //     if (_accessor == null) return false;
    //     if (_positionInBlock >= _accessor.Capacity)
    //     {
    //         if (!TryLoadNextBlock(_positionInBlock)) return false;
    //     }
    //     var symbolLength = GetUtf8SymbolLength(*(_ptr + _positionInBlock));
    //     if (_positionInBlock + symbolLength > _accessor.Capacity)
    //     {
    //         if (!TryLoadNextBlock(_positionInBlock) || _positionInBlock + symbolLength > _accessor.Capacity) 
    //             symbolLength = 1;
    //     }
    //
    //     symbol = _ptr + _positionInBlock;
    //     _positionInBlock += symbolLength;
    //
    //     return true;
    // }

    // public bool TryCopyLineTo(MMFWriter destination)
    // {
    //     if (_accessor == null) return false;
    //     if (_copyLength == 0) return true;
    //     if (_copyStart >= _blockOffset)
    //     {
    //         var localCopyStart = _copyStart - _blockOffset;
    //         Buffer.MemoryCopy(_ptr + localCopyStart, destination.PasteStartPtr, 0, CopyLength);
    //     }
    //
    //     // Buffer.MemoryCopy(CopyStartPtr, destination.PasteStartPtr, _copyLength, CopyLength);
    //
    //     return true;
    // }

    private static long AlignToPageSize(long position) => position / PageSize * PageSize;

    public void Dispose()
    {
        _accessor?.SafeMemoryMappedViewHandle.Dispose();
        _accessor?.Dispose();
        _mmf?.Dispose();
    }
}