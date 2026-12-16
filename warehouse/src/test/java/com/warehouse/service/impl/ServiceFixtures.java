package com.warehouse.service.impl;

import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import com.warehouse.entity.User;
import com.warehouse.repository.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Dựng sẵn các service để viết unit test, dùng chung cho mọi module.
 *
 * <p>Các lớp phụ trợ (StockLedger, StorageRules, AccountActor, StockWriteLock, PickingPlanner) chỉ dùng
 * được trong package {@code com.warehouse.service.impl}, nên test của từng module (đặt ở
 * {@code com.warehouse.<module>}) lấy service qua các hàm ở đây. Repository là mock của Mockito;
 * StockLedger, StorageRules, PickingPlanner là bản thật để test chạy đúng nghiệp vụ tồn kho;
 * StockWriteLock là mock (không cần khóa khi test).
 */
public final class ServiceFixtures {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** Thời điểm mặc định của test: 01/12/2026 10:00 (cùng ngày với tài liệu kiểm thử). */
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 10, 0);

    private ServiceFixtures() {}

    /** Mock cho mọi repository; save/saveAll trả lại chính đối tượng được lưu. */
    public static final class Repos {
        public final UserRepository users = mock(UserRepository.class);
        public final ProductRepository products = mock(ProductRepository.class);
        public final SupplierRepository suppliers = mock(SupplierRepository.class);
        public final LocationRepository locations = mock(LocationRepository.class);
        public final BatchRepository batches = mock(BatchRepository.class);
        public final InventoryRepository inventory = mock(InventoryRepository.class);
        public final InventoryMovementRepository movements = mock(InventoryMovementRepository.class);
        public final InboundOrderRepository inboundOrders = mock(InboundOrderRepository.class);
        public final InboundItemRepository inboundItems = mock(InboundItemRepository.class);
        public final OutboundOrderRepository outboundOrders = mock(OutboundOrderRepository.class);
        public final OutboundItemRepository outboundItems = mock(OutboundItemRepository.class);
        public final ShipmentRepository shipments = mock(ShipmentRepository.class);

        public Repos() {
            List.of(users, products, suppliers, locations, batches, inventory, inboundOrders, inboundItems,
                    outboundOrders, outboundItems, shipments)
                    .forEach(Repos::echoSaves);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void echoSaves(JpaRepository repository) {
            lenient().when(repository.save(any())).thenAnswer(returnsFirstArg());
            lenient().when(repository.saveAll(anyIterable())).thenAnswer(call -> {
                List<Object> saved = new ArrayList<>();
                ((Iterable<Object>) call.getArgument(0)).forEach(saved::add);
                return saved;
            });
        }
    }

    public static Clock clockAt(LocalDateTime time) {
        return Clock.fixed(time.atZone(ZONE).toInstant(), ZONE);
    }

    public static Clock clock() {
        return clockAt(NOW);
    }

    /** Đăng nhập giả: đặt tài khoản vào SecurityContext và cho repository trả về đúng tài khoản đó. */
    public static void signIn(Repos repos, User user) {
        knows(repos, user);
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))));
    }

    /** Cho repository tìm được tài khoản theo tên đăng nhập (không phân biệt hoa thường) và theo id. */
    public static void knows(Repos repos, User user) {
        lenient().when(repos.users.findByUsernameIgnoreCase(org.mockito.ArgumentMatchers.argThat(
                name -> name != null && name.equalsIgnoreCase(user.getUsername())))).thenReturn(Optional.of(user));
        lenient().when(repos.users.findById(user.getId())).thenReturn(Optional.of(user));
    }

    public static void signOut() {
        SecurityContextHolder.clearContext();
    }

    // ----- Dựng service -----

    public static UserServiceImpl userService(Repos r, PasswordEncoder passwords) {
        return new UserServiceImpl(r.users, passwords, clock(), actor(r), lock());
    }

    public static SupplierServiceImpl supplierService(Repos r) {
        return new SupplierServiceImpl(r.suppliers, lock());
    }

    public static ProductServiceImpl productService(Repos r) {
        return new ProductServiceImpl(r.products, r.suppliers, lock(), storage(r));
    }

    public static LocationServiceImpl locationService(Repos r) {
        return new LocationServiceImpl(r.locations, r.inventory, r.products, storage(r), lock());
    }

    public static InboundOrderServiceImpl inboundService(Repos r) {
        return new InboundOrderServiceImpl(r.inboundOrders, r.inboundItems, r.suppliers, r.products, r.batches,
                r.locations, lock(), actor(r), ledger(r), storage(r));
    }

    public static OutboundOrderServiceImpl outboundService(Repos r) {
        return outboundService(r, mock(ApplicationEventPublisher.class));
    }

    public static OutboundOrderServiceImpl outboundService(Repos r, ApplicationEventPublisher events) {
        StockLedger ledger = ledger(r);
        return new OutboundOrderServiceImpl(r.outboundOrders, r.outboundItems, r.products, r.shipments, actor(r),
                new PickingPlanner(r.inventory, ledger, storage(r)), lock(), ledger, events);
    }

    public static ShipmentServiceImpl shipmentService(Repos r) {
        return new ShipmentServiceImpl(r.shipments, r.outboundOrders, r.users, actor(r), lock(), clock());
    }

    public static MovementServiceImpl movementService(Repos r) {
        return new MovementServiceImpl(r.movements, r.batches, r.locations, ledger(r), actor(r), lock());
    }

    public static InventoryServiceImpl inventoryService(Repos r) {
        return new InventoryServiceImpl(r.inventory, ledger(r));
    }

    public static BatchServiceImpl batchService(Repos r) {
        return new BatchServiceImpl(r.batches, r.inventory, r.products, r.movements, ledger(r));
    }

    public static ReportServiceImpl reportService(Repos r) {
        return new ReportServiceImpl(r.movements, r.products, r.outboundOrders, batchService(r), clock());
    }

    private static StockWriteLock lock() {
        return mock(StockWriteLock.class);
    }

    private static AccountActor actor(Repos r) {
        return new AccountActor(r.users);
    }

    private static StorageRules storage(Repos r) {
        return new StorageRules(r.inventory);
    }

    private static StockLedger ledger(Repos r) {
        return new StockLedger(r.inventory, r.movements, storage(r), clock(), mock(StocktakeGuard.class));
    }
}
