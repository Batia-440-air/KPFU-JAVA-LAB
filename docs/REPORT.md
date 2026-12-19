# Отчёт по семестровому проекту «Склад детской одежды»

## Текст задания

Спроектировать и разработать информационную систему бизнес-процесса «Управление складской логистикой» для магазина детской одежды. Реализовать ведение каталога, категорий, поставщиков, остатков и приходных накладных. Обеспечить разграничение доступа сотрудников и формирование складских отчётов.

Реализовать сервер на Java и Spring Boot, организовать код по слоям `Controller`, `Service` и `Repository`. Для сборки использовать Maven, для хранения данных — PostgreSQL. Описать REST API в Swagger и демонстрировать операции в Swagger UI. Реализовать CRUD для прикладных сущностей, обработку исключений, собственную валидацию и журналирование операций. Настроить аутентификацию по JWT в `HttpOnly`-cookie, сохранять только хэш refresh-токена. Добавить экспорт отчётов и уведомления. Вести работу в Git и предоставить публичный репозиторий GitHub с README и SQL-дампом.

## Диаграмма классов

```mermaid
classDiagram
    class Clothes {
        Long id
        String title
        String size
        BigDecimal price
        Integer quantity
        ClothesStatus status
    }
    class ClothesCategory {
        Long id
        String name
    }
    class Supplier {
        Long id
        String name
        String phone
    }
    class GoodsReceipt {
        Long id
        LocalDate receiptDate
        ReceiptStatus status
        BigDecimal totalAmount
    }
    class ReceiptItem {
        Long id
        int quantity
        BigDecimal unitPrice
        BigDecimal lineTotal
    }
    class User {
        Long id
        String username
        String password
        boolean enabled
        String sessionKey
    }
    class Role {
        Long id
        String title
    }
    class Permission {
        Long id
        String permission
        String operation
    }
    class Token {
        Long id
        TokenType type
        String value
    }
    class Store {
        Long id
        String address
    }
    class Sale {
        Long id
        Instant soldAt
        BigDecimal totalAmount
    }
    class SaleLine {
        Long productId
        int quantity
        BigDecimal unitPrice
    }
    class StockMovement {
        Long productId
        StockMovementType type
        int beforeQuantity
        int afterQuantity
    }
    class SavedStockReport {
        UUID id
        StockReportType type
        Status status
        LocalDate periodFrom
        LocalDate periodTo
    }
    class StockReportRow {
        Long productId
        int openingStock
        int stockQuantity
    }
    Clothes "0..*" --> "0..1" ClothesCategory : category
    Clothes "0..*" --> "0..1" Supplier : supplier
    GoodsReceipt "0..*" --> "1" Supplier : supplier
    GoodsReceipt "0..*" --> "1" User : createdBy
    GoodsReceipt "0..*" --> "0..1" User : approvedBy
    GoodsReceipt "1" *-- "0..*" ReceiptItem : items
    ReceiptItem "0..*" --> "1" Clothes : clothes
    User "0..*" -- "0..*" Role : roles
    Role "0..*" -- "0..*" Permission : permissions
    Token "0..*" --> "1" User : user
    Sale "0..*" --> "1" Store : store
    Sale "1" *-- "1..*" SaleLine : items
    SaleLine ..> Clothes : productId
    StockMovement ..> Clothes : productId
    SavedStockReport "1" *-- "0..*" StockReportRow : rows
```

Контроллеры принимают HTTP-запросы и проверяют входные данные. Сервисы рассчитывают остатки и суммы накладных, управляют доступом и формируют отчёты. Репозитории выполняют операции с PostgreSQL через Spring Data JPA. Строки накладной создаются и изменяются вместе с накладной. Записи в таблице `tokens` используются при обновлении входа и содержат SHA-256-хэш refresh-токена.

## Репозиторий и запуск

- [Репозиторий проекта на GitHub](https://github.com/Batia-440-air/KPFU-JAVA-LAB)
- [README с инструкцией запуска](../README.md)
- [SQL-дамп демонстрационной базы PostgreSQL](../db/kids-warehouse-demo.sql)

Для показа запустите приложение по README и откройте [Swagger UI](http://localhost:8081/swagger-ui/index.html).

| Что показать | Действие в Swagger UI |
| --- | --- |
| Вход | Выполнить `POST /api/auth/login` под учебным администратором. В `GET /api/auth/info` посмотреть имя, роли и разрешения. |
| Категории, поставщики и каталог | Создать категорию и поставщика. Подставить их `id` при создании товара. Открыть карточку по её `id` и отфильтровать список по `categoryId`. |
| Приходная накладная | Создать накладную на две единицы товара. Проверить увеличение `quantity` в карточке. Изменить накладную, затем удалить и снова проверить остаток. |
| Управление доступом | В `GET /api/permissions`, `GET /api/roles` и `GET /api/users` посмотреть разрешения, роли и пользователей. Войти под `user` и проверить ответ `403` при попытке создать категорию. |
| Экспорт и уведомления | Выполнить `GET /api/reports/export`, затем открыть в консоли `EventSource` по примеру из README и дождаться события `report-ready`. |
| Движения и продажи | Зарегистрировать поступление, оформить продажу и сверить изменения в журнале движений и карточке товара. |
| Аналитика и история отчётов | Проверить ABC-анализ и прогноз, запустить отчёт о движениях, открыть сохранённый результат по `reportId` и выгрузить XLSX. |

## Выводы

Разработанный API позволяет вести каталог детской одежды, оформлять поступления и проверять складские остатки. При изменении или удалении накладной остаток корректируется, а цена сохраняется на момент приёмки. Разграничение прав даёт сотруднику доступ к просмотру, менеджеру — к ведению складских данных, администратору — к удалению записей и настройке доступа. Остатки можно получить в виде CSV и отслеживать через события SSE.

Продажа списывает товары и сохраняет цену на момент операции. Журнал движений связывает изменения остатков с поступлениями, выдачами и корректировками. По продажам можно оценить вклад товаров в выручку, а по выдачам — спрогнозировать исчерпание запаса. Результаты складских отчётов сохраняются в PostgreSQL и выгружаются в Excel.
