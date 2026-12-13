import net.neoforged.accesstransformer.parser.AtParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class AtGen {
    public static void main(String[] a) throws Exception {
        List<String> lines = new ArrayList<>();
        List<String> src = Files.readAllLines(Paths.get(a[0]), StandardCharsets.UTF_8);
        for (String raw : src) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("classTweaker")) continue;
            String[] t = line.split("\\s+");
            if (t.length < 3) continue;
            String kind = t[0];
            if (kind.equals("accessible") && t[1].equals("class")) lines.add("public " + dot(t[2]));
            else if (kind.equals("extendable") && t[1].equals("class")) lines.add("public-f " + dot(t[2]));
            else if (kind.equals("accessible") && t[1].equals("field")) lines.add("public " + dot(t[2]) + " " + t[3]);
            else if (kind.equals("mutable") && t[1].equals("field")) lines.add("public-f " + dot(t[2]) + " " + t[3]);
            else if (kind.equals("accessible") && t[1].equals("method")) lines.add("public " + dot(t[2]) + " " + t[3] + t[4]);
        }
        Files.write(Paths.get(a[1]), lines, StandardCharsets.UTF_8);
        System.out.println("wrote " + lines.size() + " AT lines");
        final int[] n = {0};
        AtParser.parse(new StringReader(String.join("\n", lines)), a[1], (target, tr) -> {
            n[0]++;
            System.out.println("  OK " + tr.modifier() + "/" + tr.finalState() + " " + target);
        });
        System.out.println("parsed " + n[0] + " AT entries");
    }

    static String dot(String s) { return s.replace('/', '.'); }
}