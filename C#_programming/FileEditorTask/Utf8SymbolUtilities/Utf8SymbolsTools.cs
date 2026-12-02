namespace Utf8SymbolUtilities;

public static class Utf8SymbolsTools
{
    private static readonly byte[] LengthMask = {
        1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,//0-15
        1,1,1,1,1,1,1,1,                //16-23
        2,2,2,2,                        //24-27
        3,3,                            //28-29
        4,1,                            //30, 31
    };
    
    public static int GetUtf8SymbolLength(byte firstByte) => LengthMask[firstByte >> 3];
    
    public static unsafe bool IsUtf8Symbol(byte* symbol)
    {
        if (!IsFirstByte(*symbol)) return false;
        var len = GetUtf8SymbolLength(*symbol);
        for (var i = 1; i < len; i++)
        {
            if ((symbol[i] & 0b11000000) != 0b10000000) return false;
        }
        return true;
    }

    private static bool IsFirstByte(byte symbol)
    {
        if ((symbol & 0b11000000) == 0b10000000) return false;
        if (symbol >= 0b1111100) return false;
        return true;
    }
    
    public static unsafe int ThreeBytesToInt(byte* ptr) => ptr[2] << 24 | ptr[1] << 16 | ptr[0] << 8;
}