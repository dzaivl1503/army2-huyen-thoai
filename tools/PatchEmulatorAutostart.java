import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Tao ban AngelChipEmulator tu dong khoi dong MIDlet.
 *
 * MicroEmulator goc goi common.initMIDlet(false) nen chi mo launcher/device,
 * phai bam "Start" moi chay app. Tool nay doi thanh initMIDlet(true) trong
 * org/microemu/app/Main.class, giu nguyen toan bo cac class khac cua jar.
 *
 * Usage: java PatchEmulatorAutostart <in.jar> <out.jar>
 */
public final class PatchEmulatorAutostart {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java PatchEmulatorAutostart <in.jar> <out.jar>");
            System.exit(2);
        }
        File in = new File(args[0]);
        File out = new File(args[1]);
        if (!in.isFile()) {
            System.err.println("Khong tim thay " + in);
            System.exit(3);
        }
        File parent = out.getAbsoluteFile().getParentFile();
        if (parent != null) parent.mkdirs();

        boolean patched = false;
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(in));
             ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(out))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                int n;
                while ((n = zis.read(buffer)) > 0) baos.write(buffer, 0, n);
                byte[] data = baos.toByteArray();
                if ("org/microemu/app/Main.class".equals(entry.getName())) {
                    data = patchMain(data);
                    patched = true;
                }
                zos.putNextEntry(new ZipEntry(entry.getName()));
                zos.write(data);
                zos.closeEntry();
            }
        }
        System.out.println((patched ? "[OK] Da patch initMIDlet(true): " : "[WARN] Khong thay Main.class trong ")
                + out.getAbsolutePath());
    }

    private static byte[] patchMain(byte[] classBytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(classBytes).accept(cn, 0);

        int hits = 0;
        for (MethodNode mn : cn.methods) {
            if (!"main".equals(mn.name)) continue;
            InsnList insns = mn.instructions;
            for (AbstractInsnNode node = insns.getFirst(); node != null; node = node.getNext()) {
                if (!(node instanceof MethodInsnNode)) continue;
                MethodInsnNode mi = (MethodInsnNode) node;
                if (!"org/microemu/app/Common".equals(mi.owner)) continue;
                if (!"initMIDlet".equals(mi.name) || !"(Z)V".equals(mi.desc)) continue;
                AbstractInsnNode prev = mi.getPrevious();
                if (prev != null && prev.getOpcode() == Opcodes.ICONST_0) {
                    insns.set(prev, new InsnNode(Opcodes.ICONST_1));
                    hits++;
                }
            }
        }
        if (hits == 0) {
            System.err.println("[WARN] Khong tim thay lenh initMIDlet(false) de patch.");
        }
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return cw.toByteArray();
    }
}
