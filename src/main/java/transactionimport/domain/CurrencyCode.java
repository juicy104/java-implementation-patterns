package transactionimport.domain;

import java.util.Arrays;

// Implementation Technique 34:
// 通貨のように候補が決まる値はString定数ではなくenumで型安全に表現する
public enum CurrencyCode {

	JPY;

	public static CurrencyCode fromCsvValue(String value) {
		return Arrays.stream(values())
				.filter(currency -> currency.name().equalsIgnoreCase(value))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown currency: " + value));
	}
}
