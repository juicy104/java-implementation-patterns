package transactionimport.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Implementation Technique 17:
// 処理結果はrecordで不変にし、メッセージListは生成時に防御的コピーする
/**
 * CSV 1行ごとのインポート結果。
 *
 * <p>成功時はrecordを持ち、CSVパースや生成に失敗した場合はrawLineとmessagesを持つ。</p>
 */
public record ImportResult(
		int lineNumber,
		TransactionRecord record,
		String rawLine,
		List<String> messages
) {

	// Optionalでは失敗理由や行番号を表せないため、CSV 1行の成功/失敗はResult型として保持する
	public ImportResult {
		if (lineNumber < 2) {
			throw new IllegalArgumentException("lineNumber must point to a data row");
		}
		rawLine = Objects.requireNonNull(rawLine, "rawLine");
		messages = List.copyOf(Objects.requireNonNull(messages, "messages"));
	}

	// コンストラクタではなくstatic factory methodを使い、生成意図を名前で表現する
	public static ImportResult success(int lineNumber, TransactionRecord record) {
		return new ImportResult(lineNumber, Objects.requireNonNull(record, "record"), "", List.of());
	}

	public static ImportResult failure(int lineNumber, TransactionRecord record, List<String> messages) {
		return new ImportResult(lineNumber, Objects.requireNonNull(record, "record"), "", messages);
	}

	public static ImportResult parseFailure(int lineNumber, String rawLine, String message) {
		return new ImportResult(lineNumber, null, rawLine, List.of(Objects.requireNonNull(message, "message")));
	}

	public boolean isFailure() {
		return !messages.isEmpty();
	}

	// Implementation Technique 23:
	// 成功・失敗で振る舞いが増え続けるなら、タグ判定ではなくクラス分離を検討する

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
