using System.Collections;
using System.Numerics;
using static Utf8SymbolUtilities.Utf8SymbolsTools;

namespace Utf8SymbolUtilities;

public class SymbolsContainer
{
    private readonly List<Vector<short>>? _twoBytesSymbols;
    private readonly List<Vector<int>>? _threeBytesSymbols;
    private readonly List<Vector<int>>? _fourBytesSymbols;
    
    private readonly BitArray _mask = new BitArray(128);
    
    public SymbolsContainer(string symbols)
    {
        var twoBytesSymbols = new List<short>();
        var threeBytesSymbols = new List<int>();
        var fourBytesSymbols = new List<int>();
        var bytes = System.Text.Encoding.UTF8.GetBytes(symbols);
        unsafe
        {
            fixed (byte* ptr = bytes)
            {
                var cur = ptr;
                var end = ptr + bytes.Length;
                while (cur < end)
                {
                    var symbolLength = GetUtf8SymbolLength(*cur);
                    if (cur + symbolLength >= end) break;
                    switch (symbolLength)
                    {
                        case 1: _mask[*ptr] = true; break;
                        case 2: twoBytesSymbols.Add(*(short*)cur); break;
                        case 3: threeBytesSymbols.Add(ThreeBytesToInt(cur)); break;
                        case 4: fourBytesSymbols.Add(*(int*)cur); break;
                        default: symbolLength = 1; break;
                    }
                    cur += symbolLength;
                }
            }
        }

        if (twoBytesSymbols.Count != 0)
            _twoBytesSymbols = CreateListVector(twoBytesSymbols.ToArray());
        if  (threeBytesSymbols.Count != 0)
            _threeBytesSymbols = CreateListVector(threeBytesSymbols.ToArray());
        if  (fourBytesSymbols.Count != 0)
            _fourBytesSymbols = CreateListVector(fourBytesSymbols.ToArray());
    }

    private static List<Vector<T>> CreateListVector<T>(T[] values) where T : struct
    {
        var list = new List<Vector<T>>();
        for (var i = 0; i < values.Length; i += Vector<T>.Count)
        {
            list.Add(new Vector<T>(values, i));
        }
        return list;
    }

    public unsafe bool Contains(byte* symbol)
    {
        var symbolLength = GetUtf8SymbolLength(*symbol);
        return symbolLength switch
        {
            1 => _mask[*symbol],
            2 => ContainsTwoBytesSymbol(symbol),
            3 => ContainsThreeBytesSymbol(symbol),
            4 => ContainsFourBytesSymbol(symbol),
            _ => false
        };
    }

    private unsafe bool ContainsTwoBytesSymbol(byte* symbol)
    {
        if (_twoBytesSymbols == null) return false;
        var symbolVector = new Vector<short>(*(short*)symbol);
        foreach (var vector in _twoBytesSymbols)
        {
            if (Vector.EqualsAny(vector, symbolVector)) return true;
        }

        return false;
    }
    
    private unsafe bool ContainsThreeBytesSymbol(byte* symbol)
    {
        if (_threeBytesSymbols == null) return false;
        var symbolVector = new Vector<int>(ThreeBytesToInt(symbol));
        foreach (var vector in _threeBytesSymbols)
        {
            if (Vector.EqualsAny(vector, symbolVector)) return true;
        }

        return false;
    }
    
    private unsafe bool ContainsFourBytesSymbol(byte* symbol)
    {
        if (_fourBytesSymbols == null) return false;
        var symbolVector = new Vector<int>(*(int*)symbol);
        foreach (var vector in _fourBytesSymbols)
        {
            if (Vector.EqualsAny(vector, symbolVector)) return true;
        }

        return false;
    }
}