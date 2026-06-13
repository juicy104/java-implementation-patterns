package transactionimport.application.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import transactionimport.domain.TransactionRecord;

class TransactionValidatorTests {

	private final TransactionValidator validator = new DefaultTransactionValidator();

	@Test
	void acceptsValidTransaction() {
		TransactionRecord record = TransactionRecord.fromCsvColumns(List.of(
				"tx-001", "card-001", "m-001", "Amazon", "3200", "JPY", "2026-06-01", "APPROVED"));

		assertThat(validator.validate(record)).isEmpty();
	}

	@Test
	void acceptsAnotherCsvTransaction() {
		TransactionRecord record = TransactionRecord.fromCsvColumns(List.of(
				"tx-010", "card-010", "m-010", "Books", "1500", "JPY", "2026-06-03", "APPROVED"));

		assertThat(validator.validate(record)).isEmpty();
	}

	@Test
	void rejectsNegativeAmountAndBlankMerchantName() {
		TransactionRecord record = TransactionRecord.fromCsvColumns(List.of(
				"tx-003", "card-003", "m-003", "", "-1200", "JPY", "2026-06-01", "APPROVED"));

		assertThat(validator.validate(record))
				.contains("required text field is blank", "amount must be positive");
	}
}
