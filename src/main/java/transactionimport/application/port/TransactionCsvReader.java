package transactionimport.application.port;

import java.util.List;

public interface TransactionCsvReader {

	List<CsvRow> readRows(String fileName);
}
