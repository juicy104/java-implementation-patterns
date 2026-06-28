package transactionimport.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import transactionimport.application.input.TransactionCsvLine;
import transactionimport.application.input.TransactionCsvReader;
import transactionimport.application.report.ImportReport;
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

	// Implementation Technique 18:
	// 継承ではなくコンポジションにより、CSV読込をTransactionCsvReaderへ委譲する
	// 依存性注入により実装差し替え・テスト容易性を向上させる
	// Lombokの@RequiredArgsConstructorが、下記と同等のコンストラクタを生成する
	// public TransactionImportService(TransactionCsvReader csvReader) {
	// 	this.csvReader = csvReader;
	// }

	/**
	 * 指定されたオプションで取引明細CSVを読み込み、行ごとの結果を集計する。
	 *
	 * @param options インポート実行オプション。null不可。
	 * @return インポート集計結果。
	 */
	public ImportReport importFile(TransactionImportOptions options) {
		Objects.requireNonNull(options, "options");

		// Implementation Technique 26:
		// raw typeは使わず、List<ImportResult>として要素型を明示する
		// Implementation Technique 28:
		// ジェネリックな値の集まりは配列ではなくListで扱う
		// 右辺のnew ArrayList<>()はdiamond演算子で、左辺の型からImportResultを推論できる
		List<ImportResult> results = new ArrayList<>();

		// Implementation Technique 45:
		// 1行ごとに例外をImportResultへ変換するため、Streamではなくfor文で明示的に扱う
		for (TransactionCsvLine line : csvReader.readRows(options.fileName())) {
			results.add(importLine(line));
		}
		return ImportReport.from(results);
	}

	// Implementation Technique 15:
	// ユースケース内部だけで使う補助処理はprivateにし、public APIを増やさない
	private ImportResult importLine(TransactionCsvLine line) {
		try {
			TransactionRecord record = TransactionRecord.fromCsvColumns(CsvUtils.splitLine(line.line()));
			return ImportResult.success(line.lineNumber(), record);
		} catch (IllegalArgumentException e) {
			// 行単位の不正は例外でバッチ全体を止めず、ImportResultとして記録する
			return ImportResult.parseFailure(line.lineNumber(), line.line(), e.getMessage());
		}
	}
}
