# Bajaj-Finserv-Health
Internship Assignment

# Quiz Leaderboard System — Java

Internship assignment (Bajaj Finserv Health | JAVA Qualifier | SRM).

This project fetches quiz data from an API in multiple rounds, removes duplicate entries, calculates total scores, and generates a leaderboard.

---

## Requirements

- Java 11+ (uses built-in `HttpClient` and `Thread.sleep`)
- No external dependencies / no Maven needed

---

## Setup & Run

```bash
# 1. Clone the repo
git clone https://github.com/Rajbhandari107/Bajaj-Finserv-Health.git
cd Bajaj-Finserv-Health

# 2. Edit QuizLeaderboard.java — set your registration number
#    static final String REG_NO = "RA2311026011107";

# 3. Compile
javac QuizLeaderboard.java

# 4. Run
java QuizLeaderboard
```

Total runtime ≈ 45 seconds (10 polls × 5s delay).

---

## How It Works

| Step | What happens |
|------|-------------|
| Poll 0–9 | GET `/quiz/messages?regNo=&poll=0..9` with 5s delay between each |
| Deduplicate | Each event keyed as `roundId\|participant` in a `HashSet` — duplicates skipped |
| Aggregate | Scores summed per participant using a `Map` |
| Sort | Leaderboard sorted by `totalScore` descending |
| Submit | POST `/quiz/submit` exactly once |

---

## Duplicate Handling

```
Poll 0 → R1|Alice = 10  ✅ counted
Poll 3 → R1|Alice = 10  ❌ duplicate key already in Set → skipped
```

---

## Sample Output

```
Quiz Leaderboard System
regNo: RA2311026011107
Polling 10 times with 5s delay

[Poll 0] GET .../quiz/messages?regNo=2024CS101&poll=0
[Poll 0] New: 2, Duplicates skipped: 0
[Poll 0] Waiting 5s...
...
Leaderboard 
1. Bob — 120 pts
2. Alice — 100 pts

Total Score (all users): 220

[Submit] Response: {"isCorrect":true,"submittedTotal":220,"expectedTotal":220,"message":"Correct!"}
```