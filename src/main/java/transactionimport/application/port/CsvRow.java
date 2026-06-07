package transactionimport.application.port;

public record CsvRow(
		int lineNumber,
		String line
) {
}
