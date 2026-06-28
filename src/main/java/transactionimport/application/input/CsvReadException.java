package transactionimport.application.input;

/**
 * 取引明細CSVを読み込めない場合に投げる例外。
 *
 * <p>1行の内容不正ではなく、CSVリソース自体を読めずバッチを継続できない場合に使う。</p>
 */
public final class CsvReadException extends RuntimeException {

	public CsvReadException(String message, Throwable cause) {
		super(message, cause);
	}
}
