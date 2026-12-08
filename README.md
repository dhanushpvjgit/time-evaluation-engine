# Configurable Time Evaluation Engine

A small Java backend that evaluates attendance data against configurable rules and produces **wages**
(named time durations for a date or a period). The rules are defined in `rules.json`.

## 1. Setup

You need **JDK 25** and **Maven 3.9 or newer**.

### Check what is installed

Open a terminal and run:

```bash
java -version
javac -version
mvn -v
```

- `java` and `javac` must show version 25.
- `mvn -v` must show Java 25 in its "Java version" line.

### Install what is missing

- **JDK 25:** download Eclipse Temurin 25 from https://adoptium.net. On Windows, enable
  "Set JAVA_HOME variable" and "Add to PATH" in the installer. Alternatives:
  `winget install EclipseAdoptium.Temurin.25.JDK` (Windows), `brew install --cask temurin@25` (macOS),
  `sudo apt install openjdk-25-jdk` (Linux, if your distribution offers it).
- **Maven:** download it from https://maven.apache.org/download.cgi and add its `bin` folder to `PATH`.
  Alternatives: `winget install Apache.Maven` (Windows), `brew install maven` (macOS),
  `sudo apt install maven` (Ubuntu/Debian).
- After installing, open a new terminal. If `mvn -v` shows an older Java, set `JAVA_HOME` to the JDK 25 folder.

### Run the tests

In the project folder (the one containing `pom.xml`):

```bash
mvn clean test
```

The first run downloads dependencies, so it needs internet. Expect `BUILD SUCCESS`.

### Run the application

With the example files (prints a console report and writes `result.json`):

```bash
mvn -q compile exec:java
```

With your own files. The last argument is optional and sets the output file (default `result.json`):

```bash
mvn -q compile exec:java -Dexec.args="examples/attendance.json examples/daily-info.json examples/rules.json result.json"
```

On Windows PowerShell, put the `-D` argument in quotes: `mvn -q compile exec:java "-Dexec.args=..."`.

### Using an IDE

Open the folder containing `pom.xml` as a Maven project and set the project SDK to JDK 25
(IntelliJ IDEA 2025.2 or newer is needed for Java 25). Then:

- Run `App.java` with the run button next to `main`.
- Run the tests by right-clicking `src/test/java` and choosing "Run All Tests".

## 2. Input and configuration

There are three input files, all JSON. Dates look like `2026-01-05`, times like `08:00` and durations
are ISO-8601 (`PT8H` = 8 hours, `PT7H30M` = 7 hours 30 minutes).

- `examples/attendance.json`: a list of intervals, each with `date`, `start` and `end`.
- `examples/daily-info.json`: one entry per day with `date`, `weekday`, `publicHoliday`,
  `expectedDuration` and an optional `expectedWindow` (`start`, `end`).
- `examples/rules.json`: the rules (explained below).

JSON was chosen over YAML because it is strict (no surprises like `NO` becoming `false`), every
editor validates it, and Jackson maps it directly onto Java records.

### How rules.json is organised

`rules.json` has three levels. Each level holds rules, and each rule produces one named wage.

- `daily`: one wage per day, calculated from that day's attendance and daily information.
- `weekly`: one wage per week (Monday to Sunday), calculated from the daily wages.
- `monthly`: one wage per calendar month, calculated from the daily wages.

A rule has a name (this is the wage name) and a `calculation`. A daily rule can also have `appliesTo`
to limit it to certain weekdays or to public holidays:

```json
"DAILY_OVERTIME": {
  "appliesTo":   { "weekdays": ["MONDAY", "TUESDAY"], "publicHoliday": "INCLUDE" },
  "calculation": { "type": "overtime", "threshold": "PT8H" }
}
```

`publicHoliday` can be `INCLUDE` (default: all days), `EXCLUDE` (no holidays) or `ONLY` (holidays only).

### Calculation types

Daily rules:

- `attendance`: the sum of the day's intervals. Gaps between intervals are not counted.
- `overtime`: attendance above a limit, never below zero. The optional `threshold` is the limit;
  without it the day's `expectedDuration` is used.
