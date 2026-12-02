using System.Text;

namespace FileEditorUITest;

using FileEditorUI;

[TestFixture]
public class TextProcesserTest
{
    [Test]
    public void Test1()
    {
        var str = "sdiдлывп2**   😊";
        var bytes = Encoding.Unicode.GetBytes(str);
        // TextProcesser.GetSymbolType();
    }
}