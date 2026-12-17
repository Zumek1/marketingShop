package pl.marketingshop.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    List<EmailLog> findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);

    Optional<EmailLog> findByIdAndCompanyId(Long id, Long companyId);

    List<EmailLog> findByOrderId(Long orderId);
}
