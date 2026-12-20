package com.bgcast.tv;
public class CsdTest {
    static int fails = 0;
    static void check(boolean ok, String w) { System.out.println((ok ? "  PASS " : "  FAIL ") + w); if (!ok) fails++; }
    static byte[] hex(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }
    public static void main(String[] a) {
        // 4 字节起始码：SPS(67) + PPS(68)
        byte[][] r = VideoPlayer.splitCsd(hex("000000016742c01e8d68" + "0000000168ce3c80"));
        check(r[0] != null && r[0][4] == 0x67 && r[0].length == 4 + 6, "4字节起始码 SPS 拆分");
        check(r[1] != null && r[1][4] == 0x68 && r[1].length == 4 + 4, "4字节起始码 PPS 拆分");
        // 3 字节起始码
        r = VideoPlayer.splitCsd(hex("0000016742c01e" + "000001" + "68ce3c80"));
        check(r[0][3] == 1 && r[0][4] == 0x67 && r[1][4] == 0x68, "3字节起始码也能拆，输出统一成 4 字节起始码");
        // 没有起始码 → 原样返回
        r = VideoPlayer.splitCsd(hex("aabbccdd"));
        check(r[0].length == 4 && r[1] == null, "非 Annex-B 数据原样作为 csd-0");
        // 带 NAL 尾部多余的 0（SPS 后面直接跟 4 字节起始码）
        r = VideoPlayer.splitCsd(hex("00000001674d4028aa" + "00000001" + "68ee3c80"));
        check(r[0][r[0].length - 1] == (byte) 0xaa && r[1][4] == 0x68, "SPS 不会吞掉后面的起始码");
        // Proto 往返
        byte[] b = new byte[8]; Proto.put64(b, 0, 0x0123456789abcdefL);
        check(Proto.i64(b, 0) == 0x0123456789abcdefL, "Proto put64/i64 往返");
        byte[] c = new byte[4]; Proto.put32(c, 0, 0xfffffffe);
        check(Proto.i32(c, 0) == -2, "Proto put32/i32 负数");
        System.out.println(fails == 0 ? "ALL PASSED" : "FAILED " + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
