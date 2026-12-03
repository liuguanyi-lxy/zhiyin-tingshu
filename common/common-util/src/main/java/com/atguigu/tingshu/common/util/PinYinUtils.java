package com.atguigu.tingshu.common.util;

import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.springframework.util.StringUtils;

/**
 * 汉字拼音转换工具。
 *
 * <p>转换按字符进行：汉字由 pinyin4j 转换，非汉字字符原样保留。当前配置输出小写、
 * 不带声调的拼音；遇到多音字时，使用 pinyin4j 返回的第一个读音，因此结果不一定
 * 符合具体词语中的实际读音。</p>
 *
 * <p>这里识别的汉字范围是 {@code \u4E00-\u9FA5}，不是所有 Unicode 汉字。</p>
 */
@Slf4j
public class PinYinUtils {


    /**
     * 本地示例：分别演示完整拼音和逐字拼音首字母的转换结果。
     */
    public static void main(String[] args) {
        String str = "唐代诗人李白-libai";
        System.out.println(PinYinUtils.toHanyuPinyin(str));
        System.out.println(PinYinUtils.getFirstLetter(str));
    }

    /**
     * 将字符串中的汉字逐个转换为拼音。
     *
     * <p>输入首尾空白会先被 {@link String#trim()} 去除；之后每个属于
     * {@code \u4E00-\u9FA5} 范围的字符转换为不带声调的小写拼音，其他字符
     * （例如英文字母、数字、连字符和内部空格）原样追加。多音字仅采用 pinyin4j
     * 返回的第一个读音，不会结合上下文消歧。</p>
     *
     * <p>如果转换过程抛出格式异常，方法会记录错误并返回已经累计的部分结果。</p>
     *
     * @param hanzi 待转换字符串；{@code null} 或空字符串返回空字符串
     * @return 按字符拼接得到的拼音字符串；非汉字字符保持原样
     */
    public static String toHanyuPinyin(String hanzi) {
        // 先处理 null/空字符串；trim 后若只剩空白，字符数组为空，最终同样返回空串。
        if(StringUtils.isEmpty(hanzi)) return "";
        char[] chars = hanzi.trim().toCharArray();
        // 累加每个字符对应的拼音或原字符。
        String hanyupinyin = "";

        // 配置 pinyin4j 的输出格式：小写、不带声调，并用 v 表示 ü。
        HanyuPinyinOutputFormat defaultFormat = new HanyuPinyinOutputFormat();
        // LOWERCASE 输出小写；也可以选择 UPPERCASE 输出大写。
        defaultFormat.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        // 声调选项还包括音调符号和数字声调；本工具选择不输出声调。
        defaultFormat.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        // ü 可以输出为 v、u: 或 ü；这里采用常见的 v 形式（例如 lü 输出为 lv）。
        defaultFormat.setVCharType(HanyuPinyinVCharType.WITH_V);

        // 当前方法仅将这个基本汉字区间内的单个字符送入拼音转换。
        String hanziRegex = "[\\u4E00-\\u9FA5]+";

        try {
            for (int i = 0; i < chars.length; i++) {
                // matches 会要求整个字符串匹配；这里每次只检查一个 char。
                if (String.valueOf(chars[i]).matches(hanziRegex)) {
                    // pinyin4j 对多音字可能返回多个读音；[0] 表示固定取第一个。
                    hanyupinyin += PinyinHelper
                            .toHanyuPinyinStringArray(chars[i], defaultFormat)[0];
                } else {
                    // 标点、拉丁字母、数字等非目标汉字字符不转换，直接保留。
                    hanyupinyin += chars[i];
                }
            }
        } catch (BadHanyuPinyinOutputFormatCombination e) {
            // 异常发生时循环终止；返回值会是此前已处理字符对应的部分结果。
            log.error("字符不能转成汉语拼音");
        }

        return hanyupinyin;
    }

    /**
     * 将字符串中的每个汉字替换为其拼音的首字母。
     *
     * <p>此方法不是只处理输入的第一个字符：它遍历整个字符串，将每个
     * {@code \u4E00-\u9FA5} 范围内的汉字替换为小写拼音首字母；非汉字字符原样保留。
     * 输入首尾空白会先被 {@link String#trim()} 去除。多音字采用 pinyin4j 返回的
     * 第一个读音，且不带声调。</p>
     *
     * <p>例如 {@code "唐A"} 会得到类似 {@code "tA"} 的结果（拉丁字母 {@code A} 原样保留）。
     * 若转换过程抛出格式
     * 异常，方法会记录错误并返回已经累计的部分结果。注意：当前实现先对输入执行
     * {@code trim()}，但之后会访问首字符；因此仅包含空白字符的输入会导致数组下标异常。</p>
     *
     * @param hanzi 待处理字符串；{@code null} 或空字符串返回空字符串
     * @return 每个汉字对应的拼音首字母与原非汉字字符组成的字符串
     */
    public static String getFirstLetter(String hanzi) {
        if(StringUtils.isEmpty(hanzi)) return "";
        char[] chars = hanzi.trim().toCharArray();
        // 使用 StringBuilder 累加转换结果，避免循环中反复创建字符串。
        StringBuilder firstPinyin = new StringBuilder();

        // 此方法只需要小写且不带声调的拼音，之后从拼音中取首字符。
        HanyuPinyinOutputFormat defaultFormat = new HanyuPinyinOutputFormat();
        defaultFormat.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        defaultFormat.setToneType(HanyuPinyinToneType.WITHOUT_TONE);

        try {
            // 以下局部变量没有参与后续转换逻辑；其中 chars[0] 的读取意味着纯空白输入会越界。
            String str = String.valueOf(chars[0]);
            String hanziRegex = "[\\u4E00-\\u9FA5]+";
            String numberRegex = "[0-9]+";
            String charRegex = "[a-zA-Z]+";

            for (int i = 0, len = chars.length; i < len; i++) {
                // 只有指定范围内的汉字会转换；数字、字母、标点等均原样保留。
                if (Character.toString(chars[i]).matches("[\\u4E00-\\u9FA5]+")) {
                    // 多音字取 pinyin4j 返回数组中的第一个读音，再追加其首字母。
                    String[] pys = PinyinHelper.toHanyuPinyinStringArray(chars[i], defaultFormat);
                    firstPinyin.append(pys[0].charAt(0));
                } else {
                    firstPinyin.append(chars[i]);
                }
            }
        } catch (BadHanyuPinyinOutputFormatCombination e) {
            // 异常发生时停止遍历，保留已经追加到结果中的内容。
            log.error("字符不能转为汉语拼音");
        }

        return firstPinyin.toString();
    }
}
