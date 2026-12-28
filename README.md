# RunTracker — dziennik treningów biegowych

RunTracker to aplikacja internetowa, w której można rejestrować biegi i analizować podstawowe statystyki. Frontend pobiera dane z REST API, a backend oblicza tempo i trwale przechowuje aktywności w bazie danych H2.

## Funkcje

- Zapis daty, dystansu, czasu, rodzaju treningu i opcjonalnych notatek.
- Automatyczne obliczanie tempa w min/km.
- Historia treningów, wyszukiwanie notatek, filtrowanie według rodzaju i usuwanie aktywności.
- Podsumowanie dystansu, liczby treningów, czasu, średniego tempa i najdłuższego biegu.
- Wykres dystansu z ostatnich siedmiu dni.
- Responsywny interfejs na komputer i telefon.

## Podgląd

![RunTracker — przykładowe treningi](docs/podglad.png)

[Podgląd mobilny](docs/podglad-mobile.png)

Zrzuty pokazują działającą aplikację z przykładowymi danymi. Po pierwszym uruchomieniu baza jest pusta.

## 1. Technologie

| Warstwa | Technologia |
|---|---|
| Frontend | HTML5, CSS3, JavaScript (Fetch API) |
| Backend | Java 21, Spring Boot, Spring Web, Spring Data JPA, Bean Validation |
| Baza danych | H2 — plik na dysku |
| Budowanie | Maven Wrapper |
| Testy | JUnit 5, Spring MockMvc |

Nie trzeba instalować dodatkowej bazy danych ani zależności npm.

## 2. Uruchomienie

Zainstaluj pełne **JDK 21**, sprawdź `java -version` i `javac -version`. Podczas pierwszego uruchomienia wymagane jest połączenie z Internetem, aby Maven Wrapper pobrał Maven i biblioteki.

Otwórz terminal w katalogu głównym rozpakowanego projektu.

Windows (PowerShell):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Linux / macOS:

```bash
cd backend
./mvnw spring-boot:run
```

Otwórz w przeglądarce **http://localhost:8080**. Pozostaw terminal otwarty. Aby zatrzymać aplikację, użyj Ctrl+C.

Jeżeli na Twoim komputerze działa już inna aplikacja na porcie 8080, zatrzymaj ją przed uruchomieniem RunTracker.

Frontend jest osobnym katalogiem i komunikuje się z API przez HTTP. Podczas budowania Maven kopiuje pliki frontendu do zasobów statycznych aplikacji Spring Boot — dzięki temu wystarczy jedna komenda, aby uruchomić cały projekt.

### Opcjonalnie: osobny proces dla frontendu

Po uruchomieniu backendu otwórz drugi terminal w głównym katalogu projektu. Wymaga Pythona 3:

```bash
cd frontend
python -m http.server 5500
```

Na Windows można użyć `py -3 -m http.server 5500`. Wejdź na http://localhost:5500. Backend nadal działa na porcie 8080, a dozwolona konfiguracja CORS umożliwia komunikację z frontendem.

### IntelliJ IDEA

Otwórz katalog backend jako projekt Maven (plik pom.xml), ustaw SDK 21, poczekaj na zaimportowanie zależności. W oknie Maven wybierz Plugins → spring-boot → spring-boot:run. Otwórz http://localhost:8080.

## 3. Architektura

```mermaid
flowchart LR
   F["Frontend: HTML, CSS, JS"] -->|"HTTP + JSON"| A["RunController"]
   A --> S["RunService"]
   S --> R["RunRepository"]
   R --> DB[("H2")]
   A -->|"JSON / status HTTP"| F
```

| Komponent | Odpowiedzialność |
|---|---|
| index.html, styles.css, app.js | Interfejs, formularz, wykres i komunikacja HTTP |
| RunController | Endpointy REST API |
| RunService | Logika operacji i podsumowania treningów |
| Pace | Obliczanie tempa w sekundach na kilometr |
| RunRepository | Dostęp do bazy danych |
| Run | Encja reprezentująca trening |
| CreateRunRequest, RunResponse, RunSummary | Obiekty danych przesyłanych przez API |

## 4. Endpointy HTTP

