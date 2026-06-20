package transactionimport.application.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import transactionimport.domain.ImportResult;
import transactionimport.domain.TransactionRecord;
import transactionimport.domain.TransactionStatus;

class ImportReportTests {

	@Test
	void sortsFailureResultsByTransactionNaturalOrder() {
		TransactionRecord newer = TransactionRecord.fromCsvColumns(List.of(
				"tx-002", "card-002", "m-002", "Starbucks", "680", "JPY", "2026-06-02", "APPROVED"));
		TransactionRecord older = TransactionRecord.fromCsvColumns(List.of(
				"tx-001", "card-001", "m-001", "Amazon", "3200", "JPY", "2026-06-01", "APPROVED"));

		ImportReport report = ImportReport.from(List.of(
				ImportResult.failure(2, newer, List.of("sample error")),
				ImportResult.failure(3, older, List.of("sample error"))));

		assertThat(report.failureResults())
				.extracting(ImportResult::transactionId)
				.containsExactly("tx-001", "tx-002");
		assertThat(report.statusCounts()).containsEntry(TransactionStatus.APPROVED, 2L);
	}
}
