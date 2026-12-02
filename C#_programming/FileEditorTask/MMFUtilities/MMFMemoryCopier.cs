namespace MMFUtilities;

public class MMFMemoryCopier
{
    public static bool TryCopyMMF(MMFReader source, MMFWriter destination)
    {
        if (!source.IsReadyToCopy() || !destination.IsReadyToPaste()) return false;
        
        return true;
    } 
}