package transactionimport.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TransactionImportOptionsTests {

	@Test
	void createsDefaultDryRunOptions() {
		TransactionImportOptions options = TransactionImportOptions.defaults("sample-transactions.csv");

		assertThat(options.fileName()).isEqualTo("sample-transactions.csv");
		assertThat(options.dryRun()).isTrue();
		assertThat(options.writeToDatabase()).isFalse();
		assertThat(options.fetchExternalAuth()).isFalse();
	}

	@Test
	void usesBuilderWhenOptionalFlagsIncrease() {
		TransactionImportOptions options = TransactionImportOptions.builder("sample-transactions.csv")
				.dryRun(false)
				.validateOnly(false)
				.writeToDatabase(true)
				.fetchExternalAuth(true)
				.notifyOnFailure(true)
				.build();

		assertThat(options.writeToDatabase()).isTrue();
		assertThat(options.fetchExternalAuth()).isTrue();
		assertThat(options.notifyOnFailure()).isTrue();
	}

	@Test
	void copiesWithoutClone() {
		TransactionImportOptions original = TransactionImportOptions.defaults("sample-transactions.csv");

		TransactionImportOptions changed = original.toBuilder()
				.writeToDatabase(true)
				.build();

		assertThat(changed).isNotEqualTo(original);
		assertThat(changed.fileName()).isEqualTo(original.fileName());
	}
}
