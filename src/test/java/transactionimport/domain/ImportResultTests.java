package transactionimport.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ImportResultTests {

	@Test
	void omitsRawLineFromDebugString() {
		ImportResult result = ImportResult.parseFailure(
				10,
				"tx-999,card-secret,m-999,Secret Shop,1000,JPY,2026-06-01,APPROVED",
				"parse error");

		assertThat(result.toString())
				.contains("lineNumber=10", "transactionId='(unparsed)'", "parse error")
				.doesNotContain("card-secret", "Secret Shop");
	}
}
