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
│   ├── db/                    Room database, entities, DAOs, migration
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

## Enhancement Three: Databases

| Area | Original | Enhanced |
|---|---|---|
| Database layer | Hand-written `SQLiteOpenHelper` + raw SQL strings | Room (entities, DAOs, compile-time checked queries) |
| Passwords | Stored in plain text | PBKDF2-HMAC-SHA256, 600,000 rounds (OWASP), random 16-byte salt per user, constant-time compare, auto-upgrade of older hashes on login |
| Brute force | Unlimited guesses | Account locked for 5 minutes after 5 wrong passwords |
| Username timing | n/a | Unknown usernames still run a hash so timing doesn't reveal real usernames |
| Relationships | No link between weights and users | Foreign key with `ON DELETE CASCADE` |
| Data rules | None | Unique username, unique (user, day), triggers block weights or goals outside 0 to 1500 |
| Indexes | None | `index_users_username`, `index_weights_user_id_entry_date` |
| Upgrades | `onUpgrade` dropped every table | `MIGRATION_1_2` keeps all valid data, hashes old passwords, converts dates, removes same-day duplicates; no destructive fallback |
| Phone number | One shared number in SharedPreferences | Saved per user in the database (old number is moved over on next login) |
| Password length | 4+ characters | 8+ characters for new accounts |

Files: `data/db/` (`AppDatabase`, `Entities`, `Daos`, `Converters`, `DatabaseSchema`, `MigrationPlanner`), `security/` (`PasswordHasher`, `LoginPolicy`), `data/Repositories.kt`.

Unit tests: 95 total, including `PasswordHasherTest`, `LoginPolicyTest`, `MigrationPlannerTest`, and `UserRepositoryTest`.

## Running the tests

In Android Studio, right-click `app/src/test` and choose **Run 'Tests in test'**.