- `outsideWindow`: attendance outside the day's `expectedWindow`. If the day has no window,
  all attendance counts as outside.

Weekly and monthly rules:

- `sum`: adds up a daily wage (`source`) over the period.
- `excessOverThreshold`: the daily wage `source`, minus a `threshold`, minus the daily wages
  listed in `reduceBy`, never below zero.

### How the five scenarios map to examples/rules.json

1. **Attendance duration:** `ATTENDANCE` uses `attendance`.
2. **Daily overtime:** `DAILY_OVERTIME` uses `overtime` on Monday to Friday. It compares attendance with
   each day's `expectedDuration` (8 hours in the example input). Add `"threshold": "PT8H"` to use a
   fixed limit instead.
3. **Time outside the expected window:** `OUTSIDE_WINDOW` uses `outsideWindow`.
4. **Sunday and public holiday work:** `SUNDAY_WORK` (Sundays that are not holidays) and
   `PUBLIC_HOLIDAY_WORK` (holidays only), both using `attendance`. A Sunday that is also a holiday
   matches only the second rule, so only the holiday wage is produced.
5. **Weekly and daily overtime:** `WEEKLY_OVERTIME` uses `excessOverThreshold` on `ATTENDANCE` with a
   40 hour threshold and `reduceBy: ["DAILY_OVERTIME"]`.

### Example data

The example data covers four weeks (5 January to 1 February 2026) with irregular clock times
(for example `07:12-11:58`), one to three intervals per day and different break lengths.

- Week of 2026-01-05: scenario 5, example A (10, 10, 8, 8, 6 hours). Daily overtime 4:00, weekly 0:00.
- Week of 2026-01-12: scenario 5, example B (9, 9, 8, 8, 8, 4 hours). Daily overtime 2:00, weekly 4:00.
- Week of 2026-01-19: early start, late finish, a public holiday on Wednesday and work on a regular
  Sunday. Daily overtime 1:56, weekly 0:00.
- Week of 2026-01-26: crosses into February and has a Sunday that is also a public holiday.
  Daily overtime 2:05, weekly 7:30.

## 3. Output

**JSON (main output).** Every run writes `result.json` (or the file given as the last argument). It is a
list of wages, each with `name`, `from`, `to` and `duration`. For a daily wage `from` equals `to`;
weekly and monthly wages carry the whole period. Durations are ISO-8601: `PT3H28M` is 3 hours 28 minutes
and `PT0S` is zero. The example data produces 89 wages. Excerpt:

```json
{ "name": "PUBLIC_HOLIDAY_WORK",    "from": "2026-01-21", "to": "2026-01-21", "duration": "PT3H28M" }
{ "name": "WEEKLY_OVERTIME",        "from": "2026-01-12", "to": "2026-01-18", "duration": "PT4H" }
{ "name": "MONTHLY_ATTENDANCE",     "from": "2026-01-01", "to": "2026-01-31", "duration": "PT174H23M" }
{ "name": "MONTHLY_DAILY_OVERTIME", "from": "2026-01-01", "to": "2026-01-31", "duration": "PT10H1M" }
```

In the file these are separate objects inside one JSON array.

**Console (for reading).** The same wages as one table per week (one row per day, one column per daily
wage), followed by the week's totals and the monthly totals. A `-` means the rule does not apply to that
day, for example there is no daily overtime on weekends. Excerpt:

```
WEEK 2026-01-26 to 2026-02-01
  Date        Day  ATTENDANCE  DAILY_OVERTIME  OUTSIDE_WINDOW  SUNDAY_WORK  PUBLIC_HOLIDAY_WORK
  2026-01-26  Mon        8:30            0:30            0:15            -                    -
  2026-01-27  Tue        9:15            1:15            0:49            -                    -
  ...
  2026-02-01  Sun        2:30               -            0:00            -                 2:30
  WEEKLY_OVERTIME     7:30

MONTH 2026-01 (2026-01-01 to 2026-01-31)
  MONTHLY_ATTENDANCE       174:23
  MONTHLY_DAILY_OVERTIME    10:01
```

## 4. How it works

