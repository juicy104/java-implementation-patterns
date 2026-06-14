package transactionimport.application.service;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import transactionimport.application.port.CsvRow;
import transactionimport.application.port.TransactionCsvReader;
import transactionimport.application.report.ImportReport;
import transactionimport.application.validation.TransactionValidator;
import transactionimport.domain.ImportResult;
import transactionimport.domain.TransactionRecord;
import transactionimport.util.CsvUtils;

@Service
// Lombokの@RequiredArgsConstructorは、private finalフィールドを引数に取るコンストラクタを生成する
@RequiredArgsConstructor
// Implementation Technique 19:
// 継承を前提に設計していないためfinalにし、拡張ではなく委譲で処理を組み立てる
public final class TransactionImportService {

	// Implementation Technique 15:
	// フィールドはprivate finalにし、クラス外から直接触れる状態を増やさない
	private final TransactionCsvReader csvReader;
	private final TransactionValidator validator;

	// Implementation Technique 18:
	// 継承ではなくコンポジションにより、CSV読込と検証処理へ委譲する
	// 依存性注入により実装差し替え・テスト容易性を向上させる
	// Lombokの@RequiredArgsConstructorが、下記と同等のコンストラクタを生成する
	// public TransactionImportService(
	// 		TransactionCsvReader csvReader,
	// 		TransactionValidator validator) {
	// 	this.csvReader = csvReader;
	// 	this.validator = validator;
	// }

	public ImportReport importFile(TransactionImportOptions options) {
		// Implementation Technique 26:
		// raw typeは使わず、List<ImportResult>として要素型を明示する
		// Implementation Technique 28:
		// ジェネリックな値の集まりは配列ではなくListで扱う
		// 右辺のnew ArrayList<>()はdiamond演算子で、左辺の型からImportResultを推論できる
		List<ImportResult> results = new ArrayList<>();

		for (CsvRow row : csvReader.readRows(options.fileName())) {
			results.add(importLine(row));
		}
		return ImportReport.from(results);
	}

	// Implementation Technique 15:
	// ユースケース内部だけで使う補助処理はprivateにし、public APIを増やさない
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
