package transactionimport.application.report;

import java.util.List;
import transactionimport.domain.ImportResult;

public record ImportReport(
		int totalCount,
		int successCount,
		int failureCount,
		List<ImportResult> failureResults
) {

	// 集計結果を作る意図をfromという名前で表し、呼び出し側に生成手順を隠す
	public static ImportReport from(List<ImportResult> results) {
		List<ImportResult> failures = results.stream()
				.filter(ImportResult::isFailure)
				// レポート出力ではTransactionRecordの自然順序を利用して失敗結果を並べる
				.sorted(ImportResult.reportOrder())
				.toList();

		return new ImportReport(
				results.size(),
				results.size() - failures.size(),
				failures.size(),
				List.copyOf(failures));
	}

	// recordは標準toStringを持つため、この集計DTOでは自前実装しない
}
