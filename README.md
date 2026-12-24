# Railway Reservation System

## Project Title

Railway Reservation System

## Team Members

* Harinandh Reddy – UML design and code implementation
* Ch. Sai Nitesh Reddy – Helped with documentation and formatting
* Innamuri Ganesh – Assisted in testing the program output
* Thummalapalli Vardhan – Helped in preparing diagrams
* P.V.V. Charan Raj – Helped in organizing repository files


## Problem Description

A menu-driven console application where passengers register, search trains, pick a seat from a seat map, book tickets and cancel them. Admins manage the train list and view bookings. All data is saved to files, so accounts, trains and tickets survive a restart.

The main goal of the project is to understand object-oriented concepts and apply them to a real-world example.

## How to Run the Code

Requires Java JDK 8 or above.

**From a terminal (Windows PowerShell, from the project folder):**

```
mkdir out -Force
javac -d out src\railway\*.java
java -cp out railway.Main
```

On Linux or macOS use `/` instead of `\`.

**From an IDE (Eclipse, IntelliJ or VS Code):** mark `src` as the source folder and run `src/railway/Main.java`.

Data is stored in a `data` folder next to where you run the program. To use another folder, pass it as an argument: `java -cp out railway.Main mydata`.

The first run creates a default admin (ID `A001`, password `admin123`) and three sample trains. Both are printed on screen. In a terminal the password is hidden while typing; some IDE consoles show it.

## Running the Tests

The tests need no extra libraries:

```
javac -d out src\railway\*.java test\railway\*.java
java -cp out railway.RailwayTests
```

## Features

Passenger:

* Register (name, phone, email, password) and log in with the generated Passenger ID
* Search trains by source, destination and journey date
* See a seat map and choose a seat
* Book tickets, view all tickets, cancel upcoming tickets (the seat becomes free again)

Admin:

* Add, update and delete trains
* Update a train's schedule
* View the bookings for a train on a date

## Rules the System Enforces

* A seat can be booked once per train per journey date, so a train can never be overbooked
* Journey dates cannot be in the past and can be at most 60 days ahead; a train that has already left today cannot be booked
* A ticket can be cancelled only by its owner, only once, and only before the train departs
* A train with upcoming bookings cannot be deleted, change its route, or reduce seats below a booked seat
* Passwords are stored as salted PBKDF2 hashes, never as plain text
* Phone numbers are unique per passenger

## Tools and Technologies Used

* Java (JDK 8 or above)
* Java Collections Framework (List, Map, Set)
* java.time for dates and times
* Plain text files for storage (pipe-delimited, one file per entity)
* Object-oriented programming concepts:

  * Inheritance
  * Abstraction
  * Encapsulation
  * Polymorphism
  * Composition and aggregation
  * Custom checked exceptions
* UML Diagrams (see `Phase2`):

  * Class Diagram
  * Sequence Diagram
  * Use Case Diagram

## Repository Structure

/Phase1 – Problem analysis
/Phase2 – UML diagrams (original design)
/src – Source code files
/test – Test runner
/output – Output screenshots
README.md – Project details

## Class Overview

| Class | Role |
| --- | --- |
| `Person` | Abstract base class with ID, contact details and password check |
| `Passenger`, `Admin` | Subclasses of `Person` |
| `Train` | Route, schedule, seats and fare; knows which seats are booked on a date |
| `Ticket` | One booked seat; keeps a snapshot of the train details at booking time |
| `BookingStatus` | Enum: `CONFIRMED`, `CANCELLED` |
| `RailwaySystem` | All business rules: accounts, search, booking, cancellation, train management |
| `DataStore` | Reads and writes the data files |
| `ConsoleApp`, `Main` | Menus and program entry point |
| `PasswordHasher`, `Validator` | Password hashing and input checks |
| `RailwayException` | Checked exception for every rule violation |

## Design Notes

* An abstract class `Person` is the base for `Passenger` and `Admin`, so login and contact details are written once.
* `Train` keeps the tickets booked on it (composition) and each `Passenger` keeps references to their own tickets (aggregation).
* Seat availability is derived from the confirmed tickets, so there is one source of truth and a cancellation frees the seat automatically.
* `Ticket` stores the train name, route and times as they were when booked, so a ticket stays correct after the train is renamed, rescheduled or deleted.
* The UML diagrams in `Phase2` describe the original design. The classes `RailwaySystem`, `DataStore`, `ConsoleApp` and `BookingStatus` were added later and are not in those diagrams yet.

## Known Limitations

* Every train runs daily; there are no weekly timetables or multi-stop routes
* There is no payment or refund step
* Data files are not locked, so run one copy of the program at a time
* Admins are created only by the first-run default; there is no screen to add more

---

## Conclusion

This project shows how a reservation system can be designed with UML and implemented in Java using object-oriented principles, with business rules kept in one place, input validated, and data that persists between runs.
