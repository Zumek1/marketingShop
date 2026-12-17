package pl.marketingshop.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCompanyIdOrderByName(Long companyId);

    List<Product> findByCompanyIdAndActiveTrueOrderByName(Long companyId);

    Optional<Product> findByIdAndCompanyId(Long id, Long companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.company.id = :companyId")
    Optional<Product> lockByIdAndCompanyId(Long id, Long companyId);
}
