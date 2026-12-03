package com.atguigu.tingshu.common.util;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 随机数及随机抽样工具。
 *
 * <p>提供固定长度的十进制随机数字符串，以及从列表中不重复抽取若干元素的方法。
 * 这里的“不重复”指不重复抽取同一个列表位置；如果输入列表自身包含相同值，结果中
 * 仍可能出现相同值。</p>
 *
 * <p>本工具使用普通伪随机数生成器，不应用于密码、令牌等需要密码学安全随机数的场景。
 * 此外，数字格式化器是共享的 {@link DecimalFormat} 实例；该类不是线程安全的，因此
 * 并发调用生成数字字符串的方法时可能发生格式化状态竞争。</p>
 * 
 * @author qianyi
 *
 */
public class RandomUtil {

	/**
	 * 类内方法共用的伪随机数生成器，用于生成随机整数和打乱列表下标。
	 */
	private static final Random random = new Random();

	/**
	 * 将整数格式化为至少四位数字，不足位数时在左侧补零。
	 */
	private static final DecimalFormat fourdf = new DecimalFormat("0000");

	/**
	 * 将整数格式化为至少六位数字，不足位数时在左侧补零。
	 */
	private static final DecimalFormat sixdf = new DecimalFormat("000000");

	/**
	 * 生成一个四位十进制随机数字符串。
	 *
	 * <p>随机整数范围为 {@code 0} 到 {@code 9999}（包含边界），并以字符串形式返回；
	 * 结果不足四位时左侧补 {@code 0}，例如 {@code 42} 格式化为 {@code "0042"}。</p>
	 *
	 * @return 长度为四的数字字符串，范围为 {@code "0000"} 到 {@code "9999"}
	 */
	public static String getFourBitRandom() {
		return fourdf.format(random.nextInt(10000));
	}

	/**
	 * 生成一个六位十进制随机数字符串。
	 *
	 * <p>随机整数范围为 {@code 0} 到 {@code 999999}（包含边界），并以字符串形式返回；
	 * 结果不足六位时左侧补 {@code 0}。</p>
	 *
	 * @return 长度为六的数字字符串，范围为 {@code "000000"} 到 {@code "999999"}
	 */
	public static String getSixBitRandom() {
		return sixdf.format(random.nextInt(1000000));
	}

	/**
	 * 从列表中随机抽取至多 {@code n} 个元素，不重复抽取列表位置。
	 *
	 * <p>方法先生成覆盖所有原始列表位置的下标列表，再对下标进行随机洗牌，并依次
	 * 取前若干个下标对应的元素。因而每个位置被选中的机会相同，且同一位置最多选中
	 * 一次。若源列表中不同位置存有相同值，这些相同值仍可能同时出现在结果中。</p>
	 *
	 * <p>对于 {@code null}、空列表或非正数 {@code n}，返回空列表；当 {@code n}
	 * 大于列表大小时，返回列表中的全部元素（顺序随机）。此方法不会修改传入的列表。</p>
	 *
	 * @param list 待抽样的源列表
	 * @param n    希望抽取的元素个数
	 * @return 随机抽样结果；返回数量为 {@code min(n, list.size())}，无有效输入时为空列表
	 */
	public static ArrayList getRandom(List list, int n) {

		// 统一创建结果容器；遇到无效输入时直接返回空结果。
		ArrayList r = new ArrayList();

		if (list == null || list.isEmpty() || n <= 0) {
			return r;
		}

		// 先建立 0 到 list.size()-1 的下标集合。随机选择下标而不是按元素值去重，
		// 因此既能处理列表中重复值，也能保证每个原始位置最多抽取一次。
		List<Integer> indexList = new ArrayList<>(list.size());
		for (int i = 0; i < list.size(); i++) {
			indexList.add(i);
		}
		// 将下标随机排列；遍历排列的前 count 项即可完成等概率、不重复的位置抽样。
		Collections.shuffle(indexList, random);

		// 请求数量不能超过源列表大小；请求过多时最多返回全部元素。
		int count = Math.min(n, list.size());
		for (int i = 0; i < count; i++) {
			// 使用打乱后的下标从原列表取值，保留原列表中的元素对象和值。
			r.add(list.get(indexList.get(i)));
		}
		return r;
	}
}
