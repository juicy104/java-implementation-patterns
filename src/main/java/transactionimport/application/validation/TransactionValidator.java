package transactionimport.application.validation;

import java.util.List;
import transactionimport.domain.TransactionRecord;

// Implementation Technique 20:
// 抽象クラスではなくinterfaceで検証契約を定義し、実装を差し替え可能にする
// Implementation Technique 21:
// interfaceは小さく保ち、default methodで責務を増やしすぎない
public interface TransactionValidator {

	List<String> validate(TransactionRecord record);
}
