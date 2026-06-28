package transactionimport.application.input;

import java.util.List;

/**
 * 取引明細CSVを、アプリケーションが扱う入力行として読み込む契約。
 */
public interface TransactionCsvReader {

	// Implementation Technique 20:
	// 抽象クラスではなくinterfaceでCSV読込の契約だけを表す
	// Implementation Technique 21:
	// 後からdefault methodを足して責務を増やさず、小さな契約に保つ
	/**
	 * 指定されたCSVを読み込み、ヘッダーを除いたデータ行を返す。
	 *
	 * @param fileName 読み込むCSVファイル名。null不可。
	 * @return データ行の一覧。0件の場合もnullではなく空Listを返す。
	 * @throws CsvReadException CSVリソースが存在しない、または読み込めない場合。
	 */
	List<TransactionCsvLine> readRows(String fileName);
}
