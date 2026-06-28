package transactionimport.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Implementation Technique 16:
// publicな値オブジェクトではフィールドを直接公開せず、recordのアクセサで必要な値だけ公開する
// Implementation Technique 17:
// recordを使い、生成後に状態が変わらない値オブジェクトとして扱う
/**
 * CSVから生成される取引明細の値オブジェクト。
 *
 * <p>生成時に必須項目、金額、日付、enum値を検査し、不完全な明細を作らない。</p>
 */
public record TransactionRecord(
		String transactionId,
		String cardId,
		String merchantId,
		String merchantName,
		BigDecimal amount,
		CurrencyCode currency,
		LocalDate transactionDate,
		TransactionStatus status
) implements Comparable<TransactionRecord> {

	private static final int COLUMN_COUNT = 8;
	// Implementation Technique 22:
	// interfaceを定数置き場にせず、利用するクラス内のprivate static final定数として閉じ込める
	// 再利用可能なオブジェクトはstatic finalで保持し、不要な生成を避ける
	private static final DateTimeFormatter CSV_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

	public TransactionRecord {
		requireText(transactionId, "transactionId");
		requireText(cardId, "cardId");
		requireText(merchantId, "merchantId");
		requireText(merchantName, "merchantName");

		Objects.requireNonNull(amount, "amount");
		Objects.requireNonNull(currency, "currency");
		Objects.requireNonNull(transactionDate, "transactionDate");
		Objects.requireNonNull(status, "status");
		if (amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("amount must be positive");
		}
	}

	// コンストラクタではなくstatic factory methodを使い、生成意図を名前で表現する
	/**
	 * CSV列から取引明細を生成する。
	 *
	 * @param columns ヘッダーを除いた1行分のCSV列。null不可、8列必須。
	 * @return 生成された取引明細。
	 * @throws IllegalArgumentException CSV列数、必須項目、金額、通貨、日付、ステータスが不正な場合。
	 */
	public static TransactionRecord fromCsvColumns(List<String> columns) {
		columns = List.copyOf(Objects.requireNonNull(columns, "columns"));
		if (columns.size() != COLUMN_COUNT) {
			throw new IllegalArgumentException("Expected " + COLUMN_COUNT + " columns but got " + columns.size());
		}

		return new TransactionRecord(
				columns.get(0),
				columns.get(1),
				columns.get(2),
				columns.get(3),
				// 金額はfloat/doubleではなく、正確な数値型のBigDecimalへ変換する
				new BigDecimal(columns.get(4)),
				// CSV上はStringでも、アプリ内部ではenumや日付型として扱う
				CurrencyCode.fromCsvValue(columns.get(5)),
				LocalDate.parse(columns.get(6), CSV_DATE_FORMATTER),
				TransactionStatus.fromCsvValue(columns.get(7)));
	}

	private static void requireText(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(fieldName + " must not be blank");
		}
	}

	// recordの標準toStringで状態は読めるため、このCSV行表現では自前実装しない
	// 将来、機微情報を含む場合はマスクしたtoStringを明示的に実装する

	// 取引明細の自然順序をtransactionDate, transactionIdの順として定義する
	// record標準equalsと矛盾しにくいよう、同じ日付・IDの場合は残りのフィールドもタイブレークに使う
	@Override
	public int compareTo(TransactionRecord other) {
		// Method reference:
		// TransactionRecord::cardId は、(left, right) -> left.cardId().compareTo(right.cardId())相当の比較キー指定
		int result = Comparator.comparing(TransactionRecord::transactionDate)
				.thenComparing(TransactionRecord::transactionId)
				.thenComparing(TransactionRecord::cardId)
				.thenComparing(TransactionRecord::merchantId)
				.thenComparing(TransactionRecord::merchantName)
				.thenComparing(TransactionRecord::amount)
				.thenComparing(TransactionRecord::currency)
				.thenComparing(TransactionRecord::status)
				.compare(this, other);
		if (result != 0) {
			return result;
		}
		return amount.toPlainString().compareTo(other.amount.toPlainString());
	}
}
