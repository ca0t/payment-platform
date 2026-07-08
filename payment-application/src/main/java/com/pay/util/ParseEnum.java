package com.pay.util;


import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ParseEnum
 *
 * @author wangyi.
 * @date 2026/5/13 10:35
 */


public class ParseEnum {
	public static <T extends Enum<T>> Set<T> csv(String csv, Class<T> type) {
		if (StringUtils.isBlank(csv)) {
			return Collections.emptySet();
		}
		Set<T> result = new LinkedHashSet<>();
		for (String item : csv.split(",")) {
			try {
				result.add(Enum.valueOf(type, item.trim()));
			} catch (Exception ignored) {
			}
		}
		return Collections.unmodifiableSet(result);
	}
}
