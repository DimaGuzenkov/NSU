import org.junit.Test;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.Assert.*;
import org.example.FileLister;

public class FileListerTest {

    @Test
    public void testListAllFiles() throws IOException {
        Path tempDir = Files.createTempDirectory("fileListerTest");
        File tempFile1 = new File(tempDir.toFile(), "test1.txt");
        File tempFile2 = new File(tempDir.toFile(), "test2.txt");
        File subDir = new File(tempDir.toFile(), "subdir");
        subDir.mkdir();
        File tempFile3 = new File(subDir, "test3.txt");

        tempFile1.createNewFile();
        tempFile2.createNewFile();
        tempFile3.createNewFile();

        List<String> files = FileLister.listAllFiles(tempDir.toString());

        assertEquals(3, files.size());
        assertTrue(files.contains(tempFile1.getAbsolutePath()));
        assertTrue(files.contains(tempFile2.getAbsolutePath()));
        assertTrue(files.contains(tempFile3.getAbsolutePath()));

        tempFile1.delete();
        tempFile2.delete();
        tempFile3.delete();
        subDir.delete();
        tempDir.toFile().delete();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testListAllFilesWithInvalidPath() {
        FileLister.listAllFiles("/не/существующий/путь");
    }
}
