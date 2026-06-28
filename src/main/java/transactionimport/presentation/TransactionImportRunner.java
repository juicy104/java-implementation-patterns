package transactionimport.presentation;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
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
// Lombokの@RequiredArgsConstructorは、private finalフィールドを引数に取るコンストラクタを生成する
@RequiredArgsConstructor
// Implementation Technique 19:
// 継承で拡張する起動口ではないためfinalにする
public final class TransactionImportRunner implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(TransactionImportRunner.class);

	private final TransactionImportService importService;

	// Spring管理Beanが適切なため、独自Singletonは採用しない
	// Serviceを直接newせず、Spring DIで依存を注入する
	// Lombokの@RequiredArgsConstructorが、下記と同等のコンストラクタを生成する
	// public TransactionImportRunner(TransactionImportService importService) {
	// 	this.importService = importService;
	// }

	@Override
	public void run(String... args) {
		// Implementation Technique 67:
		// 最適化は推測で始めず、まず処理時間を測定できるようにする
		Instant startedAt = Instant.now();

		TransactionImportOptions options = TransactionImportOptions.builder("sample-transactions.csv")
				.dryRun(true)
				.validateOnly(false)
				.writeToDatabase(false)
				.fetchExternalAuth(false)
				.notifyOnFailure(false)
				.build();
		ImportReport report = importService.importFile(options);
		long elapsedMillis = Duration.between(startedAt, Instant.now()).toMillis();

		log.info("Transaction import finished. options={}, total={}, success={}, failure={}, elapsedMs={}",
				options, report.totalCount(), report.successCount(), report.failureCount(), elapsedMillis);
		report.failureResults().forEach(result ->
				log.warn("Invalid transaction. line={}, transactionId={}, reasons={}",
						result.lineNumber(), result.transactionId(), result.messages()));
	}
}
