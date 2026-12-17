package pl.marketingshop.budget;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BudgetTransactionRepository extends JpaRepository<BudgetTransaction, Long> {

    List<BudgetTransaction> findByCompanyIdAndUserIdOrderByCreatedAtDescIdDesc(Long companyId, Long userId);
}
