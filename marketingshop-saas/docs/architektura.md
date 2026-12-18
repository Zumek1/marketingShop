# Architektura techniczna

Dokument dla programistów: jak zbudowana jest aplikacja, gdzie szukać logiki i jakie decyzje projektowe podjęto.

## Stos technologiczny

| Warstwa | Technologia |
|---|---|
| Język | Java 21 |
| Framework | Spring Boot 3.4 (Web MVC, Security, Data JPA, Validation, Mail) |
| Widoki | Thymeleaf (renderowane po stronie serwera) + własny CSS, bez frameworka JS |
| Baza | H2 w pamięci (demo), PostgreSQL (produkcja) |
| Testy | JUnit 5, Spring Boot Test, MockMvc, GreenMail |
| Uruchomienie | jar (`mvn package`), Docker, Render.com |

## Struktura kodu

```
marketingshop-saas/src/main/java/pl/marketingshop
├── tenant/         Company – klient SaaS (tenant)
├── user/           AppUser, Role, CurrentUser (zalogowany użytkownik + companyId), logowanie
├── catalog/        Product
├── order/          PurchaseOrder, OrderLine, OrderStatus, OrderService ← główna logika
├── budget/         BudgetService, BudgetTransaction – saldo i historia operacji
├── notification/   powiadomienia e-mail: listener, NotificationService, EmailLog
├── report/         ReportService – raporty i eksport CSV
├── web/            kontrolery MVC, koszyk w sesji (Cart)
└── config/         SecurityConfig, DemoDataSeeder
```

## Model danych

```mermaid
erDiagram
    COMPANY ||--o{ APP_USER : "ma"
    COMPANY ||--o{ PRODUCT : "ma"
    COMPANY ||--o{ PURCHASE_ORDER : "ma"
    APP_USER ||--o{ APP_USER : "przełożony"
    APP_USER ||--o{ PURCHASE_ORDER : "składa"
    PURCHASE_ORDER ||--|{ ORDER_LINE : "zawiera"
    PRODUCT ||--o{ ORDER_LINE : "w"
    APP_USER ||--o{ BUDGET_TRANSACTION : "historia"
    PURCHASE_ORDER ||--o{ BUDGET_TRANSACTION : "dotyczy"
    PURCHASE_ORDER ||--o{ EMAIL_LOG : "powiadomienia"

    APP_USER { string email string role string region decimal budget }
    PRODUCT { string sku string name decimal price int stock bool active }
    PURCHASE_ORDER { string number string status decimal total string comment }
    ORDER_LINE { string productName decimal unitPrice int quantity decimal lineTotal }
    BUDGET_TRANSACTION { string type decimal amount decimal balanceAfter }
    EMAIL_LOG { string recipient string subject string status }
```

- `OrderLine` przechowuje **kopię nazwy i ceny** z chwili zamówienia, więc zmiany w katalogu nie zmieniają historii.
- `BudgetTransaction` to **niezmienny rejestr** zmian salda. `AppUser.budget` to bieżące saldo, a rejestr pozwala odtworzyć, skąd się wzięło.

## Cykl życia zamówienia

Całą logikę zawiera `OrderService`. Kontrolery tylko przekazują dane i pokazują komunikaty.

```mermaid
sequenceDiagram
    actor P as Przedstawiciel
    participant OS as OrderService
    participant DB as Baza
    participant N as Powiadomienia
    actor K as Kierownik

    P->>OS: placeOrder(koszyk)
    OS->>DB: blokada budżetu i produktów (SELECT … FOR UPDATE)
    OS->>OS: walidacja ilości, stanów, budżetu
    OS->>DB: stan −ilość, budżet −kwota, zapis zamówienia i historii
    OS-->>N: OrderSubmittedEvent
    DB-->>N: COMMIT
    N->>K: e-mail (w tle)
    K->>OS: approve / reject(powód)
    alt odrzucenie / anulowanie
        OS->>DB: stan +ilość, budżet +kwota (zwrot)
    end
```

