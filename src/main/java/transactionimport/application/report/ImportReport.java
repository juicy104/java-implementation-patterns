package transactionimport.application.report;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import transactionimport.domain.ImportResult;
import transactionimport.domain.TransactionStatus;

// Implementation Technique 16:
// publicな集計DTOではフィールドを直接公開せず、recordのアクセサで値を公開する
// Implementation Technique 17:
// failureResultsは生成時に防御的コピーし、集計結果を不変に近づける
public record ImportReport(
		int totalCount,
		int successCount,
		int failureCount,
		List<ImportResult> failureResults,
		Map<TransactionStatus, Long> statusCounts
) {

	// 集計結果を作る意図をfromという名前で表し、呼び出し側に生成手順を隠す
	public static ImportReport from(List<ImportResult> results) {
		List<ImportResult> failures = results.stream()
				.filter(ImportResult::isFailure)
				// レポート出力ではTransactionRecordの自然順序を利用して失敗結果を並べる
				.sorted(ImportResult.reportOrder())
				.toList();
		// Implementation Technique 37:
		// enumごとの集計はordinalを配列indexに使わず、EnumMapで型安全に扱う
		EnumMap<TransactionStatus, Long> statusCounts = new EnumMap<>(TransactionStatus.class);
		for (ImportResult result : results) {
			if (result.record() != null) {
				statusCounts.merge(result.record().status(), 1L, Long::sum);
			}
		}

		return new ImportReport(
				results.size(),
				results.size() - failures.size(),
				failures.size(),
				List.copyOf(failures),
				Map.copyOf(statusCounts));
	}

	// recordは標準toStringを持つため、この集計DTOでは自前実装しない
}
