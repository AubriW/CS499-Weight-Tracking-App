# CS 499 Enhancement One: Software Design and Engineering

**Artifact:** CS 360 Weight Tracking App (Android)
**Author:** Aubriana Wright

## What changed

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
│   ├── GoalChecker.kt
│   └── InputValidator.kt
├── notifications/
│   └── NotificationHelper.kt
└── ui/
    ├── login/  LoginActivity.kt, LoginViewModel.kt
    ├── main/   MainActivity.kt, WeightViewModel.kt, WeightAdapter.kt
    └── sms/    SMSPermissionActivity.kt
```

## Running the tests

In Android Studio, right-click `app/src/test` and choose **Run 'Tests in test'**.

## Planned for later enhancements

- **Algorithms and data structures:** sortable dates, one entry per day, moving average, trend prediction, binary search date filter, direction-aware goal check.
- **Databases:** Room, foreign keys and constraints, salted password hashing, login lockout, safe migrations.
