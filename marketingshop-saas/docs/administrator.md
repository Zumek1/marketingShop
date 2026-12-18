# MarketingShop – instrukcja administratora

Administrator konfiguruje aplikację dla swojej firmy: katalog produktów, konta użytkowników, budżety i powiadomienia. Widzi też wszystkie zamówienia i raporty całej firmy. Codzienną pracę pozostałych ról opisuje [instrukcja użytkownika](instrukcja-uzytkownika.md).

## Spis treści

1. [Pierwsze kroki – konfiguracja firmy](#pierwsze-kroki--konfiguracja-firmy)
2. [Produkty](#produkty)
3. [Użytkownicy](#użytkownicy)
4. [Budżety](#budżety)
5. [Raporty i eksport](#raporty-i-eksport)
6. [Powiadomienia e-mail](#powiadomienia-e-mail)
7. [Uprawnienia ról](#uprawnienia-ról)

---

## Pierwsze kroki – konfiguracja firmy

Przy uruchamianiu firmy w systemie najlepiej działać w tej kolejności:

1. **Produkty:** dodaj katalog materiałów z cenami i stanami magazynowymi.
2. **Kierownicy:** utwórz konta kierowników regionalnych.
3. **Przedstawiciele:** utwórz konta przedstawicieli i przypisz każdemu kierownika.
4. **Magazyn:** utwórz konto osoby, która wysyła paczki.
5. **Budżety:** przydziel przedstawicielom budżety na okres, np. kwartał.
6. **Przekaż dostęp:** wyślij każdemu adres aplikacji, jego e-mail, hasło startowe i link do [instrukcji użytkownika](instrukcja-uzytkownika.md).

---

## Produkty

Menu **Produkty** pokazuje cały katalog, również produkty ukryte (wyszarzone). Gdy stan magazynowy spada poniżej 20 sztuk, liczba wyświetla się na pomarańczowo.

![Lista produktów](img/12-produkty.png)

### Dodawanie i edycja

Kliknij **+ Nowy produkt** albo **Edytuj** przy istniejącym.

![Formularz produktu](img/13-nowy-produkt.png)

| Pole | Opis |
|---|---|
| **SKU** | Twój wewnętrzny kod produktu (wymagany) |
| **Kategoria** | grupa w katalogu, np. *Druki*. Nowa kategoria pojawia się w filtrze sama |
| **Nazwa**, **Opis** | to, co widzi przedstawiciel |
| **Cena (zł)** | cena za sztukę albo opakowanie (≥ 0) |
| **Stan magazynowy** | liczba dostępnych sztuk (≥ 0) |
| **Widoczny w katalogu** | odznacz, żeby ukryć produkt bez jego usuwania |

**Dobrze wiedzieć:**
- **Dostawa towaru:** zwiększ **stan magazynowy** w formularzu.
- **Ukrycie produktu:** produkt znika z katalogu, ale historia zamówień zostaje.
- **Zmiana ceny:** nie zmienia już złożonych zamówień, bo każde przechowuje cenę z chwili zakupu.
- **Rezerwacja towaru:** złożone zamówienia rezerwują towar od razu. Odrzucenie albo anulowanie zwraca go na stan automatycznie.

---

## Użytkownicy

Menu **Użytkownicy** zawiera listę wszystkich kont firmy z rolą, regionem, przełożonym i budżetem.

![Użytkownicy i budżety](img/14-uzytkownicy.png)

### Dodawanie użytkownika

Formularz **Dodaj użytkownika** jest pod listą:

| Pole | Uwagi |
|---|---|
| **Imię i nazwisko** | |
| **E-mail** | login do aplikacji i adres powiadomień; musi być unikalny |
| **Rola** | Przedstawiciel, Kierownik regionalny, Magazyn albo Administrator |
| **Region** | używany w raportach, np. *Północ* |
| **Przełożony** | **ustaw go zawsze dla przedstawicieli**, bo to on akceptuje ich zamówienia i dostaje e-maile |
| **Hasło startowe** | min. 8 znaków; przekaż je użytkownikowi bezpiecznym kanałem |

> Jeśli przedstawiciel nie ma przełożonego, e-maile o jego zamówieniach trafiają do administratorów, a zamówienia może akceptować tylko administrator.

---

## Budżety

Na liście użytkowników kliknij **Budżet** przy przedstawicielu.

![Budżet przedstawiciela z historią](img/15-budzet-przedstawiciela.png)

- **Korekta budżetu:** wpisz kwotę i opis (np. *Budżet Q2*), potem kliknij **Zapisz korektę**.
  - kwota dodatnia **zwiększa** budżet,
  - kwota ujemna **zmniejsza** budżet, ale nie poniżej zera.
- **Historia budżetu** pokazuje każdą operację: przydziały, zamówienia i zwroty. Przy każdej widać, kto ją wykonał, jaka była kwota i jakie saldo zostało po niej. Historii nie da się edytować, więc służy jako ślad audytowy.

**Przykład – nowy kwartał:** jeśli budżety mają się nie przenosić, zmniejsz najpierw pozostałe saldo do zera (korekta ujemna z opisem *Zamknięcie Q1*), a potem dodaj nowy przydział (*Budżet Q2*).

---

## Raporty i eksport

**Raporty** to strona startowa administratora. Zawiera dane całej firmy:

![Raport administratora](img/11-raport-administratora.png)

| Sekcja | Co pokazuje |
|---|---|
| **Wydano** | suma zamówień oczekujących, zaakceptowanych i wysłanych (bez odrzuconych i anulowanych) |
| **Pozostały budżet zespołu** | suma aktualnych budżetów przedstawicieli |
| **Oczekuje na akceptację** | liczba i wartość zamówień bez decyzji |
| **Wykorzystanie budżetu** | wydano ÷ (wydano + pozostało) dla każdego przedstawiciela |
| **Najczęściej zamawiane** | 10 produktów o największej wartości zamówień |
| **Wydatki wg regionu** | podział kwot między regiony |

**Eksport CSV** zawiera jeden wiersz na każdą pozycję zamówienia, z kolumnami: numer, data, zamawiający, region, status, produkt, ilość, cena, wartość. Separatorem jest średnik, a kodowanie UTF-8, więc plik otwiera się poprawnie w polskim Excelu.

Menu **Akceptacje** pokazuje administratorowi zamówienia całej firmy. Może je akceptować i odrzucać tak jak kierownik, np. pod nieobecność kierownika. W menu **Magazyn** może też oznaczać wysyłki.

---

## Powiadomienia e-mail

Po każdym nowym zamówieniu przełożony przedstawiciela dostaje e-mail z prośbą o decyzję. Menu **E-maile** pokazuje dziennik wszystkich wysłanych wiadomości.

![Dziennik powiadomień](img/16-dziennik-emaili.png)

| Status | Znaczenie |
|---|---|
| **Wysłany** | serwer poczty przyjął wiadomość |
| **Tylko w dzienniku (brak SMTP)** | wysyłka nie jest skonfigurowana, więc wiadomość zapisano tylko tutaj |
| **Błąd wysyłki** | serwer poczty odrzucił wiadomość; najedź na status, żeby zobaczyć powód |

Kliknij **Podgląd**, żeby zobaczyć wiadomość dokładnie tak, jak wygląda u odbiorcy.

Konfigurację serwera poczty opisuje dokument [Wdrożenie i konfiguracja](wdrozenie.md#poczta-e-mail).

---

## Uprawnienia ról

| Funkcja | Przedstawiciel | Kierownik | Magazyn | Administrator |
|---|:-:|:-:|:-:|:-:|
| Katalog, koszyk, składanie zamówień | ✅ | | | |
| Własne zamówienia i historia budżetu | ✅ | | | |
| Anulowanie własnego zamówienia (przed decyzją) | ✅ | | | |
| Akceptacja / odrzucanie | | ✅ swój zespół | | ✅ cała firma |
| Raporty i eksport CSV | | ✅ swój zespół | | ✅ cała firma |
| Kolejka wysyłek | | | ✅ | ✅ |
| Produkty, użytkownicy, budżety, e-maile | | | | ✅ |

Każda firma widzi **wyłącznie własne dane**. Użytkownicy innej firmy w tej samej instalacji nie mają dostępu do Twoich produktów, zamówień ani budżetów.
