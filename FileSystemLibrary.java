import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Structure;
import java.util.Arrays;
import java.util.List;

public interface FileSystemLibrary extends Library {
    FileSystemLibrary INSTANCE = (FileSystemLibrary) Native.load("filesystem", FileSystemLibrary.class);
    
    public static class FileInfo extends Structure {
        public byte[] name = new byte[50];
        public int is_dir;
        public long size;
        
        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("name", "is_dir", "size");
        }
        
        public String getName() {
            return Native.toString(name);
        }
    }
    
    int fs_init();
    int fs_login(String username, String password);
    int fs_register(String username, String password);
    void fs_logout();
    String fs_get_current_user();
    String fs_get_current_dir();
    
    int fs_create_file(String filename);
    int fs_delete_file(String filename);
    int fs_create_dir(String dirname);
    int fs_change_dir(String dirname);
    int fs_list_dir(FileInfo[] files, int max_count);
    int fs_read_file(String filename, byte[] buffer, int buffer_size);
    int fs_write_file(String filename, String content);
}
