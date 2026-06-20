package transactionimport.domain;

import java.util.Arrays;

// Implementation Technique 34:
// 取り得る値が固定されている状態はString定数ではなくenumで型安全に表現する
public enum TransactionStatus {

	APPROVED,
	DECLINED;

	public static TransactionStatus fromCsvValue(String value) {
		return Arrays.stream(values())
				.filter(status -> status.name().equalsIgnoreCase(value))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown transaction status: " + value));
	}
}
