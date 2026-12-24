import java.util.*;

/**
 * Generator ma hoa chuoi nhay cam cho Army (chay CLI tren Windows).
 * Xuat code Java goi ArmyObfuscator.decode(...) voi (seed, step, mode, reversed) rieng cho tung module.
 *
 * Cach dung:
 *   java ArmyStringObfGen <seedHex> <stepDec> <XOR|SUB> <true|false> <plainString>
 */
public final class ArmyStringObfGen {

    public static String toCharArrayLiteral(String plain, int seed, int step, boolean subMode, boolean reversed) {
        int n = plain.length();
        char[] work = new char[n];
        for (int i = 0; i < n; i++) {
            work[i] = plain.charAt(reversed ? (n - 1 - i) : i);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("new char[]{");
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(", ");
            int k = (seed + i * step) & 0xFFFF;
            int c = work[i] & 0xFFFF;
            int enc = subMode ? ((c + k) & 0xFFFF) : ((c ^ k) & 0xFFFF);
            sb.append(String.format("0x%04X", enc));
        }
        sb.append("}");
        return sb.toString();
    }

    public static void main(String[] args) {
        if (args.length < 5) {
            System.out.println("Usage: java ArmyStringObfGen <seedHex> <stepDec> <XOR|SUB> <rev:true|false> <text>");
            System.exit(1);
        }
        int seed = Integer.parseInt(args[0].replace("0x", ""), 16);
        int step = Integer.parseInt(args[1]);
        boolean sub = "SUB".equalsIgnoreCase(args[2]);
        boolean rev = Boolean.parseBoolean(args[3]);
        String text = args[4];
        System.out.println("ArmyObfuscator.decode(" + toCharArrayLiteral(text, seed, step, sub, rev)
                + ", 0x" + Integer.toHexString(seed).toUpperCase() + ", " + step
                + ", ArmyObfuscator." + (sub ? "MODE_SUB" : "MODE_XOR") + ", " + rev + ")");
    }
}