```
attendance.json + daily-info.json + rules.json
        |
   JsonLoader reads the files
        |
   TimeEvaluationEngine
     1. daily rules: for every day, check the day filter, then run the calculation -> daily wages
     2. weekly and monthly rules: for every period, run the calculation on the daily wages -> period wages
        |
   result.json (and the console report)
```

Example of the weekly reconciliation (scenario 5, example B): the week has 46 hours of attendance.
That is 6 hours over the 40 hour threshold. 2 hours were already counted as daily overtime, so
6 - 2 = 4 hours remain as weekly overtime. The daily overtime itself stays unchanged.

## 5. Project structure

```
src/main/java/com/timeeval/
  App.java                       command-line entry point
  model/                         plain data: AttendanceInterval, DayInfo, TimeWindow, Wage
  calculation/                   the calculations (one small class per type)
                                 DailyCalculation: AttendanceCalculation, OvertimeCalculation,
                                                   OutsideWindowCalculation
                                 PeriodCalculation: SumCalculation, ThresholdExcessCalculation
                                 helpers: DayContext, PeriodContext, DailyWageLedger
  config/                        rule configuration: RuleConfiguration, DailyRule, PeriodRule,
                                 DayFilter, PeriodType
  engine/TimeEvaluationEngine    runs the daily rules, then the period rules
  io/                            JsonLoader (reads and writes JSON), WageReport (console output)

src/test/java/com/timeeval/
  calculation/DailyCalculationsTest      scenarios 1 to 3
  calculation/PeriodCalculationsTest     weekly and monthly sum, threshold excess
  config/DayFilterTest                   weekday and public holiday filters
  engine/TimeEvaluationEngineTest        scenarios 4 and 5, monthly split, validation
  io/JsonLoaderTest                      example files end to end, JSON output, rules from config only
  model/InputValidationTest              invalid intervals, weekdays, duplicates, bad files
```

Package dependencies point one way: `engine` uses `config`, `config` uses `calculation`, `calculation` uses `model`.

## 6. Design

- **Two phases.** Daily rules run on the raw attendance of each day. Weekly and monthly rules run on
  the resulting daily wages. This keeps the reconciliation simple: weekly overtime only reads the
  daily overtime and never changes it.
- **Strategy pattern.** Each calculation type is one small class behind `DailyCalculation` or
  `PeriodCalculation`. The `type` field in the JSON selects the class.
- **Rules are built from parts.** A rule is "which days" (`DayFilter`) plus "how to calculate"
  (a calculation). Sunday and holiday wages need no special code, only `attendance` with different filters.
- **Separated responsibilities.** The engine knows no business rule and depends only on the two
  calculation interfaces. JSON handling is isolated in `JsonLoader`.
- **Fail fast.** Invalid intervals, a weekday that does not match the date, duplicate days, attendance
  without daily information, an unknown `type` and rules that reference an unknown daily wage are rejected
  with a clear error when the input is loaded.

## 7. Assumptions

- The engine covers the five scenarios of the task. Rules are built from the calculation types that implement them.
- One employee. Intervals are valid, do not overlap and lie within one day. Minute precision.
- Office working hours: intervals never cross midnight, so night shifts are out of scope.
  An interval or window whose end is before its start is rejected.
- Weeks run Monday to Sunday and the input covers complete weeks, so the full weekly threshold is used.
  Months are calendar months. A month that is only partly covered by the input is summed as it is.
- A daily rule produces a wage (possibly `0:00`) for every day it applies to. On other days it produces no wage.
- A day without an expected window counts all its attendance as outside the window. In the example every
  day has the standard 08:00-17:00 window, so only time before 08:00 or after 17:00 counts.
- Weekly reconciliation subtracts the full daily overtime of the week.

## 8. Trade-offs

- **Configurable within the supported calculation types.** Rules can be added, removed and combined in
  `rules.json` (filters, thresholds, sources), but only from the five calculation types above. A new kind
  of calculation needs code: one class implementing `DailyCalculation` or `PeriodCalculation`, plus one
  entry in its `@JsonSubTypes` list. The engine itself does not change.
- **Jackson annotations on the calculation interfaces** register the types, which ties them to the JSON
  library. A separate configuration layer would avoid that but would double the number of classes.
