package com.zhongnei.lanben;

import java.util.Arrays;

/** Pure-Java checks for the persisted quiz session wire format. */
public final class ProgressCodecTest {
    private static int assertions;

    public static void main(String[] args) {
        int[] ids = {1671, 1, 42, 7};
        check(Arrays.equals(ids, QuizSessionStore.decodeIds(QuizSessionStore.encodeIds(ids), ids.length)),
                "题号编码应支持顺序和重复 ID");
        check(QuizSessionStore.decodeIds(null, 1) == null, "空题号存档无效");
        check(QuizSessionStore.decodeIds("1,2", 1) == null, "题号数量不符");
        check(QuizSessionStore.decodeIds("1,0", 2) == null, "题号必须为正数");
        check(QuizSessionStore.decodeIds("1,x", 2) == null, "非法题号");

        boolean[] bits = new boolean[1671];
        for (int i = 0; i < bits.length; i++) {
            bits[i] = i % 3 == 0 || i == bits.length - 1;
        }
        check(Arrays.equals(bits, QuizSessionStore.decodeBits(QuizSessionStore.encodeBits(bits), bits.length)),
                "1671 题完成状态往返");
        check(Arrays.equals(new boolean[5], QuizSessionStore.decodeBits("", 5)), "空状态等于全 false");
        check(QuizSessionStore.decodeBits("g", 4) == null, "非法十六进制");
        check(QuizSessionStore.decodeBits("ff", 4) == null, "状态长度不符");

        int[] singles = new int[1671];
        Arrays.fill(singles, -1);
        singles[0] = 0;
        singles[77] = 3;
        singles[1670] = 4;
        check(Arrays.equals(singles, QuizSessionStore.decodeSparse(
                QuizSessionStore.encodeSparse(singles, -1), singles.length, -1, 0, 4)),
                "单选稀疏状态往返");
        check(QuizSessionStore.decodeSparse("0:1;2:3", 4, -1, 0, 4)[2] == 3,
                "多项单选存档不能被误判为损坏");
        check(QuizSessionStore.decodeSparse("4:1", 4, -1, 0, 4) == null, "越界索引");
        check(QuizSessionStore.decodeSparse("1:5", 4, -1, 0, 4) == null, "越界答案");
        check(QuizSessionStore.decodeSparse("1:1;", 4, -1, 0, 4) == null, "尾随分隔符");
        check(QuizSessionStore.decodeSparse("x:1", 4, -1, 0, 4) == null, "非法索引");

        int[] multi = new int[1671];
        multi[1] = 1;
        multi[500] = 18;
        multi[1670] = 31;
        check(Arrays.equals(multi, QuizSessionStore.decodeSparse(
                QuizSessionStore.encodeSparse(multi, 0), multi.length, 0, 0, 31)),
                "多选位掩码往返");

        String[] judge = new String[1671];
        Arrays.fill(judge, "");
        judge[0] = "√";
        judge[999] = "×";
        judge[1670] = "√";
        check(Arrays.equals(judge, QuizSessionStore.decodeJudge(
                QuizSessionStore.encodeJudge(judge), judge.length)), "判断题稀疏状态往返");
        check("√".equals(QuizSessionStore.decodeJudge("0:1;2:2", 3)[0]),
                "多项判断存档不能被误判为损坏");
        check("×".equals(QuizSessionStore.decodeJudge("0:1;2:2", 3)[2]), "判断题第二项");
        check(QuizSessionStore.decodeJudge("1:0", 3) == null, "非法判断值");
        check(QuizSessionStore.decodeJudge("3:1", 3) == null, "判断索引越界");
        check(QuizSessionStore.decodeJudge("1:x", 3) == null, "非法判断编码");

        check(QuizSessionStore.encodeBits(null).isEmpty(), "null 位图");
        check(QuizSessionStore.encodeSparse(null, -1).isEmpty(), "null 稀疏数组");
        check(QuizSessionStore.encodeJudge(null).isEmpty(), "null 判断数组");
        System.out.println("Progress codec tests passed (" + assertions + " assertions).");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
