# MarketingShop – instrukcja użytkownika

MarketingShop to firmowy sklep z materiałami marketingowymi: ulotkami, gadżetami, stoiskami i materiałami edukacyjnymi. Przedstawiciel zamawia to, czego potrzebuje, z własnego budżetu. Kierownik akceptuje zamówienie, a magazyn je wysyła. Wszystkie wydatki są widoczne w raportach.

> Ta instrukcja jest dla osób, które korzystają z aplikacji na co dzień. Ustawienia firmy (produkty, użytkownicy, budżety, e-maile) opisuje [instrukcja administratora](administrator.md).

## Spis treści

1. [Jak to działa w skrócie](#jak-to-działa-w-skrócie)
2. [Logowanie](#logowanie)
3. [Przedstawiciel – zamawianie materiałów](#przedstawiciel--zamawianie-materiałów)
4. [Kierownik – akceptacja zamówień](#kierownik--akceptacja-zamówień)
5. [Magazyn – wysyłka](#magazyn--wysyłka)
6. [Statusy zamówienia](#statusy-zamówienia)
7. [Najczęstsze pytania](#najczęstsze-pytania)

---

## Jak to działa w skrócie

```mermaid
flowchart LR
    A["🧑‍💼 Przedstawiciel<br/>składa zamówienie"] --> B["📧 Kierownik<br/>dostaje e-mail"]
    B --> C{"Decyzja<br/>kierownika"}
    C -- Akceptuj --> D["📦 Magazyn<br/>wysyła"]
    C -- Odrzuć --> E["↩️ Budżet i towar<br/>wracają"]
    D --> F["✅ Wysłane"]
```

| Rola | Co robi | Strona startowa po zalogowaniu |
|---|---|---|
| **Przedstawiciel** | zamawia materiały z własnego budżetu | Katalog |
| **Kierownik regionalny** | akceptuje lub odrzuca zamówienia swojego zespołu, ogląda raport zespołu | Akceptacje |
| **Magazyn** | wysyła zaakceptowane zamówienia | Magazyn |
| **Administrator** | zarządza produktami, użytkownikami i budżetami, widzi wszystko | Raporty |

**Najważniejsze zasady:**
- Kwota zamówienia jest **pobierana z budżetu od razu przy jego złożeniu**. Jeśli zamówienie zostanie odrzucone albo anulowane, pieniądze wracają automatycznie.
- Towar jest **rezerwowany na magazynie od razu**, więc dwie osoby nie zamówią tej samej, ostatniej sztuki.
- Nie da się zamówić za więcej, niż wynosi budżet, ani więcej sztuk, niż jest na stanie.

---

## Logowanie

Wejdź na adres aplikacji podany przez administratora, wpisz swój e-mail i hasło, a potem kliknij **Zaloguj**.

![Ekran logowania](img/01-logowanie.png)

Po zalogowaniu aplikacja od razu otwiera ekran odpowiedni dla Twojej roli. Na górze zawsze widzisz swoje imię, rolę i nazwę firmy, a przedstawiciel widzi też **aktualny budżet**. Żeby się wylogować, kliknij **Wyloguj** w prawym górnym rogu.

> **Wersja demo:** pod formularzem logowania jest lista kont testowych. Hasło do wszystkich to `demo1234`.

---

## Przedstawiciel – zamawianie materiałów

### 1. Wybierz produkty z katalogu

Katalog pokazuje wszystkie dostępne materiały: nazwę, opis, cenę za sztukę i liczbę sztuk na magazynie. Gdy na stanie zostało mniej niż 20 sztuk, liczba wyświetla się na pomarańczowo.

![Katalog materiałów](img/02-katalog.png)

- **Szukaj** po nazwie albo kodzie produktu (SKU) w polu u góry.
- **Filtruj** po kategorii z listy obok, np. *Druki*, *Gadżety* albo *Stoiska*.
- Wpisz **ilość** przy produkcie i kliknij **Do koszyka**.

Po dodaniu produktu u góry pojawia się potwierdzenie, a licznik przy **Koszyku** rośnie.

![Potwierdzenie dodania do koszyka](img/03-dodano-do-koszyka.png)

### 2. Sprawdź koszyk

Kliknij **Koszyk** na górnym pasku.

![Koszyk z podsumowaniem budżetu](img/04-koszyk.png)

W koszyku możesz:
- **zmienić ilość**: wpisz nową liczbę, a koszyk przeliczy się sam. Wpisanie `0` usuwa pozycję.
- **usunąć pozycję** przyciskiem **Usuń**.
- **sprawdzić budżet**: podsumowanie pokazuje, ile masz teraz i ile zostanie po zamówieniu. Jeśli koszyk przekracza budżet, przycisk zamówienia jest nieaktywny.
- **dopisać cel zamówienia**, np. „Kongres kardiologiczny, Sopot 12.03”. Kierownik zobaczy go przy akceptacji, więc dobry opis przyspiesza decyzję.

### 3. Złóż zamówienie

Kliknij **Złóż zamówienie**. Zamówienie dostaje numer (np. `ZAM-2026-00007`) i status **Oczekuje na akceptację**, a Twój kierownik dostaje e-mail.

![Szczegóły złożonego zamówienia](img/05-zamowienie-zlozone.png)

Dopóki kierownik nie podejmie decyzji, możesz zamówienie **anulować** przyciskiem **Anuluj zamówienie**. Budżet i towar wrócą od razu.

### 4. Śledź swoje zamówienia i budżet

Zakładka **Moje zamówienia** zawiera:
- listę wszystkich Twoich zamówień z aktualnym statusem (kliknij numer, żeby zobaczyć szczegóły, decyzję kierownika i datę wysyłki),
- **historię budżetu**, czyli każdą zmianę salda: przydziały, zamówienia i zwroty, z saldem po każdej operacji.

![Moje zamówienia i historia budżetu](img/06-moje-zamowienia.png)

---

## Kierownik – akceptacja zamówień

### E-mail o nowym zamówieniu

Gdy ktoś z Twojego zespołu złoży zamówienie, dostajesz e-mail z listą pozycji, kwotą, celem zamówienia i pozostałym budżetem przedstawiciela. Przycisk **Otwórz i zdecyduj** prowadzi prosto do zamówienia.

![E-mail do kierownika](img/17-podglad-emaila.png)

### Akceptacja lub odrzucenie

Na ekranie **Akceptacje** widać wszystkie zamówienia Twojego zespołu, które czekają na decyzję. Najstarsze są na górze.

![Zamówienia do akceptacji](img/07-akceptacje.png)

- **Akceptuj**: zamówienie trafia do magazynu do wysyłki.
- **Odrzuć**: najpierw wpisz **powód odrzucenia**, który jest obowiązkowy, a potem kliknij **Odrzuć**. Przedstawiciel zobaczy powód, a budżet i towar wrócą automatycznie.

![Odrzucanie zamówienia z podaniem powodu](img/08-odrzucenie-z-powodem.png)

Pod listą, w sekcji **Ostatnie decyzje**, są już rozpatrzone zamówienia z Twoimi uwagami.

> Widzisz i rozpatrujesz tylko zamówienia osób, których jesteś przełożonym.

### Raport zespołu

Zakładka **Raporty** pokazuje wydatki Twojego zespołu:
- **liczby na górze**: ile wydano, ile budżetu zostało, ile zamówień czeka na decyzję,
- **wykorzystanie budżetu** przez każdego przedstawiciela,
- **najczęściej zamawiane** materiały i **wydatki według regionów**.

![Raport kierownika](img/09-raport-kierownika.png)

Przycisk **Eksport CSV** pobiera wszystkie pozycje zamówień w pliku, który otwiera się poprawnie w polskim Excelu.

---

## Magazyn – wysyłka

Ekran **Magazyn** pokazuje zaakceptowane zamówienia do wysłania, od najstarszego. Przy każdym widać odbiorcę, region i listę pozycji do skompletowania.

![Kolejka magazynu](img/10-magazyn.png)

Po nadaniu paczki kliknij **Oznacz jako wysłane**. Zamówienie przechodzi do sekcji **Ostatnio wysłane**, a przedstawiciel widzi status **Wysłane** z datą.

---

## Statusy zamówienia

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Oczekuje: przedstawiciel składa
    Oczekuje --> Zaakceptowane: kierownik akceptuje
    Oczekuje --> Odrzucone: kierownik odrzuca
    Oczekuje --> Anulowane: przedstawiciel anuluje
    Zaakceptowane --> Wysłane: magazyn wysyła
    Odrzucone --> [*]
    Anulowane --> [*]
    Wysłane --> [*]
```

| Status | Co oznacza | Budżet |
|---|---|---|
| 🟠 **Oczekuje na akceptację** | czeka na decyzję kierownika, można je jeszcze anulować | pobrany |
| 🔵 **Zaakceptowane** | czeka na wysyłkę z magazynu | pobrany |
| 🟢 **Wysłane** | paczka nadana | pobrany |
| 🔴 **Odrzucone** | kierownik nie zgodził się (powód przy zamówieniu) | **zwrócony** |
| ⚪ **Anulowane** | wycofane przez przedstawiciela | **zwrócony** |

---

## Najczęstsze pytania

**Nie mogę złożyć zamówienia – przycisk jest szary.**
Wartość koszyka przekracza Twój budżet. Zmniejsz ilości albo poproś administratora o zwiększenie budżetu.

**Dostaję komunikat „Brak wystarczającej ilości”.**
Ktoś w międzyczasie zamówił te same materiały. Zmniejsz ilość do liczby dostępnej na magazynie.

**Zamknąłem przeglądarkę – co z moim koszykiem?**
Koszyk żyje tylko w czasie sesji. Po wylogowaniu albo godzinie bezczynności trzeba go skompletować od nowa. Złożone zamówienia są oczywiście zapisane.

**Czy mogę zmienić zamówienie po złożeniu?**
Nie. Anuluj je (tylko w statusie *Oczekuje na akceptację*) i złóż nowe.

**Kierownik nie odpowiada na zamówienie.**
Kierownik dostaje e-mail przy każdym nowym zamówieniu. W pilnej sprawie zamówienie może też zaakceptować administrator.

**Nie pamiętam hasła.**
Skontaktuj się z administratorem firmy. W tej wersji nie ma jeszcze samodzielnego resetu hasła.

**Widzę błędną cenę albo stan magazynu.**
Zgłoś to administratorowi. Ceny w już złożonych zamówieniach się nie zmieniają, bo zapisuje się cena z chwili zamówienia.
