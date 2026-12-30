# Student Task Management System

A Java console app that answers one question for students with multiple deadlines. **What should I work on next?**

The earliest deadline wins. When two tasks share a deadline, the higher priority comes first. If both match, the smaller task ID wins.

## Run the app

Install JDK 17 or newer. There are no external dependencies. From the repository root, run the following command in a terminal.

```sh
java StudentTaskManagementSystem.java
```

To compile and run separately, use these commands.

```sh
javac -d out StudentTaskManagementSystem.java
java -cp out StudentTaskManagementSystem
```

## Try the demo

Start a fresh session and enter each menu choice when prompted.

| Enter | What happens |
| --- | --- |
| `10` | Load five sample tasks with deadlines relative to today. |
| `3` | See **Packet Tracer Lab** (ID 3), due tomorrow. |
| `4`, then `3` | Mark that lab as complete. |
| `3` | See **Data Structures Assignment** next. It beats **Submit Project Proposal** on priority because both are due on the same day. |
| `9`, then `3` | Undo the completion and see the lab back at the top. |
| `0` | Exit. All tasks and undo history are stored in memory and disappear on exit. |

## Menu

| Choice | Action |
| --- | --- |
| 1 | Add a title, subject, deadline (`yyyy-MM-dd`) and priority (1 low, 2 medium, 3 high). |
| 2 / 3 | View all pending tasks in order or just the next one. |
| 4 / 5 | Complete or delete a pending task by ID. |
| 6 | Change a task's deadline and priority by ID. |
| 7 | Search pending titles and subjects by keyword, ignoring case. |
| 8 | View tasks in completion order. The status column describes the deadline, even in this view. |
| 9 | Undo the most recent add, update, completion or deletion. |
| 10 / 0 | Load five examples or exit. |

## How it works

[StudentTaskManagementSystem.java](StudentTaskManagementSystem.java) implements the scheduling logic and console menu in one file.

| Structure | Role |
| --- | --- |
| Binary min-heap | Keeps the most urgent task at the root of a resizable array. |
| `HashMap<Integer, Integer>` | Maps task IDs to array positions. Each heap swap updates the map. |
| `Stack<Action>` | Reverses changes in last-in, first-out order. Updates save the old task values. |
| `LinkedList<Task>` | Records completed tasks in order and removes the last one when undoing a completion. |

For **n** pending tasks, viewing the next task takes O(1). Adding, deleting, completing, updating and undoing take O(log n) on average, accounting for amortized array growth and expected constant-time map access. Listing all tasks takes O(n log n) on a copy of the heap. A keyword search scans n tasks and sorts the k matches in O(k log k), assuming bounded text lengths. Memory grows with pending tasks, completed tasks and saved actions.

## Run the tests

```sh
javac -d out StudentTaskManagementSystem.java tests/TaskManagerTest.java
java -cp out TaskManagerTest
```

The tests cover deadline and priority ties, search, updates, undo, invalid IDs and heap growth.

## Team

Data Structures project at Hyderabad Institute for Technology and Management Sciences (HITMS) by Syed Hassaan, Syed Jawad and M. Hamza.