| Metoda | Endpoint | Działanie | Sukces |
|---|---|---|---|
| **GET** | `/api/runs` | Pobiera historię treningów | 200 OK |
| **POST** | `/api/runs` | Tworzy trening | 201 Created |
| GET | `/api/runs/summary` | Pobiera podsumowanie i średnie tempo | 200 OK |
| DELETE | `/api/runs/{id}` | Usuwa trening | 204 No Content |

GET i POST realizują podstawowe wymaganie wykładowcy. GET podsumowania i DELETE są funkcjonalnościami dodatkowymi.

### Przykład POST

Żądanie do `http://localhost:8080/api/runs` z nagłówkiem Content-Type: application/json:

```json
{
  "trainingDate": "2026-12-20",
  "distanceKm": 10.00,
  "durationSeconds": 3000,
  "type": "EASY",
  "notes": "Spokojny bieg"
}
```

Odpowiedź (201 Created):

```json
{
  "id": 1,
  "trainingDate": "2026-12-20",
  "distanceKm": 10.00,
  "durationSeconds": 3000,
  "paceSecondsPerKm": 300,
  "type": "EASY",
  "notes": "Spokojny bieg"
}
```

Dane wejściowe: data nie może być z przyszłości, dystans 0,01–1000 km (do dwóch miejsc po przecinku), czas 1–604800 sekund, rodzaj EASY, LONG, INTERVAL, TEMPO, RACE lub OTHER; notatki do 300 znaków. Niepoprawne dane zwracają 400, a usunięcie nieistniejącego rekordu — 404.

### Przykład GET

Otwórz http://localhost:8080/api/runs w przeglądarce. Otrzymasz listę JSON. Przed dodaniem treningów API zwraca pustą listę `[]`.

### Jak obliczane jest tempo?

Tempo = czas biegu w sekundach / dystans w kilometrach, zaokrąglone do pełnej sekundy.

Przykład: 10 km w 50 minut → 3000 / 10 = 300 s/km → **5:00 min/km**.

Średnie tempo wszystkich aktywności = łączny czas / łączny dystans. Nie obliczamy średniej arytmetycznej indywidualnych temp, ponieważ treningi mają różną długość.

## 5. Testy

W katalogu backend:

Windows:

```powershell
.\mvnw.cmd test
```

Linux / macOS:

```bash
./mvnw test
```

Projekt zawiera 10 testów integracyjnych API. Testowana jest lista, zapis, obliczanie tempa, podsumowanie, walidacja daty, dystansu i czasu oraz usuwanie treningów. Testy używają pamięciowej bazy H2 i nie ingerują w dane użytkownika.

## 6. Scenariusz prezentacji na zaliczeniu

1. Uruchom aplikację i pokaż stronę główną.
2. W przeglądarce otwórz F12 → Network (Sieć), odśwież stronę. Pokaż żądania GET do /api/runs i /api/runs/summary. Otwórz odpowiedź JSON.
3. W formularzu dodaj bieg na dystansie 10 km z czasem 50 minut. Pokaż POST z danymi JSON i odpowiedzią 201. W historii pojawi się tempo 5:00/km.
4. Pokaż zaktualizowane statystyki, historię i wykres ostatnich siedmiu dni.
5. Odśwież stronę — zapisany trening pozostanie w bazie.
6. Usuń przykładowy bieg. Pokaż DELETE (204) i aktualizację podsumowania.

## 7. Struktura projektu

```
RunTracker/
├── backend/
│   ├── .mvn/
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/main/ oraz src/test/
├── frontend/
│   ├── index.html
│   ├── styles.css
│   └── app.js
├── docs/
├── .github/workflows/ci.yml
├── .gitignore
├── README.md
└── INSTRUKCJA_GITHUB.md
```

Baza danych zapisuje się do katalogu backend/data przy uruchomieniu z folderu backend. Katalog danych i skompilowane pliki nie są przeznaczone do publikacji w GitHub. Projekt jest lokalną aplikacją dydaktyczną dla jednego użytkownika i nie zawiera logowania ani kontroli uprawnień. Przed udostępnieniem publicznej działającej aplikacji wielu użytkownikom należy dodać zabezpieczenia i izolację danych.
