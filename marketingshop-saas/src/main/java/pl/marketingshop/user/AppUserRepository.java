package pl.marketingshop.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    List<AppUser> findByCompanyIdOrderByFullName(Long companyId);

    List<AppUser> findByCompanyIdAndRoleOrderByFullName(Long companyId, Role role);

    Optional<AppUser> findByIdAndCompanyId(Long id, Long companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id and u.company.id = :companyId")
    Optional<AppUser> lockByIdAndCompanyId(Long id, Long companyId);
}
