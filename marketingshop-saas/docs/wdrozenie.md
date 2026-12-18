# Wdrożenie i konfiguracja

Ten dokument opisuje, jak uruchomić MarketingShop lokalnie, na darmowym hostingu i produkcyjnie z bazą PostgreSQL i wysyłką e-maili.

## Spis treści

1. [Uruchomienie lokalne](#uruchomienie-lokalne)
2. [Darmowy hosting – Render.com](#darmowy-hosting--rendercom)
3. [Zmienne środowiskowe](#zmienne-środowiskowe)
4. [Poczta e-mail](#poczta-e-mail)
5. [Baza PostgreSQL (produkcja)](#baza-postgresql-produkcja)
6. [Docker](#docker)
7. [Testy](#testy)

---

## Uruchomienie lokalne

Wymagania: **Java 21** i **Maven 3.9+**.

```bash
cd marketingshop-saas
mvn spring-boot:run
```

Otwórz <http://localhost:8080> i zaloguj się kontem demo, np. `admin@pharma.demo` z hasłem `demo1234`.

Lokalnie aplikacja używa bazy H2 w pamięci z danymi demonstracyjnymi: dwiema firmami, użytkownikami we wszystkich rolach, katalogiem i przykładowymi zamówieniami. **Każdy restart przywraca dane do stanu początkowego.**

---

## Darmowy hosting – Render.com

W repozytorium jest gotowy `render.yaml` (w katalogu głównym) i `Dockerfile`.

1. Załóż konto na [render.com](https://render.com), logując się przez GitHub.
2. Kliknij **New → Blueprint** i wybierz repozytorium.
3. Wybierz gałąź z aplikacją i zatwierdź przyciskiem **Apply**.
4. Po kilku minutach aplikacja będzie dostępna pod adresem `https://<nazwa>.onrender.com`.

**Ograniczenia darmowego planu:**
- po 15 minutach bez ruchu aplikacja zasypia, a pierwsze wejście potem trwa ok. 1 minuty,
- przy bazie H2 każde uśpienie resetuje dane (na pokazy to zaleta),
- limit pamięci to 512 MB. Aplikacja zużywa ok. 260 MB, a `Dockerfile` ma już ustawione parametry JVM pod małe instancje,
- niektóre darmowe plany blokują wysyłkę przez porty SMTP.

---

## Zmienne środowiskowe

| Zmienna | Domyślnie | Opis |
|---|---|---|
| `PORT` | `8080` | port HTTP (Render ustawia go sam) |
| `APP_BASE_URL` | `RENDER_EXTERNAL_URL` albo `http://localhost:8080` | publiczny adres aplikacji, używany w linkach w e-mailach |
| `SPRING_PROFILES_ACTIVE` | — | `postgres` włącza bazę PostgreSQL |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | — | dane bazy (tylko w profilu `postgres`) |
| `SPRING_MAIL_HOST` | — | serwer SMTP; **bez niego e-maile trafiają tylko do dziennika** |
| `SPRING_MAIL_PORT` | `25` | port SMTP, zwykle `587` |
| `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | — | logowanie do SMTP |
| `MAIL_SMTP_AUTH` | `true` | `false` dla serwerów bez logowania |
| `MAIL_FROM` | `MarketingShop <no-reply@marketingshop.local>` | nadawca; adres musi być zweryfikowany u dostawcy poczty |
| `MAIL_REDIRECT_TO` | — | **tryb demo/testowy:** wszystkie e-maile trafiają na ten jeden adres |

---

## Poczta e-mail

Aplikacja wysyła e-mail do kierownika po każdym nowym zamówieniu. Wysyłka odbywa się w tle i dopiero po zapisaniu zamówienia w bazie. Każda wiadomość, również nieudana, trafia do dziennika w panelu administratora (**E-maile**).

**Konfiguracja na przykładzie darmowego konta SMTP (np. Brevo):**

```
SPRING_MAIL_HOST=smtp-relay.brevo.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<login SMTP z panelu dostawcy>
SPRING_MAIL_PASSWORD=<klucz SMTP z panelu dostawcy>
MAIL_FROM=MarketingShop <zamowienia@twojadomena.pl>
```

**Na pokaz dla klienta** dodaj `MAIL_REDIRECT_TO=twoj@adres.pl`. Konta demo mają fikcyjne adresy, więc tak wszystkie e-maile „do kierowników” przyjdą do Ciebie. W temacie zobaczysz, do kogo były adresowane.

**Jeśli e-maile nie dochodzą,** sprawdź dziennik **E-maile**. Status *Błąd wysyłki* z opisem błędu zwykle oznacza złe dane logowania, niezweryfikowanego nadawcę albo port SMTP zablokowany przez hosting.

---

## Baza PostgreSQL (produkcja)

```bash
SPRING_PROFILES_ACTIVE=postgres
DB_URL=jdbc:postgresql://<host>:5432/<baza>
DB_USER=<użytkownik>
DB_PASSWORD=<hasło>
```

W profilu `postgres` dane demo są wyłączone, a schemat bazy jest aktualizowany automatycznie przy starcie (`ddl-auto=update`). Przed prawdziwym wdrożeniem warto przejść na wersjonowane migracje (Flyway).

> **Pierwszy administrator:** w tej wersji nie ma jeszcze rejestracji firm. Pierwszą firmę i jej administratora trzeba dodać bezpośrednio w bazie (z hasłem zahaszowanym BCryptem) albo uruchomić aplikację jednorazowo z danymi demo i je zmodyfikować.

---

## Docker

```bash
cd marketingshop-saas
docker build -t marketingshop .
docker run -p 8080:8080 marketingshop
```

Zmienne środowiskowe przekazujesz przez `-e`, np. `-e SPRING_MAIL_HOST=...`.

---

## Testy

```bash
cd marketingshop-saas
mvn test
```

Testy obejmują:
- **logikę zamówień:** budżet, stany magazynowe, zwroty, przejścia między statusami i uprawnienia,
- **izolację firm:** firma nie widzi i nie zmienia danych innej firmy,
- **dostęp do ekranów:** każda rola widzi swoje ekrany i nie widzi cudzych,
- **powiadomienia e-mail:** wysyłka przez testowy serwer SMTP (GreenMail).
