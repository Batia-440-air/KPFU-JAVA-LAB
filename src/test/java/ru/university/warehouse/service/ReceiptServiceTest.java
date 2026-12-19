package ru.university.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ru.university.warehouse.dto.ReceiptRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.GoodsReceipt;
import ru.university.warehouse.model.ReceiptStatus;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.ReceiptRepository;
import ru.university.warehouse.repository.SupplierRepository;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceTest {

    @Mock
    private ReceiptRepository receipts;

    @Mock
    private ClothesRepository clothes;

    @Mock
    private SupplierRepository suppliers;

    @InjectMocks
    private ReceiptService service;

    @Mock
    private StockMovementService stock;

    private Supplier supplier;
    private Clothes tshirt;
    private User employee;

    @BeforeEach
    void setUp() {
        supplier = new Supplier(1L, "ООО Малыш-Текстиль", "+7 495 123-45-67");
        tshirt = Clothes.builder()
                .id(10L)
                .title("Футболка детская")
                .size("104")
                .quantity(12)
                .price(new BigDecimal("590.00"))
                .status(ClothesStatus.IN_STOCK)
                .build();
        employee = User.builder().id(3L).username("admin").password("x").build();
    }

    // Сервис ищет товар через requireForUpdate — default-метод репозитория.
    // Вызываем его настоящую реализацию, а подменяем только findForUpdate.
    private void requireForUpdateCallsRealMethod() {
        when(clothes.requireForUpdate(any())).thenCallRealMethod();
    }

    @Test
    @DisplayName("create: должен создать накладную, посчитать сумму и увеличить остаток товара")
    void create_WhenDataValid_ShouldSaveReceiptAndIncreaseQuantity() {
        ReceiptRequest request = new ReceiptRequest(1L, LocalDate.of(2026, 12, 5), 10L, 5);
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        requireForUpdateCallsRealMethod();
        when(clothes.findForUpdate(10L)).thenReturn(Optional.of(tshirt));
        when(receipts.save(any(GoodsReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GoodsReceipt result = service.create(request, employee);

        // остаток 12 + 5
        assertEquals(17, tshirt.getQuantity());
        assertEquals(supplier, result.getSupplier());
        assertEquals(LocalDate.of(2026, 12, 5), result.getReceiptDate());
        assertEquals("admin", result.getUserNameCreatedBy());
        assertEquals(ReceiptStatus.ACCEPTED, result.getStatus());
        assertEquals(1, result.getItems().size());
        assertEquals(10L, result.getItems().get(0).getClothesId());
        assertEquals(new BigDecimal("590.00"), result.getItems().get(0).getUnitPrice());
        // 590.00 * 5
        assertEquals(new BigDecimal("2950.00"), result.getTotalAmount());

        ArgumentCaptor<GoodsReceipt> captor = ArgumentCaptor.forClass(GoodsReceipt.class);
        verify(receipts).save(captor.capture());
        assertSame(result, captor.getValue());
    }

    @Test
    @DisplayName("create: товар с нулевым остатком после прихода получает статус IN_STOCK")
    void create_WhenClothesWasOutOfStock_ShouldBecomeInStock() {
        tshirt.setQuantity(0);
        ReceiptRequest request = new ReceiptRequest(1L, LocalDate.of(2026, 12, 5), 10L, 3);
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        requireForUpdateCallsRealMethod();
        when(clothes.findForUpdate(10L)).thenReturn(Optional.of(tshirt));
        when(receipts.save(any(GoodsReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(request, employee);

        assertEquals(3, tshirt.getQuantity());
        assertEquals(ClothesStatus.IN_STOCK, tshirt.getStatus());
    }

    @Test
    @DisplayName("create: должен выбрасывать ResourceNotFoundException, если поставщик не найден")
    void create_WhenSupplierNotFound_ShouldThrowException() {
        ReceiptRequest request = new ReceiptRequest(99L, LocalDate.of(2026, 12, 5), 10L, 5);
        when(suppliers.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.create(request, employee));

        assertEquals("Поставщик не найден", exception.getMessage());
        verify(clothes, never()).findForUpdate(any());
        verify(receipts, never()).save(any());
    }

    @Test
    @DisplayName("create: должен выбрасывать ResourceNotFoundException, если товар не найден")
    void create_WhenClothesNotFound_ShouldThrowException() {
        ReceiptRequest request = new ReceiptRequest(1L, LocalDate.of(2026, 12, 5), 99L, 5);
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        requireForUpdateCallsRealMethod();
        when(clothes.findForUpdate(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.create(request, employee));

        assertEquals("Товар не найден", exception.getMessage());
        verify(receipts, never()).save(any());
    }

    @Test
    @DisplayName("create: должен выбрасывать 400, если остаток превысит максимальное значение")
    void create_WhenQuantityOverflow_ShouldThrowBadRequest() {
        tshirt.setQuantity(Integer.MAX_VALUE);
        ReceiptRequest request = new ReceiptRequest(1L, LocalDate.of(2026, 12, 5), 10L, 1);
        when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));
        requireForUpdateCallsRealMethod();
        when(clothes.findForUpdate(10L)).thenReturn(Optional.of(tshirt));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(request, employee));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Превышен максимальный остаток", exception.getReason());
        assertEquals(Integer.MAX_VALUE, tshirt.getQuantity());
        verify(receipts, never()).save(any());
    }

    @Test
    @DisplayName("getById: должен возвращать накладную, если она найдена")
    void getById_WhenExists_ShouldReturnReceipt() {
        GoodsReceipt receipt = new GoodsReceipt(supplier, LocalDate.of(2026, 12, 5), employee);
        when(receipts.findById(7L)).thenReturn(Optional.of(receipt));

        GoodsReceipt result = service.getById(7L);

        assertSame(receipt, result);
        verify(receipts).findById(7L);
    }

    @Test
    @DisplayName("getById: должен выбрасывать ResourceNotFoundException, если накладной нет")
    void getById_WhenNotExists_ShouldThrowException() {
        when(receipts.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.getById(99L));

        assertEquals("Накладная не найдена", exception.getMessage());
    }
}
