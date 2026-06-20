package transactionimport.application.input;

import java.util.List;

public interface TransactionCsvReader {

	// Implementation Technique 20:
	// 抽象クラスではなくinterfaceでCSV読込の契約だけを表す
	// Implementation Technique 21:
	// 後からdefault methodを足して責務を増やさず、小さな契約に保つ
	List<TransactionCsvLine> readRows(String fileName);
}
