package transactionimport.application.input;

public record TransactionCsvLine(
		int lineNumber,
		String line
) {
}
