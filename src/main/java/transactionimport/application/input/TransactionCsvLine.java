package transactionimport.application.input;

import java.util.Objects;

/**
 * CSVファイル上の1データ行を表す入力値。
 *
 * @param lineNumber CSVファイル上の行番号。ヘッダー行を1行目として数える。
 * @param line CSVの生行。null不可。
 */
public record TransactionCsvLine(
		int lineNumber,
		String line
) {

	public TransactionCsvLine {
		if (lineNumber < 2) {
			throw new IllegalArgumentException("lineNumber must point to a data row");
		}
		Objects.requireNonNull(line, "line");
	}
}