**Kluczowe reguły:**
- **Ceny i sumy liczy wyłącznie serwer.** Koszyk w sesji trzyma tylko identyfikatory produktów i ilości.
- **Wszystko albo nic:** zamówienie, rezerwacja towaru i obciążenie budżetu dzieją się w jednej transakcji.
- **Blokady pesymistyczne** na użytkowniku i produktach, zakładane w stałej kolejności (po id), zapobiegają podwójnemu wydaniu budżetu i zakleszczeniom przy równoległych zamówieniach.
- **Przejścia między statusami są sprawdzane:** np. nie da się wysłać niezaakceptowanego zamówienia ani odrzucić rozpatrzonego.

## Wiele firm (multi-tenancy)

Model: **wspólna baza, kolumna `company_id`** w każdej tabeli biznesowej.

- `CurrentUser` (principal Spring Security) zawiera `companyId` zalogowanego użytkownika.
- Każde zapytanie w repozytoriach filtruje po `companyId`, np. `findByIdAndCompanyId`. Nie ma metod, które zwracają dane bez tego filtra.
- Uprawnienia w obrębie firmy sprawdza `OrderService`: kierownik ma dostęp tylko do zamówień osób, których jest przełożonym.
- Izolację sprawdza test `OrderServiceTest.tenantsAreIsolated`.

## Bezpieczeństwo

- **Hasła:** BCrypt.
- **Ochrona formularzy:** CSRF włączony, Thymeleaf dodaje token do każdego formularza.
- **Uprawnienia:** autoryzacja według ścieżek w `SecurityConfig`, a reguły biznesowe dodatkowo w serwisach.
- **Eksport CSV:** ochrona przed wstrzykiwaniem formuł (wartości zaczynające się od `= + - @`).
- **Podgląd e-maili:** w `iframe` z atrybutem `sandbox`.
- **Przekierowania:** po dodaniu do koszyka tylko w obrębie aplikacji (ochrona przed open redirect).

## Powiadomienia

```
OrderService ──publish──▶ OrderSubmittedEvent
                               │ @TransactionalEventListener(AFTER_COMMIT)
                               ▼
                   OrderNotificationListener ──TaskExecutor──▶ NotificationService
                                                                 │ Thymeleaf: mail/order-submitted.html
                                                                 ├─ JavaMailSender (jeśli SPRING_MAIL_HOST)
                                                                 └─ EmailLog (zawsze)
```

- **Po zapisie:** e-mail wychodzi dopiero po zatwierdzeniu transakcji, więc wycofane zamówienie nie wyśle powiadomienia.
- **W tle:** wysyłka nie blokuje odpowiedzi dla użytkownika.
- **Dane demo:** zamówienia tworzone przy starcie aplikacji są pomijane, żeby restart nie robił spamu.
- **Bez SMTP:** gdy serwer poczty nie jest skonfigurowany, wiadomość trafia tylko do dziennika (`EmailStatus.LOGGED`).

## Testy

| Klasa | Zakres |
|---|---|
| `OrderServiceTest` | budżet, stany, zwroty, statusy, uprawnienia, izolacja firm |
| `WebSmokeTest` | dostęp ról do ekranów, eksport CSV (na danych demo) |
| `NotificationTest` | wysyłka e-maili przez testowy serwer SMTP, wybór odbiorcy |

Każda klasa testowa używa osobnej bazy H2 w pamięci, więc testy nie wpływają na siebie nawzajem.

## Znane ograniczenia i dalszy rozwój

- brak rejestracji firm, resetu hasła i zaproszeń e-mail,
- schemat bazy zarządzany przez Hibernate (`ddl-auto`), docelowo Flyway,
- budżety bez okresów (kwartał/rok) i bez pul regionalnych,
- brak zdjęć produktów i alertów niskiego stanu,
- powiadomienia tylko o nowych zamówieniach (do dodania: decyzja dla przedstawiciela, przypomnienia),
- koszyk w sesji serwera, który ginie przy restarcie; przy wielu instancjach potrzebny Spring Session.
