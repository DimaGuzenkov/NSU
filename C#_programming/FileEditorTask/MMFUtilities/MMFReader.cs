using System.IO.MemoryMappedFiles;
using static Utf8SymbolUtilities.Utf8SymbolsTools;

namespace MMFUtilities;

public unsafe class MMFReader : IDisposable
{
    private readonly MemoryMappedFile _mmf;
    private MemoryMappedViewAccessor? _accessor;

    private byte* _ptr;
    
    private long _copyStart = 0;
    private long _copyEnd = -1;
    public long CopyLength { get; set; }
    // private long _offset = 0;
    private long _positionInBlock;
    private long _blockOffset;
    
    private static readonly int PageSize = Environment.SystemPageSize;
    private static readonly int BlockSize = PageSize << 16;

    public long FileSize { get; private set; }

    public long Seek => _positionInBlock + _blockOffset;
    internal byte* CopyStartPtr => _ptr + _copyStart;

    public MMFReader(string filepath)
    {
        FileSize = new FileInfo(filepath).Length;
        _mmf = MemoryMappedFile.CreateFromFile(filepath, FileMode.Open);
        
        if (!TryLoadBlock(0))
            throw new FileLoadException("Unable to load MMF file");
    }

    internal bool TryLoadBlock(long position)
    {
        _accessor?.Dispose();
        
        // var globalPosition = _blockOffset + _positionInBlock;
        // if (globalPosition >=  FileSize) return false;
        if (position >=  FileSize) return false;

        
        _blockOffset = AlignToPageSize(position);
        var accessorSize = Math.Min(BlockSize, FileSize - _blockOffset);
        
        _accessor = _mmf.CreateViewAccessor(_blockOffset, accessorSize, MemoryMappedFileAccess.Read);
        _accessor.SafeMemoryMappedViewHandle.AcquirePointer(ref _ptr);
        
        _ptr += _accessor.PointerOffset;
        _positionInBlock = position - _blockOffset;

        return true;
    }

    public bool TryReadSymbol(out byte* symbol)
    {
        symbol = null;
        if (_accessor == null) return false;
        if (_positionInBlock >= _accessor.Capacity)
        {
            if (!TryLoadBlock(Seek)) return false;
        }
        var symbolLength = GetUtf8SymbolLength(*(_ptr + _positionInBlock));
        if (_positionInBlock + symbolLength > _accessor.Capacity)
        {
            if (!TryLoadBlock(Seek) || _positionInBlock + symbolLength > _accessor.Capacity) 
                symbolLength = 1;
        }

        symbol = _ptr + _positionInBlock;
        _positionInBlock += symbolLength;

        return true;
    }

    void MarkPosAsCopyEnd() => _copyEnd = Seek;
    
    void MarkPosAsCopyStart() => _copyStart = Seek;

    // public bool TryCopyLineTo(MMFWriter destination)
    // {
    //     if (_accessor == null) return false;
    //     if (_copyLength == 0) return true;
    //     if (_copyStart >= _blockOffset)
    //     {
    //         var localCopyStart = _copyStart - _blockOffset;
    //         Buffer.MemoryCopy(_ptr + localCopyStart, destination.PasteStartPtr, destination.Size, CopyLength);
    //     }
    //
    //     // Buffer.MemoryCopy(CopyStartPtr, destination.PasteStartPtr, _copyLength, CopyLength);
    //
    //     return true;
    // }

    internal bool IsReadyToCopy()
    {
        if (_accessor == null) return false;
        if (_copyStart < _blockOffset)
        {
            
        }

        return true;
    }

    private static long AlignToPageSize(long position) => position / PageSize * PageSize;

    public void Dispose()
    {
        _accessor?.SafeMemoryMappedViewHandle.Dispose();
        _accessor?.Dispose();
        _mmf?.Dispose();
    }
}