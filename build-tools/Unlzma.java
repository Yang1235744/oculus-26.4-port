import org.tukaani.xz.LZMAInputStream;
import java.io.*;
public class Unlzma {
  public static void main(String[] a) throws Exception {
    try (InputStream in = new LZMAInputStream(new BufferedInputStream(new FileInputStream(a[0])));
         OutputStream out = new BufferedOutputStream(new FileOutputStream(a[1]))) {
      byte[] buf = new byte[1 << 16];
      int r; long total = 0;
      while ((r = in.read(buf)) > 0) { out.write(buf, 0, r); total += r; }
      System.out.println("out bytes: " + total);
    }
  }
}