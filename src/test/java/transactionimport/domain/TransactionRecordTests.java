package transactionimport.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class TransactionRecordTests {

	@Test
	void usesRecordProvidedValueObjectIdentity() {
		TransactionRecord left = sample("tx-001", "Amazon", "3200", "2026-06-01");
		TransactionRecord right = sample("tx-001", "Amazon", "3200", "2026-06-01");
		TransactionRecord differentAmount = sample("tx-001", "Amazon", "3300", "2026-06-01");

		assertThat(left).isEqualTo(right);
		assertThat(left.hashCode()).isEqualTo(right.hashCode());
		assertThat(left).isNotEqualTo(differentAmount);
	}

	@Test
	void usesRecordProvidedDebugString() {
		TransactionRecord record = sample("tx-001", "Amazon", "3200", "2026-06-01");

		assertThat(record.toString())
				.contains("transactionId=tx-001", "cardId=card-001", "merchantName=Amazon")
				.doesNotContain("rawLine");
	}

	@Test
	void ordersByTransactionDateThenTransactionId() {
		TransactionRecord older = sample("tx-002", "Starbucks", "680", "2026-06-01");
		TransactionRecord newer = sample("tx-001", "Amazon", "3200", "2026-06-02");
		TransactionRecord sameDateLowerId = sample("tx-001", "Amazon", "3200", "2026-06-01");

		assertThat(List.of(older, newer, sameDateLowerId).stream().sorted().toList())
				.containsExactly(sameDateLowerId, older, newer);
	}

	@Test
	void rejectsBlankRequiredTextOnCreation() {
		assertThatThrownBy(() -> TransactionRecord.fromCsvColumns(List.of(
				"tx-003", "card-003", "m-003", "", "1200", "JPY", "2026-06-01", "APPROVED")))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("merchantName must not be blank");
	}

	@Test
	void rejectsNonPositiveAmountOnCreation() {
		assertThatThrownBy(() -> TransactionRecord.fromCsvColumns(List.of(
				"tx-003", "card-003", "m-003", "Unknown Shop", "-1200", "JPY", "2026-06-01", "APPROVED")))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("amount must be positive");
	}

	private TransactionRecord sample(String transactionId, String merchantName, String amount, String transactionDate) {
		return TransactionRecord.fromCsvColumns(List.of(
				transactionId,
				"card-001",
				"m-001",
				merchantName,
				amount,
				"JPY",
				transactionDate,
				"APPROVED"));
	}
}
