package transactionimport.presentation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import transactionimport.application.report.ImportReport;
import transactionimport.application.service.TransactionImportOptions;
import transactionimport.application.service.TransactionImportService;

@Component
@Profile("transaction-import")
public class TransactionImportRunner implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(TransactionImportRunner.class);

	private final TransactionImportService importService;

	// Spring管理Beanが適切なため、独自Singletonは採用しない
	// Serviceを直接newせず、Spring DIで依存を注入する
	public TransactionImportRunner(TransactionImportService importService) {
		this.importService = importService;
	}

	@Override
	public void run(String... args) {
		TransactionImportOptions options = TransactionImportOptions.builder("sample-transactions.csv")
				.dryRun(true)
				.validateOnly(false)
				.writeToDatabase(false)
				.fetchExternalAuth(false)
				.notifyOnFailure(false)
				.build();
		ImportReport report = importService.importFile(options);

		log.info("Transaction import finished. options={}, total={}, success={}, failure={}",
				options, report.totalCount(), report.successCount(), report.failureCount());
		report.failureResults().forEach(result ->
				log.warn("Invalid transaction. line={}, transactionId={}, reasons={}",
						result.lineNumber(), result.transactionId(), result.messages()));
	}
}
