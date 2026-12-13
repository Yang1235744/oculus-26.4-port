import net.neoforged.accesstransformer.parser.AtParser;
import java.io.*; import java.nio.file.*;
public class AtCheck {
  public static void main(String[] a) throws Exception {
    final int[] n={0};
    AtParser.parse(new StringReader(Files.readString(Paths.get(a[0]))), a[0], (t,tr)->{ n[0]++; System.out.println(tr.modifier()+"/"+tr.finalState()+" "+t); });
    System.out.println("parsed="+n[0]);
  }
}