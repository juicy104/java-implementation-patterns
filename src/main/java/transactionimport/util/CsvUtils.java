package transactionimport.util;

import java.util.List;

public final class CsvUtils {

	private static final String COMMA = ",";

	// Utilityクラスなのでprivate constructorでインスタンス化を防ぐ
	// トップレベルクラス自体はstaticにできず、未定義だとpublicなデフォルトコンストラクタを持つ
	private CsvUtils() {
		throw new AssertionError("No transactionimport.util.CsvUtils instances");
	}

	public static List<String> splitLine(String line) {
		return List.of(line.split(COMMA, -1));
	}
}
