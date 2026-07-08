package com.pay.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 货币金额换算工具类。
 * 提供元/分之间的换算与标准化字符串格式化。
 */
public final class PlatformCashUtils {

    private PlatformCashUtils() {

    }

    /**
     * 元（任意 Number）转分。
     *
     * @param yuan 元金额（Number 实现）
     * @return 分金额（long），null 输入按 0 处理
     */
    public static Long toRent(Number yuan) {
        if (Objects.isNull(yuan)) {
            return 0L;
        }
        return toRent(new BigDecimal(yuan.toString()));
    }

    /**
     * 元转分。
     *
     * @param bigDecimal 元金额（BigDecimal）
     * @return 分金额（long），null 输入按 0 处理
     */
    public static Long toRent(BigDecimal bigDecimal) {
        if (Objects.isNull(bigDecimal)) {
            return 0L;
        }
        return bigDecimal.multiply(BigDecimal.valueOf(100)).longValue();
    }

    /**
     * 元字符串转分。
     *
     * @param yuan 元金额字符串
     * @return 分金额（long），null 输入按 0 处理
     */
    public static Long toRent(String yuan) {
        if (Objects.isNull(yuan)) {
            return 0L;
        }
        BigDecimal bigDecimal = new BigDecimal(yuan);
        return bigDecimal.multiply(BigDecimal.valueOf(100)).longValue();
    }


    /**
     * 分转元字符串（保留两位小数）。
     *
     * @param rent 分金额
     * @return 元金额字符串
     */
    public static String toYuanStr(Long rent) {
        return toYuan(rent).toPlainString();
    }

    /**
     * 分转换成元（保留两位小数）。
     *
     * @param rent 分金额
     * @return 元金额 BigDecimal
     */
    public static BigDecimal toYuan(Long rent) {
        if (Objects.isNull(rent)) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(rent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * 分转换成元（保留两位小数）。
     *
     * @param rent 分金额（BigDecimal）
     * @return 元金额 BigDecimal
     */
    public static BigDecimal toYuan(BigDecimal rent) {
        if (Objects.isNull(rent)) {
            return BigDecimal.ZERO;
        }
        return rent.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * 金额（Float）格式化为元字符串（两位小数）。
     *
     * @param f 元金额（Float）
     * @return 元金额字符串
     */
    public static String yuanStr(Float f) {
        if (Objects.isNull(f)) {
            return "0.00";
        }
        return BigDecimal.valueOf(f)
                .setScale(2, BigDecimal.ROUND_HALF_UP).toPlainString();
    }

    /**
     * 金额（Number）格式化为元字符串（两位小数）。
     *
     * @param f 元金额（Number）
     * @return 元金额字符串
     */
    public static String yuanStr(Number f) {
        if (Objects.isNull(f)) {
            return "0.00";
        }
        if (f instanceof BigDecimal) {
            return yuanStr((BigDecimal) f);
        }
        return yuanStr(new BigDecimal(f.toString()));
    }

    /**
     * 金额（BigDecimal）格式化为元字符串（两位小数）。
     *
     * @param f 元金额（BigDecimal）
     * @return 元金额字符串
     */
    public static String yuanStr(BigDecimal f) {
        if (Objects.isNull(f)) {
            return "0.00";
        }
        return f.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 分转元后格式化为字符串（两位小数）。
     *
     * @param rent 分金额
     * @return 元金额字符串
     */
    public static String yuanStrPlus(Long rent) {
        return yuanStr(toYuan(rent));
    }

    /**
     * 金额（Float）转 BigDecimal 并保留两位小数。
     *
     * @param f 元金额（Float）
     * @return 元金额 BigDecimal
     */
    public static BigDecimal toYuan(Float f) {
        if (Objects.isNull(f)) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(f)
                .setScale(2, BigDecimal.ROUND_HALF_UP);
    }
}
