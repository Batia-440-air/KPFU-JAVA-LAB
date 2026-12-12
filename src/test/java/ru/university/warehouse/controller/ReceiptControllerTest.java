package ru.university.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.university.warehouse.dto.ReceiptRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.GoodsReceipt;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.model.User;
import ru.university.warehouse.service.ReceiptService;

@ExtendWith(MockitoExtension.class)
class ReceiptControllerTest {

    @Mock
    private ReceiptService service;

    @InjectMocks
    private ReceiptController controller;

    private User employee;
    private GoodsReceipt receipt;

    @BeforeEach
    void setUp() {
        employee = User.builder().id(3L).username("admin").password("x").build();
        receipt = new GoodsReceipt(new Supplier(1L, "ООО Малыш-Текстиль", null), LocalDate.of(2026, 12, 5), employee);
    }

    @Test
    @DisplayName("create: должен передавать запрос и текущего сотрудника в service.create")
    void create_ShouldPassRequestAndEmployeeToService() {
        ReceiptRequest request = new ReceiptRequest(1L, LocalDate.of(2026, 12, 5), 10L, 5);
        when(service.create(request, employee)).thenReturn(receipt);

        GoodsReceipt result = controller.create(request, employee);

        assertSame(receipt, result);
        assertEquals("admin", result.getUserNameCreatedBy());
        verify(service).create(request, employee);
    }

    @Test
    @DisplayName("getById: должен вызывать service.getById и возвращать накладную")
    void getById_ShouldReturnReceipt() {
        when(service.getById(7L)).thenReturn(receipt);

        GoodsReceipt result = controller.getById(7L);

        assertSame(receipt, result);
        verify(service).getById(7L);
    }

    @Test
    @DisplayName("getById: исключение «не найдено» из сервиса должно пробрасываться дальше")
    void getById_WhenNotFound_ShouldPropagateException() {
        when(service.getById(99L)).thenThrow(new ResourceNotFoundException("Накладная не найдена"));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> controller.getById(99L));

        assertEquals("Накладная не найдена", exception.getMessage());
    }
}
