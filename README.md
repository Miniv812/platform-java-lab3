# Лабораторна робота №3: Опрацювання нескінченних послідовностей даних (Stream API, Optional та Stream Gatherers)

**Дисципліна:** Розробка програмного забезпечення на платформі Java 

**Виконав:** Студент групи ІО-44, Чмуленко Владислав  

**Номер залікової книжки ($N$):** 4421  

**Варіант:** $V = 4421 \bmod 3 = 2$ (Обробка безпекових подій `SecurityLogAnalyzer`)

---

## Опис реалізації

У межах лабораторної роботи реалізовано сервіс потокової аналітики безпекових подій у пакеті `ua.kpi.comsys.streams` із використанням ледачих операцій Java Stream API, безпечної роботи з `Optional` та власного статевого проміжного оператора `java.util.stream.Gatherer`:

* **Конфігурація проєкту (`gradle/libs.versions.toml` та `build.gradle.kts`):** налаштовано Gradle Version Catalog для керування залежностями JUnit 5 та Java 25 Toolchain.
* **Модель даних (`SecurityLog`):** незмінний `record(String ipAddress, String severityLevel, String eventDescription, LocalDateTime timestamp)` для представлення подій журналу безпеки.
* **Сервіс аналітики (`SecurityLogAnalyzer`):**
    * `findFirstCriticalEvent(Stream<SecurityLog> stream)` — здійснює ледачу фільтрацію нескінченного потоку за рівнем `"CRITICAL"` та застосовує операцію короткого замикання `.findFirst()`, повертаючи `Optional<SecurityLog>` без блокування виконання;
    * `getLogsBeforeDeadline(Stream<SecurityLog> stream, LocalDateTime deadline)` — накопичує події з нескінченного потоку до досягнення вказаного дедлайну за допомогою `.takeWhile(...)`;
    * `detectIpBursts(Stream<SecurityLog> stream, int burstThreshold, int maxIpsToReport)` — використовує власний статевий `Gatherer` (`Gatherer.ofSequential` + `Gatherer.Integrator.of`), який відстежує неперервні серії подій від однієї IP-адреси, передає IP у звіт при досягненні порогу `burstThreshold` і виконує коротке замикання після формування `maxIpsToReport` записів;
    * **Валідація параметрів:** при передачі `null` або некоректних порогових значень (`<= 0`) генерується `IllegalArgumentException`.
* **Модульне тестування (`SecurityLogAnalyzerTest`):** створено JUnit 5 тести на нескінченних джерелах (`Stream.generate`, `Stream.iterate`) із використанням `@Timeout(2)` для підтвердження відсутності зависань, а також перевірено граничні випадки та винятки.

---

## Інструкція зі збірки та запуску тестів

### Передумови
Для локальної збірки та запуску проєкту необхідно мати встановлені:
* **Java Development Kit (JDK)** версії 25 (з підтримкою стандартного `java.util.stream.Gatherer`);
* **Git** для клонування репозиторію.

Перевірити активну версію Java у терміналі можна командою:

```bash
java -version
```

### Покроковий запуск через консоль (Gradle Wrapper)

Проєкт використовує Gradle Wrapper, тому попереднє встановлення Gradle у систему не потрібне.

1. **Клонуйте репозиторій та перейдіть у директорію проєкту:**

```bash
git clone https://github.com/Miniv812/platform-java-lab3.git
cd platform-java-lab3
```

2. **Виконайте очищення, збірку проєкту та запуск усіх юніт-тестів:**

* Для **Windows (PowerShell / CMD)**:

```powershell
.\gradlew.bat clean build
```

* Для **Linux / macOS / Git Bash**:

```bash
./gradlew clean build
```

*(Для запуску лише тестів без повної перезбірки використовуйте `.\gradlew.bat test` або `./gradlew test`).*

3. **Перегляд детального HTML-звіту про тестування:**
   Після завершення команди згенерований звіт JUnit 5 доступний у файлі:
   `build/reports/tests/test/index.html` (відкривається у будь-якому веббраузері).

### Запуск через IntelliJ IDEA
1. Відкрийте проєкт через `File` → `Open...` та оберіть кореневу папку репозиторію (або файл `build.gradle.kts`).
2. Дочекайтеся завершення синхронізації Gradle (`Load Gradle Changes`).
3. Відкрийте файл `src/test/java/ua/kpi/comsys/streams/SecurityLogAnalyzerTest.java` та натисніть зелену іконку запуску поруч із назвою класу (**Run 'SecurityLogAnalyzerTest'**).

---

## Результати роботи

### Запуск юніт-тестів у IntelliJ IDEA
<img width="974" height="255" alt="изображение" src="https://github.com/user-attachments/assets/2266d222-bbaf-4b6f-ad46-964f0573209e" />

### Збірка та виконання тестів у консолі через Gradle
<img width="974" height="118" alt="изображение" src="https://github.com/user-attachments/assets/05d8ebda-696a-4661-bf61-6e8cce3ac5c1" />

### Згенерований HTML-звіт JUnit 5 (`build/reports/tests/test/index.html`)
<img width="974" height="347" alt="изображение" src="https://github.com/user-attachments/assets/67350254-8baa-4eda-8aa0-d924505c7956" />
