# CS 499 Enhancements

## Enhancement One: Software Design and Engineering

**Artifact:** CS 360 Weight Tracking App (Android)
**Author:** Aubriana Wright

### What changed

| Area | Original (CS 360) | Enhanced (CS 499) |
|---|---|---|
| Language | Java | Kotlin |
| Architecture | All logic inside Activities | MVVM: View → ViewModel → Repository → Database |
| Threading | Database calls on the main (UI) thread | Kotlin coroutines on `Dispatchers.IO` |
| Weight history list | Rows built by hand in `createWeightRow()`, rebuilt on every change | `RecyclerView` + `ListAdapter` + `DiffUtil` |
| View lookups | `findViewById()` | ViewBinding |
| Input validation | Copied into several methods in `MainActivity` | One `InputValidator` object (also rejects NaN/Infinity, unrealistic weights, bad phone numbers) |
| Goal check | Written twice (MainActivity and NotificationHelper) | One `GoalChecker` object |
| Session keys | String keys repeated across Activities | `SessionManager` class |
| Permissions | Deprecated `onRequestPermissionsResult()` | Activity Result API |
| SMS | Deprecated `SmsManager.getDefault()` on all versions | `getSystemService(SmsManager)` on Android 12+ |
| Hard-coded colors | Hex values in Java code | `colors.xml` / `strings.xml` |
| Logout | Not possible | Log Out button |
| Unit tests | Template stub only | 30 tests (validator, goal checker, both ViewModels) |

## Project structure

```
app/src/main/java/com/example/cs360weighttrackingaubrianawright/
├── data/
│   ├── DatabaseHelper.kt      SQLite access (schema unchanged)
│   ├── Repositories.kt        WeightRepository, UserRepository + interfaces
│   ├── SessionManager.kt      Logged-in user and phone number
│   └── WeightEntry.kt         Data class for one history row
├── domain/
│   ├── DateFormats.kt
│   ├── GoalChecker.kt
│   ├── InputValidator.kt
│   └── ProgressAnalyzer.kt
├── notifications/
│   └── NotificationHelper.kt
└── ui/
    ├── login/  LoginActivity.kt, LoginViewModel.kt
    ├── main/   MainActivity.kt, WeightViewModel.kt, WeightAdapter.kt
    └── sms/    SMSPermissionActivity.kt
```

## Enhancement Two: Algorithms and Data Structures

New **Progress Insights** feature on the home screen, plus fixes to the original logic.

| Feature | Algorithm / data structure | Complexity | File |
|---|---|---|---|
| Correct date order | `LocalDate` + sort once after loading (dates stored as `yyyy-MM-dd`, old `MM/dd/yyyy` still readable) | O(n log n) once | `WeightViewModel`, `DateFormats` |
| One entry per day | `HashMap<LocalDate, WeightEntry>` lookup, update instead of insert | O(1) per add | `WeightViewModel` |
| 7-day moving average | Two-pointer sliding window over calendar days | O(n) vs O(n × k) | `ProgressAnalyzer.movingAverage` |
| Weekly trend | Least-squares linear regression over the last 30 days | O(n) | `ProgressAnalyzer.slopePerDay` |
| Estimated goal date | Uses the trend slope; no estimate if moving away from goal | O(1) | `ProgressAnalyzer.estimateGoalDate` |
| 7 / 30 day / All filter | Binary search (lower and upper bound) on the sorted list | O(log n) | `ProgressAnalyzer.entriesInRange` |
| Direction-aware goal check | Start weight decides losing vs gaining; overshooting counts | O(1) | `GoalChecker` |
| No repeat notifications | Notify only when the goal is crossed, not every day after | O(1) | `WeightViewModel.saveWeight` |

Unit tests: 64 total (`ProgressAnalyzerTest`, `DateFormatsTest`, `GoalCheckerTest`, plus updated ViewModel tests).

## Running the tests

In Android Studio, right-click `app/src/test` and choose **Run 'Tests in test'**.

## Planned for later enhancements

- **Databases:** Room, foreign keys and constraints, salted password hashing, login lockout, safe migrations.
