package transactionimport.domain;

import java.util.Comparator;
import java.util.List;

public record ImportResult(
		int lineNumber,
		TransactionRecord record,
		String rawLine,
		List<String> messages
) {

	// コンストラクタではなくstatic factory methodを使い、生成意図を名前で表現する
	public static ImportResult success(int lineNumber, TransactionRecord record) {
		return new ImportResult(lineNumber, record, "", List.of());
	}

	public static ImportResult failure(int lineNumber, TransactionRecord record, List<String> messages) {
		return new ImportResult(lineNumber, record, "", List.copyOf(messages));
	}

	public static ImportResult parseFailure(int lineNumber, String rawLine, String message) {
		return new ImportResult(lineNumber, null, rawLine, List.of(message));
	}

	public boolean isFailure() {
		return !messages.isEmpty();
	}

	public String transactionId() {
		return record == null ? "(unparsed)" : record.transactionId();
	}

	public static Comparator<ImportResult> reportOrder() {
		return (left, right) -> {
			if (left.record != null && right.record != null) {
				return left.record.compareTo(right.record);
			}
			return Integer.compare(left.lineNumber, right.lineNumber);
		};
	}

	// ログ・デバッグ時に意味が分かるようtoStringを実装する
	// parse失敗時のrawLineは入力値を丸ごと含むため、ここでは出力しない
	// コード生成ツールを使う場合も、同様に除外対象を明示する
	@Override
	public String toString() {
		return "ImportResult{"
				+ "lineNumber=" + lineNumber
				+ ", transactionId='" + transactionId() + '\''
				+ ", failure=" + isFailure()
				+ ", messages=" + messages
				+ '}';
	}
}
