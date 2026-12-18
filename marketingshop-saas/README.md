# MarketingShop SaaS – Proof of Concept

Wewnętrzny sklep z materiałami marketingowymi dla firm z handlowcami w terenie
(farmacja, FMCG, kosmetyki, budownictwo). Każdy przedstawiciel ma **budżet**,
zamówienia przechodzą przez **akceptację przełożonego**, magazyn je **wysyła**,
a dział marketingu ma **raporty wydatków**. Jedna instalacja obsługuje wiele firm.

## Dokumentacja

- 📘 [Instrukcja użytkownika](docs/instrukcja-uzytkownika.md): przedstawiciel, kierownik, magazyn
- 🛠️ [Instrukcja administratora](docs/administrator.md): produkty, użytkownicy, budżety, e-maile
- 🚀 [Wdrożenie i konfiguracja](docs/wdrozenie.md): Render, SMTP, PostgreSQL
- 🧩 [Architektura techniczna](docs/architektura.md): dla programistów

![Katalog przedstawiciela](docs/img/02-katalog.png)

## Uruchomienie

Wymagania: Java 21 i Maven.

```bash
mvn spring-boot:run
# albo
mvn package && java -jar target/marketingshop-saas-0.1.0-SNAPSHOT.jar
```

Aplikacja wystartuje na <http://localhost:8080> z bazą H2 w pamięci i danymi demo.

### Konta demo (hasło `demo1234`)

| Rola | E-mail |
|---|---|
| Przedstawiciel | `pm1@pharma.demo` … `pm4@pharma.demo` |
| Kierownik (Północ) | `kierownik.polnoc@pharma.demo` |
| Kierownik (Południe) | `kierownik.poludnie@pharma.demo` |
| Magazyn | `magazyn@pharma.demo` |
| Administrator | `admin@pharma.demo` |
| Druga firma (izolacja danych) | `admin@napoje.demo`, `handlowiec@napoje.demo` |

## Scenariusz demo (5 minut)

1. **Przedstawiciel** (`pm2@…`): katalog → dodaj roll-up i model serca → koszyk
   pokazuje budżet po zamówieniu → złóż zamówienie z komentarzem.
2. **Kierownik Północ**: zamówienie czeka w „Akceptacjach” → akceptuj (albo odrzuć
   z powodem – budżet i towar wracają automatycznie).
   Mail do kierownika widać w *Administrator → E-maile* (albo w skrzynce, gdy SMTP jest skonfigurowany).
3. **Magazyn**: zamówienie pojawia się „Do wysyłki” → oznacz jako wysłane.
4. **Administrator**: raport wydatków (KPI, wykorzystanie budżetu, top produkty,
   regiony), eksport CSV, korekta budżetu z pełną historią operacji.
5. **Druga firma**: zaloguj się jako `admin@napoje.demo` – nie widać żadnych danych firmy Pharma.

## Funkcje

- **Role:** przedstawiciel, kierownik regionalny, magazyn i administrator firmy.
- **Katalog:** kategorie, wyszukiwarka i kontrola stanów magazynowych.
- **Koszyk i zamówienia:** ceny i sumy liczone wyłącznie po stronie serwera, w jednej transakcji z blokadą budżetu i stanów.
- **Statusy zamówienia:** `Oczekuje` → `Zaakceptowane` → `Wysłane`, a także `Odrzucone` i `Anulowane` (oba ze zwrotem budżetu i towaru).
- **Budżet z historią:** każda zmiana salda trafia do rejestru operacji (ślad audytowy).
- **Raporty:** dla kierownika (jego zespół) i administratora (cała firma), eksport CSV dla Excela.
- **Wiele firm (multi-tenancy):** wspólna baza, każde zapytanie filtrowane po firmie zalogowanego użytkownika.
- **Bezpieczeństwo:** hasła w BCrypt, CSRF i uprawnienia według ról.
- **Powiadomienia e-mail:** kierownik dostaje maila o każdym nowym zamówieniu do akceptacji, z przyciskiem do decyzji. Jeśli przedstawiciel nie ma kierownika, mail trafia do administratorów. Wysyłka idzie w tle i dopiero po zapisaniu zamówienia, a każda wiadomość trafia do dziennika (*Administrator → E-maile*) z podglądem i statusem.

## Powiadomienia e-mail – konfiguracja

Bez konfiguracji SMTP aplikacja działa normalnie, a maile widać tylko w dzienniku w panelu admina. Wysyłkę włączają zmienne środowiskowe:

| Zmienna | Przykład | Opis |
|---|---|---|
| `SPRING_MAIL_HOST` | `smtp-relay.brevo.com` | serwer SMTP (jego brak = tylko dziennik) |
| `SPRING_MAIL_PORT` | `587` | port |
| `SPRING_MAIL_USERNAME` / `SPRING_MAIL_PASSWORD` | | dane logowania do SMTP |
| `MAIL_FROM` | `MarketingShop <zamowienia@twojadomena.pl>` | nadawca (adres zweryfikowany u dostawcy) |
| `APP_BASE_URL` | `https://marketingshop-demo.onrender.com` | adres w linkach (na Render ustawiany automatycznie) |
| `MAIL_REDIRECT_TO` | `ty@gmail.com` | **tryb demo:** wszystkie maile trafiają na ten adres |
| `MAIL_SMTP_AUTH` | `true` | `false` dla serwerów bez logowania |

Na demo wystarczy darmowe konto u dostawcy SMTP (np. Brevo) i `MAIL_REDIRECT_TO` ustawione na Twój adres. Wtedy maile „do kierowników” przychodzą do Ciebie na telefon. Uwaga: darmowe plany niektórych hostingów blokują porty SMTP. Jeśli w dzienniku widać status *Błąd wysyłki*, sprawdź limity hostingu.

## Technologia

Java 21, Spring Boot 3.4 (Web, Security, Data JPA, Validation), Thymeleaf, H2 (demo),
PostgreSQL (profil `postgres`: `DB_URL`, `DB_USER`, `DB_PASSWORD`).

```bash
mvn test   # testy logiki zamówień, budżetu, izolacji firm i uprawnień
```

## Struktura

```
pl.marketingshop
├── tenant/    firma (klient SaaS)
├── user/      użytkownicy, role, logowanie
├── catalog/   produkty
├── order/     zamówienia i ich cykl życia (OrderService)
├── budget/    budżety i historia operacji
├── report/    raporty i eksport CSV
├── web/       kontrolery MVC, koszyk w sesji
└── config/    bezpieczeństwo, dane demo
```

## Co dalej (poza PoC)

- Rejestracja firmy (self-service), zaproszenia e-mail i reset hasła.
- Budżety okresowe (kwartał/rok) i pule budżetu na region.
- Zdjęcia produktów, warianty, minimalne stany z alertami.
- Kolejne powiadomienia: decyzja dla przedstawiciela, przypomnienia o zaległych akceptacjach, Teams/Slack.
- Integracje: SSO (Entra ID), eksport do ERP lub księgowości, API.
- Migracje bazy (Flyway), Docker i wdrożenie w chmurze, płatności abonamentowe.
