package pl.marketingshop.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    Optional<PurchaseOrder> findByIdAndCompanyId(Long id, Long companyId);

    List<PurchaseOrder> findByCompanyIdAndRequesterIdOrderByCreatedAtDesc(Long companyId, Long requesterId);

    List<PurchaseOrder> findByCompanyIdOrderByCreatedAtDesc(Long companyId);

    List<PurchaseOrder> findByCompanyIdAndStatusInOrderByCreatedAtAsc(Long companyId, Collection<OrderStatus> statuses);

    @Query("""
            select o from PurchaseOrder o
            where o.company.id = :companyId and o.requester.manager.id = :managerId
            order by o.createdAt desc""")
    List<PurchaseOrder> findForManager(Long companyId, Long managerId);
}
