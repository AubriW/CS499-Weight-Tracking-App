# Weight Tracking App (CS 499 Enhanced)

An Android app for logging daily weight, tracking progress toward a goal, and getting a text message when the goal is reached. Originally built in Java for **CS 360 Mobile Architecture and Programming** and enhanced for the **CS 499 Computer Science Capstone** at Southern New Hampshire University.

**ePortfolio:** https://aubriw.github.io

## Features

- Create an account and log in securely
- Set a goal weight and log one weight per day
- **Your Progress** card with a 7-day average, weekly trend, and estimated goal date
- Filter history by the last 7 days, 30 days, or all time
- Optional SMS text when the goal is reached, sent to each user's own saved number

## Tech Stack

Kotlin · MVVM (ViewModel + Repository) · Kotlin Coroutines · Room · RecyclerView · ViewBinding · JUnit (95 unit tests)

## Enhancements

| Category | Highlights |
|---|---|
| Software Design and Engineering | Java to Kotlin, MVVM architecture, background database work with coroutines, RecyclerView, single sources of truth for validation and goal checks, logout |
| Algorithms and Data Structures | Correct date sorting, HashMap for one entry per day, O(n) sliding-window moving average, linear regression trend and goal-date estimate, O(log n) binary search date filter, direction-aware goal check |
| Databases | Room, PBKDF2 password hashing (600,000 rounds, per-user salt), account lockout, foreign keys, unique rules, indexes, database triggers, safe migration that keeps existing data |

Full details are in [ENHANCEMENTS.md](ENHANCEMENTS.md).

## Security Design

- **Passwords are never stored.** Each password is hashed with PBKDF2-HMAC-SHA256 using 600,000 rounds and a random 16-byte salt, following the OWASP Password Storage Cheat Sheet, and compared in constant time.
- **Brute-force protection.** Five wrong passwords in a row lock the account for five minutes.
- **No username guessing.** A wrong username and a wrong password return the same message and take about the same time.
- **Database rules.** The database itself rejects duplicate usernames, duplicate days, weights outside 0 to 1500 lbs, and entries for users that don't exist.
- **Safe upgrades.** The upgrade from the original database keeps every valid account and entry, hashes old passwords, and never falls back to deleting data.

## Running the App

1. Open the project in **Android Studio**.
2. Let Gradle sync (requires Android 8.0 / API 26 or newer).
3. Press **Run** to launch on an emulator or device.
4. To run the tests, right-click `app/src/test` and choose **Run 'Tests in test'**.

## Project Structure

```
app/src/main/java/com/example/cs360weighttrackingaubrianawright/
├── data/            repositories, session, and the Room database (data/db)
├── domain/          input validation, goal check, progress algorithms
├── security/        password hashing and lockout rules
├── notifications/   SMS goal notification
└── ui/              login, main, and sms screens with their ViewModels
```

## Author

Aubriana Wright · [GitHub](https://github.com/AubriW)
