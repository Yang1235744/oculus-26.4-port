import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class AwPatch {
    static final Set<String> pubClasses = new HashSet<>();
    static final Set<String> extendables = new HashSet<>();
    static final Set<String> pubFields = new HashSet<>();
    static final Set<String> mutFields = new HashSet<>();
    static final Set<String> pubMethods = new HashSet<>();
    static final Map<String, List<String>> enumExt = new LinkedHashMap<>();
    static final Map<String, List<String>> ifaceInj = new LinkedHashMap<>();

    public static void main(String[] args) throws Exception {
        readAw(args[0]);
        readInj(args[1]);
        try (ZipFile zin = new ZipFile(args[2]);
             ZipOutputStream zout = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(args[3])))) {
            Enumeration<? extends ZipEntry> en = zin.entries();
            int changed = 0;
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                byte[] data = readAll(zin.getInputStream(e));
                if (e.getName().endsWith(".class")) {
                    byte[] nd = transform(e.getName().substring(0, e.getName().length() - 6), data);
                    if (nd != data) {
                        data = nd;
                        changed++;
                    }
                }
                ZipEntry ne = new ZipEntry(e.getName());
                zout.putNextEntry(ne);
                zout.write(data);
                zout.closeEntry();
            }
            System.out.println("patched classes: " + changed);
        }
    }

    static void readAw(String path) throws Exception {
        for (String line : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] t = line.split("\\s+");
            if (t.length < 3) continue;
            if (t[0].equals("classTweaker")) continue;
            String kind = t[0];
            if (kind.equals("accessible")) {
                if (t[1].equals("class")) pubClasses.add(t[2]);
                else if (t[1].equals("field")) pubFields.add(t[2] + "." + t[3] + t[4]);
                else if (t[1].equals("method")) pubMethods.add(t[2] + "." + t[3] + t[4]);
            } else if (kind.equals("extendable")) {
                extendables.add(t[2]);
            } else if (kind.equals("mutable")) {
                mutFields.add(t[2] + "." + t[3] + t[4]);
            } else if (kind.equals("extend-enum")) {
                enumExt.computeIfAbsent(t[1], k -> new ArrayList<>()).add(t[2]);
            }
        }
        System.out.println("AW: pubClasses=" + pubClasses.size() + " extendables=" + extendables.size()
                + " pubFields=" + pubFields.size() + " pubMethods=" + pubMethods.size()
                + " mutFields=" + mutFields.size() + " enums=" + enumExt.size());
    }

    static void readInj(String path) throws Exception {
        String json = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
        int i = 0;
        while ((i = json.indexOf('"', i)) >= 0) {
            int kEnd = json.indexOf('"', i + 1);
            if (kEnd < 0) break;
            String key = json.substring(i + 1, kEnd);
            int lb = json.indexOf('[', kEnd);
            if (lb < 0) break;
            int rb = json.indexOf(']', lb);
            if (rb < 0) break;
            List<String> vals = new ArrayList<>();
            String body = json.substring(lb + 1, rb);
            int j = 0;
            while ((j = body.indexOf('"', j)) >= 0) {
                int e2 = body.indexOf('"', j + 1);
                if (e2 < 0) break;
                vals.add(body.substring(j + 1, e2));
                j = e2 + 1;
            }
            ifaceInj.put(key, vals);
            i = rb + 1;
        }
        System.out.println("Interface injections: " + ifaceInj.size());
    }

    static boolean hasMembers(String owner) {
        String p = owner + ".";
        for (String k : pubFields) if (k.startsWith(p)) return true;
        for (String k : mutFields) if (k.startsWith(p)) return true;
        for (String k : pubMethods) if (k.startsWith(p)) return true;
        return false;
    }

    static byte[] transform(String cname, byte[] data) {
        boolean selfRelevant = pubClasses.contains(cname) || extendables.contains(cname)
                || ifaceInj.containsKey(cname) || enumExt.containsKey(cname) || hasMembers(cname);
        if (!selfRelevant) {
            final boolean[] innerRef = {false};
            ClassReader probe = new ClassReader(data);
            probe.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public void visitInnerClass(String name, String outer, String inner, int access) {
                    if (pubClasses.contains(name) || extendables.contains(name)) innerRef[0] = true;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (!innerRef[0]) return data;
        }

        ClassReader cr = new ClassReader(data);
        ClassWriter cw = new ClassWriter(0);
        ClassVisitor cv = new ClassVisitor(Opcodes.ASM9, cw) {
            @Override
            public void visit(int version, int access, String name, String sig, String sup, String[] itfs) {
                int na = access;
                if (pubClasses.contains(name) || extendables.contains(name)) na = makePublic(na);
                if (extendables.contains(name)) na &= ~Opcodes.ACC_FINAL;
                String[] ni = itfs;
                List<String> extra = ifaceInj.get(name);
                if (extra != null && !extra.isEmpty()) {
                    List<String> all = new ArrayList<>();
                    for (String s : itfs) all.add(s);
                    for (String s : extra) if (!all.contains(s)) all.add(s);
                    ni = all.toArray(new String[0]);
                }
                super.visit(version, na, name, sig, sup, ni);
            }

            @Override
            public void visitInnerClass(String name, String outer, String inner, int access) {
                int na = access;
                if (pubClasses.contains(name) || extendables.contains(name)) na = makePublic(na);
                if (extendables.contains(name)) na &= ~Opcodes.ACC_FINAL;
                super.visitInnerClass(name, outer, inner, na);
            }

            @Override
            public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                int na = access;
                if (pubFields.contains(cname + "." + name + desc) || mutFields.contains(cname + "." + name + desc)) {
                    na = makePublic(na);
                }
                if (mutFields.contains(cname + "." + name + desc)) na &= ~Opcodes.ACC_FINAL;
                return super.visitField(na, name, desc, sig, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                int na = access;
                if (pubMethods.contains(cname + "." + name + desc)) na = makePublic(na);
                if (extendables.contains(cname) && name.equals("<init>") && (na & Opcodes.ACC_PRIVATE) != 0) {
                    na = (na & ~Opcodes.ACC_PRIVATE) | Opcodes.ACC_PROTECTED;
                }
                return super.visitMethod(na, name, desc, sig, ex);
            }

            @Override
            public void visitEnd() {
                List<String> names = enumExt.get(cname);
                if (names != null) {
                    for (String n : names) {
                        super.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, n, "L" + cname + ";", null, null).visitEnd();
                    }
                }
                super.visitEnd();
            }
        };
        cr.accept(cv, 0);
        return cw.toByteArray();
    }

    static int makePublic(int access) {
        return (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int r;
        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        return out.toByteArray();
    }
}