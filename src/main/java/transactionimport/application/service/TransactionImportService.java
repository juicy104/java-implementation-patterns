package transactionimport.application.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import transactionimport.application.port.CsvRow;
import transactionimport.application.port.TransactionCsvReader;
import transactionimport.application.report.ImportReport;
import transactionimport.application.validation.TransactionValidator;
import transactionimport.domain.ImportResult;
import transactionimport.domain.TransactionRecord;
import transactionimport.util.CsvUtils;

@Service
public class TransactionImportService {

	private final TransactionCsvReader csvReader;
	private final TransactionValidator validator;

	// 依存性注入により実装差し替え・テスト容易性を向上させる
	public TransactionImportService(
			TransactionCsvReader csvReader,
			TransactionValidator validator) {
		this.csvReader = csvReader;
		this.validator = validator;
	}

	public ImportReport importFile(TransactionImportOptions options) {
		List<ImportResult> results = new ArrayList<>();

		for (CsvRow row : csvReader.readRows(options.fileName())) {
			results.add(importLine(row));
		}
		return ImportReport.from(results);
	}

	private ImportResult importLine(CsvRow row) {
		try {
			TransactionRecord record = TransactionRecord.fromCsvColumns(CsvUtils.splitLine(row.line()));
			List<String> validationMessages = validator.validate(record);
			if (validationMessages.isEmpty()) {
				return ImportResult.success(row.lineNumber(), record);
			}
			return ImportResult.failure(row.lineNumber(), record, validationMessages);
		} catch (IllegalArgumentException e) {
			return ImportResult.parseFailure(row.lineNumber(), row.line(), e.getMessage());
		}
	}
}
