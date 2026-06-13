package transactionimport.application.validation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import transactionimport.domain.TransactionRecord;

@Component
// Implementation Technique 19:
// 継承による拡張を前提にしない実装クラスはfinalにする
public final class DefaultTransactionValidator implements TransactionValidator {

	// @Overrideは実装漏れを防ぐものではないが、シグネチャずれをコンパイラに検出させるために残す
	@Override
	public List<String> validate(TransactionRecord record) {
		List<String> messages = new ArrayList<>();

		if (!record.hasRequiredText()) {
			messages.add("required text field is blank");
		}
		if (record.amount().compareTo(BigDecimal.ZERO) <= 0) {
			messages.add("amount must be positive");
		}
		if (!"JPY".equals(record.currency())) {
			messages.add("currency must be JPY");
		}

		// Implementation Technique 17:
		// 返却するListはcopyOfで不変化し、呼び出し側から内部状態を変えられないようにする
		return List.copyOf(messages);
	}
}
